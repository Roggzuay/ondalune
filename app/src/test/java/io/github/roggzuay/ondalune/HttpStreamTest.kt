package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.ByteSourceDataSource
import io.github.roggzuay.ondalune.audio.HttpStream
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * [HttpStream] against a local server that answers ranges the way Navidrome and YouTube do, and
 * that can drop the connection, refuse, or ignore the range.
 */
@RunWith(RobolectricTestRunner::class)
class HttpStreamTest {
    private val song = ByteArray(3_000_000) { (it * 31 + it / 7).toByte() }
    private lateinit var server: MockWebServer
    private val streams = mutableListOf<HttpStream>()
    private val ranges = java.util.concurrent.CopyOnWriteArrayList<String?>()

    /** What the server does with the next requests, before answering normally. */
    private val failNext = AtomicInteger(0)
    @Volatile private var failWith: () -> MockResponse = { MockResponse().setResponseCode(503) }
    @Volatile private var ignoreRange = false
    @Volatile private var noLength = false
    @Volatile private var dropAfter = -1L

    @Before
    fun start() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val range = request.getHeader("Range")
                ranges += range
                if (failNext.getAndDecrement() > 0) return failWith()
                failNext.set(0)
                if (noLength) {
                    // The whole song, chunked: no length anywhere, as some servers send a song.
                    return MockResponse().setResponseCode(200).setChunkedBody(Buffer().write(song), 64 shl 10)
                }
                if (ignoreRange || range == null) {
                    return MockResponse().setResponseCode(200).setBody(Buffer().write(song))
                }
                val spec = range.removePrefix("bytes=")
                val from = spec.substringBefore('-').toLong()
                if (from >= song.size) return MockResponse().setResponseCode(416)
                val to = (spec.substringAfter('-').toLongOrNull() ?: (song.size - 1L)).coerceAtMost(song.size - 1L)
                val body = song.copyOfRange(from.toInt(), to.toInt() + 1)
                val response = MockResponse().setResponseCode(206)
                    .setHeader("Content-Range", "bytes $from-$to/${song.size}")
                val drop = dropAfter
                if (drop in 0 until body.size) {
                    // Sends part of the body, then drops the connection.
                    dropAfter = -1L
                    return response.setBody(Buffer().write(body, 0, drop.toInt()))
                        .setHeader("Content-Length", body.size)
                        .setSocketPolicy(SocketPolicy.DISCONNECT_AT_END)
                }
                return response.setBody(Buffer().write(body))
            }
        }
        server.start()
    }

    @After
    fun stop() {
        streams.forEach { it.close() }
        server.shutdown()
    }

    private fun stream(stallMs: Long = 5_000L, aheadBlocks: Int = 96, chunkBytes: Long = 4L shl 20) =
        HttpStream(
            server.url("/song").toString(), stallMs = stallMs, aheadBlocks = aheadBlocks, chunkBytes = chunkBytes,
            connectTimeoutMs = 2_000, readTimeoutMs = 2_000, backoffMs = { 20L },
        ).also { streams += it }

    private fun HttpStream.readAll(from: Long = 0L, length: Int = song.size - from.toInt()): ByteArray {
        val out = ByteArray(length)
        var got = 0
        while (got < length) {
            val n = read(from + got, out, got, length - got)
            if (n < 0) break
            got += n
        }
        return out.copyOf(got)
    }

    private fun starts() = ranges.mapNotNull { it?.removePrefix("bytes=")?.substringBefore('-')?.toLong() }

    @Test
    fun readsTheWholeSongInOrder() {
        val s = stream()
        assertArrayEquals(song, s.readAll())
        assertEquals(song.size.toLong(), s.size)
        assertNull(s.failure)
    }

    @Test
    fun everyRequestAsksForARange() {
        // A plain GET is what YouTube throttles to the speed the song plays.
        stream(chunkBytes = 1L shl 20).readAll()
        assertTrue("$ranges", ranges.all { it != null && it.startsWith("bytes=") })
        assertTrue("asks in chunks: $ranges", ranges.size >= 3)
    }

    @Test
    fun readsPastTheEndGiveMinusOne() {
        val s = stream()
        s.readAll()
        assertEquals(-1, s.read(song.size.toLong(), ByteArray(10), 0, 10))
        assertEquals(-1, s.read(song.size + 5_000L, ByteArray(10), 0, 10))
    }

    @Test
    fun jumpingBetweenTheStartAndAFarOffsetMakesNoNewRequests() {
        // Android's extractor looks at the start and past a large tag in turns while it opens a song.
        val s = stream(aheadBlocks = 8)
        val far = 2_440_354
        repeat(8) {
            assertArrayEquals(song.copyOfRange(0, 4096), s.readAll(0L, 4096))
            assertArrayEquals(song.copyOfRange(far, far + 4096), s.readAll(far.toLong(), 4096))
        }
        assertTrue("requests: ${s.requests}", s.requests <= 3)
    }

    @Test
    fun aSeekStartsARequestThereWithoutReadingWhatIsBefore() {
        val s = stream(aheadBlocks = 4)
        val at = 2_000_000
        assertArrayEquals(song.copyOfRange(at, at + 1000), s.readAll(at.toLong(), 1000))
        assertTrue("$ranges", starts().any { it in (at - 65_536L)..at.toLong() })
    }

    @Test
    fun aDroppedConnectionIsOpenedAgainWhereItStopped() {
        dropAfter = 100_000L
        val s = stream()
        assertArrayEquals(song, s.readAll())
        assertNull(s.failure)
        // The second request continues inside the block it didn't finish, not from 0.
        assertTrue("$ranges", starts().drop(1).any { it in 65_536L..100_000L })
    }

    @Test
    fun keepsTryingThroughSeveralFailures() {
        // The old FLAC reader gave up for good after three.
        failNext.set(6)
        val s = stream()
        assertArrayEquals(song, s.readAll())
        assertNull(s.failure)
    }

    @Test
    fun keepsTryingThroughRefusedConnections() {
        failNext.set(4)
        // The connection drops with no answer at all.
        failWith = { MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST) }
        val s = stream()
        assertArrayEquals(song, s.readAll())
    }

    @Test
    fun aMissingSongFailsAtOnceAndForGood() {
        failNext.set(Int.MAX_VALUE)
        failWith = { MockResponse().setResponseCode(403) }
        val s = stream()
        val started = System.nanoTime()
        try {
            s.read(0L, ByteArray(10), 0, 10)
            fail("read a refused song")
        } catch (e: IOException) {
            assertEquals("HTTP 403", e.message)
        }
        assertTrue((System.nanoTime() - started) / 1_000_000L < 2_000L)
        assertNotNull(s.failure)
        assertEquals(1, s.requests)
    }

    @Test
    fun noBytesForTheStallTimeIsAFailureTheEngineCanSee() {
        failNext.set(Int.MAX_VALUE)
        failWith = { MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE) }
        val s = stream(stallMs = 600L)
        try {
            s.read(0L, ByteArray(10), 0, 10)
            fail("read with no answer")
        } catch (e: IOException) {
            assertEquals("Stream stalled", e.message)
        }
        assertNotNull("failure is kept for the decoder to report", s.failure)
    }

    @Test
    fun awaitAnswerReturnsOnceTheServerAnswers() {
        val s = stream()
        s.awaitAnswer()
        assertEquals(song.size.toLong(), s.size)
    }

    @Test
    fun awaitAnswerThrowsWhenTheSongIsRefused() {
        failNext.set(Int.MAX_VALUE)
        failWith = { MockResponse().setResponseCode(404) }
        val s = stream()
        try {
            s.awaitAnswer()
            fail("no refusal")
        } catch (e: IOException) {
            assertEquals("HTTP 404", e.message)
        }
    }

    @Test
    fun awaitAnswerGivesUpOnASilentServerAsALostConnection() {
        failNext.set(Int.MAX_VALUE)
        failWith = { MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE) }
        val s = stream(stallMs = 600L)
        try {
            s.awaitAnswer()
            fail("no answer, no throw")
        } catch (e: IOException) {
            assertEquals("No answer from the server", e.message)
        }
        assertNotNull(s.failure)
    }

    @Test
    fun aServerThatIgnoresTheRangeIsSkippedForward() {
        ignoreRange = true
        val s = stream(aheadBlocks = 4)
        val at = 1_500_000
        assertArrayEquals(song.copyOfRange(at, at + 5000), s.readAll(at.toLong(), 5000))
        assertEquals(song.size.toLong(), s.size)
    }

    @Test
    fun aSongSentWithNoLengthEndsWhereItsBodyEnds() {
        noLength = true
        val s = stream(stallMs = 3_000L)
        assertArrayEquals(song, s.readAll())
        // Its end, not a lost connection asked for again and again.
        assertEquals(-1, s.read(song.size.toLong(), ByteArray(10), 0, 10))
        assertEquals(song.size.toLong(), s.size)
        assertNull(s.failure)
        assertTrue("requests: ${s.requests}", s.requests <= 2)
    }

    @Test
    fun closingWakesAWaitingReader() {
        failNext.set(Int.MAX_VALUE)
        failWith = { MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE) }
        val s = stream(stallMs = 30_000L)
        Thread { Thread.sleep(300); s.close() }.start()
        val started = System.nanoTime()
        try {
            s.read(0L, ByteArray(10), 0, 10)
            fail("read after close")
        } catch (_: IOException) {
        }
        assertTrue((System.nanoTime() - started) / 1_000_000L < 5_000L)
    }

    @Test
    fun theExtractorAdapterFillsEachReadWhole() {
        val s = stream()
        val source = ByteSourceDataSource(s)
        val buffer = ByteArray(200_000)
        // Spans several 64 KB blocks: one call returns all of it.
        assertEquals(200_000, source.readAt(10L, buffer, 0, 200_000))
        assertArrayEquals(song.copyOfRange(10, 200_010), buffer)
        assertEquals(song.size.toLong(), source.size)
        val tail = ByteArray(100)
        assertEquals(40, source.readAt(song.size - 40L, tail, 0, 100))
        assertEquals(-1, source.readAt(song.size.toLong(), tail, 0, 100))
    }
}
