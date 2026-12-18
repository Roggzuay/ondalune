package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.LoudnessMeter
import io.github.roggzuay.ondalune.audio.WaveformBars
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reducing a song to its waveform must cost little next to decoding it, which the phone does anyway. */
class SongWaveformPerformanceTest {
    @Test fun aFourMinuteSongReducesUnder300ms() {
        val rate = 44_100
        val chunk = FloatArray(4096 * 2) { ((it * 7919) % 2000 - 1000) / 1000f }
        val chunks = 240 * rate / 4096
        fun reduce(): Double {
            val started = System.nanoTime()
            val meter = LoudnessMeter(rate / 20)
            repeat(chunks) { meter.add(chunk, 4096) }
            meter.bars(WaveformBars)
            return (System.nanoTime() - started) / 1_000_000.0
        }
        repeat(3) { reduce() }
        val timings = List(5) { reduce() }.sorted()
        println("Waveform of a 4-minute song: median ${timings[2]} ms (budget 300 ms)")
        assertTrue("Waveform reduction median ${timings[2]} ms exceeds 300 ms", timings[2] <= 300.0)
    }
}
