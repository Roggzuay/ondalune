package io.github.roggzuay.ondalune.audio

import android.content.Context
import android.os.Process
import android.util.LruCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.sqrt

/**
 * How loud a song is along its length, for the Loop card's bar: the RMS of each short block of
 * interleaved stereo frames, read once in order. RMS rather than peak, since a loud master peaks
 * near full scale everywhere and would draw a flat wall.
 */
internal class LoudnessMeter(private val blockFrames: Int) {
    private var blocks = FloatArray(1024)
    private var count = 0
    private var sum = 0.0
    private var inBlock = 0

    /** Adds [frames] interleaved stereo frames from [samples]. */
    fun add(samples: FloatArray, frames: Int) {
        for (i in 0 until frames) {
            val l = samples[2 * i]
            val r = samples[2 * i + 1]
            sum += (l * l + r * r) / 2.0
            if (++inBlock == blockFrames) closeBlock()
        }
    }

    private fun closeBlock() {
        if (count == blocks.size) blocks = blocks.copyOf(count * 2)
        blocks[count++] = sqrt(sum / inBlock).toFloat()
        sum = 0.0
        inBlock = 0
    }

    /**
     * The song as [n] bars from 0 to 1, each the loudest block in its stretch, the loudest bar at 1.
     * Null for silence or nothing read.
     */
    fun bars(n: Int): FloatArray? {
        if (inBlock > 0) closeBlock()
        if (count == 0 || n <= 0) return null
        val out = FloatArray(n)
        // Each bar covers its own stretch of blocks; with fewer blocks than bars, a block spans several.
        for (i in 0 until n) {
            val from = (i.toLong() * count / n).toInt()
            val to = maxOf(from + 1, ((i + 1).toLong() * count / n).toInt())
            for (b in from until to) if (blocks[b] > out[i]) out[i] = blocks[b]
        }
        val loudest = out.max()
        if (loudest <= 0f) return null
        for (i in out.indices) out[i] /= loudest
        return out
    }
}

/** Bars across the Loop card's bar: about one per 1.5 dp on a phone. */
const val WaveformBars = 200

/** Reads [source] to its end into [bars] bars; releases it. */
internal suspend fun waveformOf(source: PcmSource, bars: Int = WaveformBars): FloatArray? {
    try {
        // A twentieth of a second: finer than one bar of a 10-second song.
        val meter = LoudnessMeter((source.sampleRate / 20).coerceAtLeast(1))
        val chunk = FloatArray(4096 * 2)
        while (true) {
            currentCoroutineContext().ensureActive()
            val read = source.read(chunk, 0, 4096)
            if (read <= 0) break
            meter.add(chunk, read)
            if (read < 4096) break
        }
        return meter.bars(bars)
    } finally {
        runCatching { source.release() }
    }
}

/**
 * Waveforms of songs on this phone, decoded once each in the background and kept for the last few.
 * A streamed song with no copy here gets none: nothing is downloaded for it.
 */
class SongWaveforms(private val read: suspend (String) -> FloatArray?) {
    constructor(context: Context) : this({ path -> decodeWaveform(context, path) })

    private val cache = LruCache<String, FloatArray>(16)

    // One song at a time, so it never takes more than one core from playback.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val worker = Dispatchers.IO.limitedParallelism(1)

    /** The waveform of the file at [path], or null if it can't be read. */
    suspend fun of(path: String): FloatArray? = withContext(worker) {
        val key = "$path:${fingerprint(path)}"
        cache.get(key)?.let { return@withContext it.takeUnless { bars -> bars === NoWaveform } }
        val previous = Process.getThreadPriority(Process.myTid())
        Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
        try {
            val bars = try { read(path) } catch (e: CancellationException) { throw e } catch (_: Throwable) { return@withContext null }
            // A silent song is remembered as having none, so it isn't read again; a failed read is tried again.
            cache.put(key, bars ?: NoWaveform)
            bars
        } finally {
            Process.setThreadPriority(previous)
        }
    }

    // The length only: playing a saved-ahead copy touches its date, and that must not make it a new song.
    private fun fingerprint(path: String) = File(path).takeIf { it.exists() }?.length()?.toString() ?: ""

    companion object {
        private val NoWaveform = FloatArray(0)

        private suspend fun decodeWaveform(context: Context, path: String): FloatArray? {
            if (path.endsWith(".wav", ignoreCase = true)) {
                runCatching { WavPcmSource(File(path)) }.getOrNull()?.let { return waveformOf(it) }
            }
            val opened = OpenedAudio.open(context, path) ?: return null
            val source = CodecPcmSource.from(opened) ?: return null
            return waveformOf(source)
        }
    }
}
