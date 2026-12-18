package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.LoudnessMeter
import io.github.roggzuay.ondalune.audio.PcmSource
import io.github.roggzuay.ondalune.audio.SongWaveforms
import io.github.roggzuay.ondalune.audio.waveformOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A song of [seconds] at 1000 frames a second whose level at each second is [level]. */
private class SteadySource(private val seconds: Int, private val level: (Int) -> Float) : PcmSource {
    override val sampleRate = 1000
    override val durationFrames = seconds * 1000L
    override var positionFrames = 0L
    var released = false
    override fun read(dst: FloatArray, offset: Int, frames: Int): Int {
        val n = minOf(frames.toLong(), durationFrames - positionFrames).toInt()
        for (i in 0 until n) {
            // A square wave: its RMS is its level.
            val v = level(((positionFrames + i) / 1000).toInt()) * if ((positionFrames + i) % 2 == 0L) 1f else -1f
            dst[2 * (offset + i)] = v
            dst[2 * (offset + i) + 1] = v
        }
        positionFrames += n
        return n
    }
    override fun seekTo(ms: Long) { positionFrames = ms }
    override fun release() { released = true }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SongWaveformTest {
    private fun meter(levels: List<Float>, blockFrames: Int = 10): LoudnessMeter {
        val m = LoudnessMeter(blockFrames)
        for (level in levels) {
            val block = FloatArray(blockFrames * 2) { if (it / 2 % 2 == 0) level else -level }
            m.add(block, blockFrames)
        }
        return m
    }

    @Test fun aQuietVerseAndALoudChorusShowAsLowThenFull() {
        val bars = meter(List(50) { .1f } + List(50) { .8f }).bars(10)!!
        assertEquals(10, bars.size)
        for (i in 0 until 5) assertEquals(.125f, bars[i], .001f)
        for (i in 5 until 10) assertEquals(1f, bars[i], .001f)
    }

    @Test fun eachBarIsTheLoudestMomentInItsStretch() {
        // One loud hit in a quiet stretch still shows: a drum hit is what one aims a loop at.
        val bars = meter(List(30) { if (it == 4) .9f else .1f }).bars(3)!!
        assertEquals(1f, bars[0], .001f)
        assertEquals(.1f / .9f, bars[1], .001f)
    }

    @Test fun aShortSongStillFillsEveryBar() {
        val bars = meter(listOf(.2f, .4f, .8f)).bars(9)!!
        assertTrue("no gaps: ${bars.toList()}", bars.all { it > 0f })
        assertEquals(.25f, bars[0], .001f)
        assertEquals(1f, bars[8], .001f)
    }

    @Test fun aPartBlockAtTheEndCounts() {
        val m = LoudnessMeter(100)
        m.add(FloatArray(2 * 150) { .5f }, 150)
        val bars = m.bars(2)!!
        assertEquals(1f, bars[0], .001f)
        assertEquals(1f, bars[1], .001f)
    }

    @Test fun silenceOrNothingGivesNoWaveform() {
        assertNull(meter(List(20) { 0f }).bars(10))
        assertNull(LoudnessMeter(10).bars(10))
        assertNull(meter(listOf(.5f)).bars(0))
    }

    @Test fun readsTheWholeSongInOrderAndLetsItGo() = runBlocking {
        val song = SteadySource(20) { if (it < 10) .2f else .6f }
        val bars = waveformOf(song, bars = 4)!!
        assertEquals(20_000L, song.positionFrames)
        assertTrue(song.released)
        assertEquals(.2f / .6f, bars[0], .01f)
        assertEquals(1f, bars[3], .01f)
    }

    @Test fun aSourceThatFailsIsStillReleased() {
        var released = false
        val song = object : PcmSource by SteadySource(5, { .5f }) {
            override fun read(dst: FloatArray, offset: Int, frames: Int): Int = error("bad file")
            override fun release() { released = true }
        }
        assertThrows(IllegalStateException::class.java) { runBlocking { waveformOf(song) } }
        assertTrue(released)
    }

    @Test fun aSongIsDecodedOnceAndAFailureIsNotRemembered() = runBlocking {
        var reads = 0
        var fail = true
        val waveforms = SongWaveforms { reads++; if (fail) error("unreadable") else floatArrayOf(1f) }
        assertNull(waveforms.of("/nowhere/song.flac"))
        fail = false
        assertArrayEquals(floatArrayOf(1f), waveforms.of("/nowhere/song.flac"), 0f)
        assertArrayEquals(floatArrayOf(1f), waveforms.of("/nowhere/song.flac"), 0f)
        assertEquals("one failed read, one good, then the kept copy", 2, reads)
    }

    @Test fun aSilentSongIsReadOnceAndStillShowsNone() = runBlocking {
        var reads = 0
        val waveforms = SongWaveforms { reads++; null }
        assertNull(waveforms.of("/nowhere/silence.flac"))
        assertNull(waveforms.of("/nowhere/silence.flac"))
        assertEquals(1, reads)
    }

    @Test fun aNewDateOnTheSameFileIsNotANewSong() = runBlocking {
        // Playing a saved-ahead copy touches its date each time.
        val file = java.io.File.createTempFile("song", ".flac").apply { writeBytes(ByteArray(64)); deleteOnExit() }
        var reads = 0
        val waveforms = SongWaveforms { reads++; floatArrayOf(0.5f) }
        waveforms.of(file.path)
        file.setLastModified(file.lastModified() + 60_000)
        waveforms.of(file.path)
        assertEquals(1, reads)
        file.appendBytes(ByteArray(64))
        waveforms.of(file.path)
        assertEquals("a file that grew is read again", 2, reads)
    }

    @Test fun closingTheCardCancelsTheReadRatherThanFailingIt() {
        val waveforms = SongWaveforms { throw CancellationException("card closed") }
        assertThrows(CancellationException::class.java) { runBlocking { waveforms.of("/nowhere/a.mp3") } }
    }
}
