package io.github.roggzuay.ondalune.audio

import android.media.MediaDataSource
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.min

/**
 * A song's bytes over HTTP, kept in blocks once fetched so reading back costs nothing.
 *
 * Every request asks for a range, a few MB at a time: YouTube sends a plain GET at the speed the
 * song plays, and a range at full speed. A reader that jumps somewhere not held (a seek, or an
 * extractor looking past a large tag) starts a request there; a jump back to bytes already held
 * makes none. A dropped connection is opened again where it stopped, with backoff, for as long as
 * the stream is open. A reader waits [stallMs] at most for its bytes and then gets an
 * [IOException], which [failure] keeps, so the player can tell a lost connection from the end of
 * the song. A 4xx answer (other than 416, the end) is final.
 */
internal class HttpStream(
    private val url: String,
    private val blockSize: Int = 64 shl 10,
    /** Blocks kept in all; the least recently read go first. */
    private val maxBlocks: Int = 256,
    /** Blocks fetched ahead of the reader. */
    private val aheadBlocks: Int = 96,
    /** Bytes one request asks for. A multiple of [blockSize]. */
    private val chunkBytes: Long = 4L shl 20,
    private val stallMs: Long = 20_000L,
    private val connectTimeoutMs: Int = 15_000,
    private val readTimeoutMs: Int = 15_000,
    /** The wait before reconnect attempt [tries] (1, 2, ...). */
    private val backoffMs: (Int) -> Long = { tries -> min(250L shl min(tries - 1, 4), 3_000L) },
) : ByteSource {
    private val lock = Object()
    private val blocks = LinkedHashMap<Long, ByteArray>(64, 0.75f, true)
    private var total = -1L
    private var answered = false
    /** The block the reader stands in, and one a reader waits for (-1: none). */
    private var readerBlock = 0L
    private var wanted = -1L
    private var permanent: IOException? = null
    private var stalled: IOException? = null
    private var lastError: IOException? = null
    @Volatile private var closed = false

    /** Requests made so far. */
    @Volatile var requests = 0
        private set

    /** Why reading stopped: a final answer from the server, or no bytes for [stallMs]. Null while it reads. */
    val failure: IOException? get() = synchronized(lock) { permanent ?: stalled }

    init {
        Thread(::fetchLoop, "Ondalune HTTP stream").apply { isDaemon = true }.start()
    }

    override val size: Long
        get() = synchronized(lock) {
            val deadline = System.nanoTime() + stallMs * 1_000_000L
            while (!answered && !closed && permanent == null) {
                val left = (deadline - System.nanoTime()) / 1_000_000L
                if (left <= 0) break
                lock.wait(left)
            }
            total
        }

    /**
     * Waits for the server's first answer. Throws when it refuses the song, or when it hasn't
     * answered within [stallMs] (kept as [failure], a lost connection).
     */
    fun awaitAnswer() {
        synchronized(lock) {
            val deadline = System.nanoTime() + stallMs * 1_000_000L
            while (!answered) {
                if (closed) throw IOException("Closed")
                permanent?.let { throw it }
                val left = (deadline - System.nanoTime()) / 1_000_000L
                if (left <= 0) {
                    val e = StreamLostException("No answer from the server", lastError)
                    stalled = e
                    throw e
                }
                lock.wait(left)
            }
            permanent?.let { throw it }
        }
    }

    override fun read(position: Long, dst: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        synchronized(lock) {
            val b = position / blockSize
            if (b != readerBlock) {
                readerBlock = b
                lock.notifyAll()
            }
            val deadline = System.nanoTime() + stallMs * 1_000_000L
            while (true) {
                if (closed) throw IOException("Closed")
                permanent?.let { throw it }
                if (total in 0..position) return -1
                val data = blocks[b]
                if (data != null) {
                    if (wanted == b) wanted = -1
                    val at = (position - b * blockSize).toInt()
                    if (at >= data.size) return -1
                    val n = min(length, data.size - at)
                    System.arraycopy(data, at, dst, offset, n)
                    // Data again: a stall the reader got past is no longer what this stream is.
                    stalled = null
                    return n
                }
                if (wanted != b) {
                    wanted = b
                    lock.notifyAll()
                }
                val left = (deadline - System.nanoTime()) / 1_000_000L
                if (left <= 0) {
                    val e = StreamLostException("Stream stalled", lastError)
                    stalled = e
                    throw e
                }
                lock.wait(left)
            }
        }
    }

    override fun close() {
        synchronized(lock) {
            closed = true
            blocks.clear()
            lock.notifyAll()
        }
    }

    /**
     * The next block to fetch, given an open response stands in block [atBlock] (-1: none); -1 when
     * there is nothing to fetch. Under [lock].
     */
    private fun nextBlock(atBlock: Long): Long {
        val last = if (total >= 0) (total - 1) / blockSize else Long.MAX_VALUE - aheadBlocks
        val w = wanted
        if (w in 0..last && w !in blocks) {
            // Just behind the open response it arrives soon enough: don't start another for it.
            return if (atBlock >= 0 && atBlock in (w - 16)..w) atBlock else w
        }
        val end = min(readerBlock + aheadBlocks, last + 1)
        if (atBlock in readerBlock until end && atBlock !in blocks) return atBlock
        var ahead = 0L
        while (readerBlock + ahead < end && (readerBlock + ahead) in blocks) ahead++
        if (readerBlock + ahead >= end) return -1
        // A new request only once the reader has used half of what was ahead of it.
        if (atBlock < 0 && ahead >= aheadBlocks / 2) return -1
        return readerBlock + ahead
    }

    private class Response(val connection: HttpURLConnection, val body: InputStream, var pos: Long, val end: Long) {
        fun close() {
            runCatching { body.close() }
            runCatching { connection.disconnect() }
        }
    }

    private fun fetchLoop() {
        var response: Response? = null
        var tries = 0
        // The block being filled and what it holds so far.
        var fillBlock = -1L
        var fill = ByteArray(0)
        var have = 0
        try {
            while (true) {
                val block = synchronized(lock) {
                    var b: Long
                    while (true) {
                        if (closed || permanent != null) return
                        b = nextBlock(response?.let { it.pos / blockSize } ?: -1L)
                        if (b >= 0) break
                        // Nothing to fetch for now: let the connection go.
                        response?.close()
                        response = null
                        lock.wait()
                    }
                    b
                }
                if (block != fillBlock) {
                    fillBlock = block
                    fill = ByteArray(blockSize)
                    have = 0
                }
                val from = block * blockSize + have
                try {
                    val r = response?.takeIf { it.pos == from } ?: run {
                        response?.close()
                        response = null
                        open(from) ?: run {
                            // The song ends at [from]: what the block holds is all of it.
                            if (have > 0) synchronized(lock) {
                                blocks[block] = fill.copyOf(have)
                                trim()
                                lock.notifyAll()
                            }
                            fillBlock = -1L
                            continue
                        }
                    }
                    response = r
                    val n = r.body.read(fill, have, min((blockSize - have).toLong(), r.end - r.pos + 1).toInt().coerceAtLeast(1))
                    if (n < 0) {
                        var known = synchronized(lock) { total }
                        if (known < 0 && r.end == Long.MAX_VALUE) {
                            // No length was given, so the body ending is the song ending.
                            known = r.pos
                            synchronized(lock) { total = known }
                        }
                        when {
                            known in 0..r.pos -> synchronized(lock) {
                                // The song ends inside this block.
                                blocks[block] = fill.copyOf(have)
                                trim()
                                lock.notifyAll()
                            }
                            r.pos > r.end -> Unit // This response is done; the next one starts here.
                            else -> throw IOException("Connection closed at ${r.pos}")
                        }
                        r.close()
                        response = null
                        if (known in 0..r.pos) fillBlock = -1L
                        continue
                    }
                    have += n
                    r.pos += n
                    tries = 0
                    val known = synchronized(lock) { total }
                    if (have == blockSize || (known >= 0 && block * blockSize + have >= known)) {
                        synchronized(lock) {
                            blocks[block] = if (have == blockSize) fill else fill.copyOf(have)
                            trim()
                            lastError = null
                            lock.notifyAll()
                        }
                        fillBlock = -1L
                    }
                    if (r.pos > r.end) {
                        r.close()
                        response = null
                    }
                } catch (e: IOException) {
                    response?.close()
                    response = null
                    tries++
                    synchronized(lock) {
                        if (closed || permanent != null) return
                        lastError = e
                        lock.wait(backoffMs(tries))
                    }
                }
            }
        } finally {
            response?.close()
        }
    }

    /** Opens a request for the bytes from [from]; null when there is nothing there (the end, or a final error). */
    private fun open(from: Long): Response? {
        val known = synchronized(lock) { total }
        val last = (from + chunkBytes - 1).let { if (known > 0) min(it, known - 1) else it }
        requests++
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = connectTimeoutMs
            readTimeout = readTimeoutMs
            setRequestProperty("Range", "bytes=$from-$last")
        }
        val code = try {
            c.responseCode
        } catch (e: IOException) {
            c.disconnect()
            throw e
        }
        when {
            code == 416 -> {
                c.disconnect()
                synchronized(lock) {
                    if (total < 0 || total > from) total = from
                    answered = true
                    lock.notifyAll()
                }
                return null
            }
            code in 400..499 && code != 408 && code != 429 -> {
                c.disconnect()
                synchronized(lock) {
                    permanent = HttpStatusException(code)
                    answered = true
                    lock.notifyAll()
                }
                return null
            }
            code !in 200..299 -> {
                c.disconnect()
                throw IOException("HTTP $code")
            }
        }
        val body = try {
            c.inputStream
        } catch (e: IOException) {
            c.disconnect()
            throw e
        }
        val range = c.getHeaderField("Content-Range")
        var start = 0L
        val end: Long
        if (code == 206 && range != null) {
            // bytes a-b/t, where t can be *.
            val spec = range.substringAfter(' ').trim()
            start = spec.substringBefore('-').toLongOrNull() ?: from
            end = spec.substringAfter('-').substringBefore('/').toLongOrNull() ?: Long.MAX_VALUE
            spec.substringAfterLast('/').toLongOrNull()?.let { t -> synchronized(lock) { total = t } }
        } else {
            val length = c.contentLengthLong
            end = if (length >= 0) length - 1 else Long.MAX_VALUE
            if (length >= 0) synchronized(lock) { total = length }
        }
        synchronized(lock) {
            answered = true
            lock.notifyAll()
        }
        val response = Response(c, body, start, end)
        // A server that ignores the range sends from the start: skip to [from].
        if (start > from) {
            response.close()
            throw IOException("Range from $start, not $from")
        }
        val scratch = ByteArray(16 shl 10)
        try {
            while (response.pos < from) {
                // Closed meanwhile: don't go on downloading a song nobody is reading.
                if (closed) throw IOException("Closed")
                val n = body.read(scratch, 0, min(from - response.pos, scratch.size.toLong()).toInt())
                if (n < 0) throw IOException("Short stream")
                response.pos += n
            }
        } catch (e: IOException) {
            response.close()
            throw e
        }
        return response
    }

    /** Drops the least recently read blocks past [maxBlocks]. Under [lock]. */
    private fun trim() {
        val it = blocks.entries.iterator()
        while (blocks.size > maxBlocks && it.hasNext()) {
            it.next()
            it.remove()
        }
    }
}

/** A [ByteSource] as Android's extractor reads it: each read filled whole unless the song ends. */
internal class ByteSourceDataSource(private val source: ByteSource) : MediaDataSource() {
    override fun readAt(position: Long, buffer: ByteArray, offset: Int, size: Int): Int {
        if (size <= 0) return 0
        var got = 0
        while (got < size) {
            val n = source.read(position + got, buffer, offset + got, size - got)
            if (n < 0) break
            got += n
        }
        return if (got == 0) -1 else got
    }

    override fun getSize(): Long = source.size

    // The source belongs to whoever opened it ([OpenedAudio]), which closes it after the extractor.
    override fun close() = Unit
}
