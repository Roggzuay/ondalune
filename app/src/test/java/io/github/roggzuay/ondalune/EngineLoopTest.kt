package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.audio.OndaluneAudioEngine
import io.github.roggzuay.ondalune.audio.PcmSource
import io.github.roggzuay.ondalune.audio.QueuedSource
import io.github.roggzuay.ondalune.audio.TransitionMixer
import io.github.roggzuay.ondalune.data.model.EqualizerPreset
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Loop through the real engine: the chunk the PCM pipeline renders before the AudioTrack, with the
 * loop stage ahead of the effects, and the things that must end a running loop.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EngineLoopTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val engine = OndaluneAudioEngine(app, OpenSubsonicClient(), scope)
    private val rate = 48_000
    private val chunk = 1024

    /** A -20 dBFS sine at [hz] that really ends after [frames] frames; [claimsFrames] is what it reports. */
    private class SineSource(
        private val hz: Double,
        private val frames: Long,
        private val claimsFrames: Long = frames
    ) : PcmSource {
        override val sampleRate = 48_000
        override val durationFrames get() = claimsFrames
        override var positionFrames = 0L
        override fun read(dst: FloatArray, offset: Int, frames: Int): Int {
            val n = minOf(frames.toLong(), this.frames - positionFrames).toInt().coerceAtLeast(0)
            for (i in 0 until n) {
                val v = (0.1 * sin(2.0 * PI * hz * (positionFrames + i) / sampleRate)).toFloat()
                dst[(offset + i) * 2] = v
                dst[(offset + i) * 2 + 1] = v
            }
            positionFrames += n
            return n
        }
        override fun seekTo(ms: Long) { positionFrames = (ms * sampleRate / 1000L).coerceIn(0L, frames) }
        override fun release() {}
    }

    private fun track(id: String, number: Int = 1) = SubsonicTrack(
        id = id, serverId = 1, title = id, artist = "x", artistId = "x", album = "a", albumId = "a",
        durationSec = 10, bitRate = 0, suffix = "WAV", trackNumber = number
    )

    private fun mixerOf(source: PcmSource, id: String = "one") =
        TransitionMixer(QueuedSource(track(id), source, 10_000L))

    private val buf = FloatArray(chunk * 2)
    private val result = TransitionMixer.Result()

    /** Renders engine chunks until [out] holds at least [frames] left-channel samples. */
    private fun renderUntil(mixer: TransitionMixer, session: Int, out: MutableList<Float>, frames: Int, before: (Int) -> Unit = {}) {
        while (out.size < frames) {
            before(out.size)
            val n = engine.renderPcmChunk(mixer, buf, chunk, result, rate, session)
            for (i in 0 until n) out += buf[i * 2]
            if (result.ended) break
        }
    }

    private fun rmsDb(samples: List<Float>): Double =
        20.0 * log10(sqrt(samples.sumOf { it.toDouble() * it } / samples.size))

    @Before
    fun flat() {
        engine.setEqualizerBandsDb(List(5) { 0f })
        engine.setOutputVolume(1f)
    }

    @After
    fun tearDown() {
        engine.setEqualizerBandsDb(List(5) { 0f })
        scope.cancel()
    }

    @Test
    fun canLoopFalseWhenNotPcmPath() {
        // Nothing on the PCM pipeline yet. (The MediaPlayer fallback and the Dolby engine both leave
        // the PCM path through releasePlayerInternal, covered by the released case below; their own
        // dolby/mediaPlayer clauses need a real MediaPlayer or Dolby output and aren't driven here.)
        assertFalse(engine.canLoop())
        assertFalse(engine.triggerLoop(0, 500, 4))
        assertNull(engine.loopState.value)

        val session = engine.enterPcmPath(rate)
        assertTrue(engine.canLoop())

        // Mid-crossfade the shortcut does nothing either.
        val mixer = mixerOf(SineSource(440.0, rate.toLong())).apply {
            next = QueuedSource(track("two", number = 5), SineSource(440.0, rate.toLong()), 1_000L)
            crossfadeFrames = 12_000
        }
        renderUntil(mixer, session, ArrayList(), 40_000)
        assertTrue(mixer.isFading)
        assertFalse(engine.canLoop())
        assertFalse(engine.triggerLoop(0, 250, 2))
        assertNull(engine.loopState.value)
    }

    @Test fun codecMicrosecondTimestampsDoNotCancelARunningLoop() {
        val session = engine.enterPcmPath(rate)
        val sine = SineSource(440.0, rate * 10L)
        val codecLike = object : PcmSource by sine {
            override val positionFrames: Long get() {
                val anchor = sine.positionFrames / 4096 * 4096
                return (anchor * 1_000_000L / rate) * rate / 1_000_000L + sine.positionFrames % 4096
            }
        }
        val mixer = mixerOf(codecLike)
        assertTrue(engine.triggerLoop(0, 500, 4))
        val out = ArrayList<Float>()
        renderUntil(mixer, session, out, 60_000)
        assertEquals(3, engine.loopState.value?.passIndex)
        assertEquals(24_000L, sine.positionFrames)
    }

    @Test
    fun canLoopFalseOnceThePcmPipelineIsReleased() {
        engine.enterPcmPath(rate)
        assertTrue(engine.canLoop())
        // What a switch to the MediaPlayer fallback or the Dolby engine goes through first.
        engine.release()
        assertFalse(engine.canLoop())
        assertFalse(engine.triggerLoop(0, 500, 2))
    }

    @Test
    fun anOldPipelineFadingDoesNotBlockTheNewOne() {
        val old = engine.enterPcmPath(rate)
        val oldMixer = mixerOf(SineSource(440.0, rate.toLong())).apply {
            next = QueuedSource(track("two", number = 5), SineSource(440.0, rate.toLong()), 1_000L)
            crossfadeFrames = 12_000
        }
        renderUntil(oldMixer, old, ArrayList(), 40_000)
        assertTrue(oldMixer.isFading)

        // A new song starts while the old audio thread is still finishing its last chunk mid-fade.
        engine.release()
        engine.enterPcmPath(rate)
        engine.renderPcmChunk(oldMixer, buf, chunk, result, rate, old)
        assertTrue(oldMixer.isFading)
        assertTrue("the old pipeline's fade is not the new one's", engine.canLoop())
    }

    @Test
    fun positionKeepsRisingThroughACrossfade() {
        val session = engine.enterPcmPath(rate)
        val mixer = mixerOf(SineSource(440.0, rate.toLong())).apply {
            next = QueuedSource(track("two", number = 5), SineSource(440.0, 10L * rate), 10_000L)
            crossfadeFrames = 12_000
        }
        var last = -1L
        var fadeChunks = 0
        var guard = 0
        while (guard++ < 1_000) {
            engine.renderPcmChunk(mixer, buf, chunk, result, rate, session)
            if (result.advanced) break
            val position = engine.outputPositionMs(mixer, rate, session)
            assertTrue("position $position after $last (fading: ${mixer.isFading})", position > last)
            last = position
            if (mixer.isFading) fadeChunks++
        }
        assertTrue(result.advanced)
        assertTrue(fadeChunks > 5)
    }

    @Test
    fun loopShorterThanTheMinimumIsRefused() {
        engine.enterPcmPath(rate)
        assertFalse(engine.triggerLoop(0, 249, 4))
        assertNull(engine.loopState.value)
        assertTrue(engine.triggerLoop(0, 250, 4))
        assertEquals(250L, engine.loopState.value?.lengthMs)
    }

    @Test
    fun seekCancelsRunningLoop() {
        val session = engine.enterPcmPath(rate)
        val mixer = mixerOf(SineSource(440.0, 10L * rate))
        assertTrue(engine.triggerLoop(0, 500, 4))
        renderUntil(mixer, session, ArrayList(), 30_000)
        assertEquals(2, engine.loopState.value?.passIndex)
        // The decoder is held at the end of the stretch while the ring plays it again.
        assertEquals(24_000L, mixer.current.source.positionFrames)

        engine.seekTo(3_000)
        assertNull(engine.loopState.value)
        engine.applyPendingSeek(mixer, rate, session)
        assertEquals(144_000L, mixer.current.source.positionFrames)

        renderUntil(mixer, session, ArrayList(), 10 * chunk)
        assertEquals(144_000L + 10 * chunk, mixer.current.source.positionFrames)
        assertNull(engine.loopState.value)
    }

    @Test
    fun loopAtSeeksAnywhereAndRepeatsThatStretchExactly() {
        val session = engine.enterPcmPath(rate)
        val mixer = mixerOf(SineSource(440.0, 10L * rate))
        renderUntil(mixer, session, ArrayList(), 5 * chunk)
        // Far past anything the ring holds, then back before where playback now is.
        for (startMs in listOf(6_000L, 2_000L)) {
            assertTrue(engine.loopAt(startMs, 500, 3))
            engine.applyPendingSeek(mixer, rate, session)
            assertEquals(startMs, engine.loopState.value?.startSongMs)
            val end = (startMs + 500) * rate / 1000
            renderUntil(mixer, session, ArrayList(), 2 * 24_000)
            assertEquals("the song waits at the end of the stretch", end, mixer.current.source.positionFrames)
            assertTrue((engine.loopState.value?.passIndex ?: 0) >= 2)
            renderUntil(mixer, session, ArrayList(), 2 * 24_000)
            assertNull("three times in all, then the song goes on", engine.loopState.value)
            assertTrue(mixer.current.source.positionFrames > end)
        }
    }

    @Test
    fun onlyTheNewestLoopAtIsArmedAndAPlainSeekDropsIt() {
        val session = engine.enterPcmPath(rate)
        val mixer = mixerOf(SineSource(440.0, 10L * rate))
        engine.loopAt(6_000, 500, 3)
        engine.loopAt(4_000, 500, 3)
        engine.applyPendingSeek(mixer, rate, session)
        assertEquals(4_000L, engine.loopState.value?.startSongMs)

        engine.loopAt(6_000, 500, 3)
        engine.seekTo(6_000)
        engine.applyPendingSeek(mixer, rate, session)
        renderUntil(mixer, session, ArrayList(), 2 * 24_000)
        assertNull(engine.loopState.value)
    }

    @Test
    fun loopAtRefusesWhenLoopCantRun() {
        assertFalse(engine.loopAt(1_000, 500, 3))
        assertNull(engine.loopState.value)
    }

    @Test
    fun trackChangeCancelsLoop() {
        val session = engine.enterPcmPath(rate)
        val mixer = mixerOf(SineSource(440.0, 10L * rate))
        assertTrue(engine.triggerLoop(0, 500, 4))
        renderUntil(mixer, session, ArrayList(), 30_000)
        assertEquals(2, engine.loopState.value?.passIndex)

        // Skip / a new song picked: the loop ends at once, before the new song has even loaded.
        engine.playTrack(
            track("next"),
            SubsonicServerConfig(name = "s", baseUrl = "http://127.0.0.1:9", username = "u", passwordOrToken = "p"),
            EqualizerPreset.FLAT_STUDIO
        )
        assertNull(engine.loopState.value)
        assertFalse(engine.canLoop())
    }

    @Test
    fun handOverToTheNextSongCancelsLoop() {
        val session = engine.enterPcmPath(rate)
        // A stream that says 10 s but stops after 30 000 frames, with the next song lined up gapless.
        val mixer = mixerOf(SineSource(440.0, 30_000L, claimsFrames = 0L)).apply {
            next = QueuedSource(track("two", number = 2), SineSource(440.0, 10L * rate), 10_000L)
            gapless = true
        }
        assertTrue(engine.triggerLoop(400, 500, 3))
        var advanced = false
        val out = ArrayList<Float>()
        while (!advanced && out.size < 100_000) {
            val n = engine.renderPcmChunk(mixer, buf, chunk, result, rate, session)
            for (i in 0 until n) out += buf[i * 2]
            advanced = result.advanced
        }
        assertTrue(advanced)
        assertNull(engine.loopState.value)
        // The new song plays on from its own decoder; nothing of the old song's ring comes back.
        val before = mixer.current.source.positionFrames
        renderUntil(mixer, session, ArrayList(), 5 * chunk)
        assertEquals(before + 5 * chunk, mixer.current.source.positionFrames)
    }

    @Test
    fun loopBeforeACrossfadeRepeatsInsteadOfFading() {
        val session = engine.enterPcmPath(rate)
        val source = SineSource(440.0, rate.toLong())
        val mixer = mixerOf(source).apply {
            next = QueuedSource(track("two", number = 5), SineSource(440.0, 10L * rate), 10_000L)
            crossfadeFrames = 12_000
        }
        // 19 200 + 24 000 would run into the fade, which starts at 36 000.
        assertTrue(engine.triggerLoop(400, 500, 3))
        var out = 0
        val passes = ArrayList<Int>()
        var fadeStartedAt = -1
        while (out < 90_000) {
            out += engine.renderPcmChunk(mixer, buf, chunk, result, rate, session)
            val state = engine.loopState.value
            if (state != null) {
                if (passes.lastOrNull() != state.passIndex) passes += state.passIndex
                assertEquals(350L, state.lengthMs)
                assertFalse("no fade while the loop runs", mixer.isFading)
                assertTrue(source.positionFrames <= 36_000L)
            }
            if (mixer.isFading && fadeStartedAt < 0) fadeStartedAt = out
        }
        assertEquals(listOf(1, 2, 3), passes)
        // The fade comes once the last pass is done: 36 000 frames plus two passes of 16 800.
        assertTrue("fade started at $fadeStartedAt", fadeStartedAt > 36_000 + 2 * 16_800)
        assertNull(engine.loopState.value)
    }

    @Test
    fun streamEndingEarlyLoopsUpToWhereItStopped() {
        val session = engine.enterPcmPath(rate)
        // Says 10 s (metadata), stops after 32 000 frames, nothing queued after it.
        val mixer = mixerOf(SineSource(440.0, 32_000L, claimsFrames = 0L))
        assertTrue(engine.triggerLoop(400, 500, 3))
        var out = 0
        var guard = 0
        while (guard++ < 1_000) {
            out += engine.renderPcmChunk(mixer, buf, chunk, result, rate, session)
            if (result.ended) {
                assertNull("the song ends only after the loop", engine.loopState.value)
                break
            }
        }
        assertTrue(result.ended)
        assertEquals(32_000 + 2 * 12_800, out)
    }

    @Test
    fun effectsApplyToLoopedAudio() {
        val session = engine.enterPcmPath(rate)
        val mixer = mixerOf(SineSource(910.0, 10L * rate))
        assertTrue(engine.triggerLoop(0, 500, 2))
        val out = ArrayList<Float>()
        var changed = false
        renderUntil(mixer, session, out, 48_000) { at ->
            if (!changed && at >= 24_000) {
                // Pass 2 starts here: an EQ change made now must be heard on the repeated audio.
                assertEquals(2, engine.loopState.value?.passIndex)
                engine.setEqualizerBandsDb(listOf(0f, 0f, 0f, 12f, 0f))
                changed = true
            }
        }
        assertTrue(changed)
        // Same song frames (12 000 until 24 000), first and second pass.
        val pass1 = rmsDb(out.subList(12_000, 24_000))
        val pass2 = rmsDb(out.subList(36_000, 48_000))
        assertTrue("pass 1 %.2f dB, pass 2 %.2f dB".format(pass1, pass2), abs(pass2 - pass1) > 3.0)
        // The loop really replayed: the decoder never went past the stretch.
        assertEquals(24_000L, mixer.current.source.positionFrames)
    }
}
