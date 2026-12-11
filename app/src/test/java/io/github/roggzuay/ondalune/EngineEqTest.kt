package io.github.roggzuay.ondalune

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.model.EqualizerPreset
import io.github.roggzuay.ondalune.data.model.ReverbState
import io.github.roggzuay.ondalune.data.model.snapshot
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.ui.viewmodel.SoundController
import io.github.roggzuay.ondalune.audio.OndaluneAudioEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlin.math.PI
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The five sliders on screen have to move five different parts of the sound, all the way through
 * the real engine, and a slider pushed to +12 has to be kept at +12.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EngineEqTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val engine = OndaluneAudioEngine(app, OpenSubsonicClient(), scope)
    private val rate = 48_000

    @Before
    fun flat() {
        engine.setEqualizerBandsDb(List(5) { 0f })
        engine.setOutputVolume(1f)
    }

    @After
    fun flatAgain() {
        engine.setEqualizerBandsDb(List(5) { 0f })
        scope.cancel()
    }

    /** What a -20 dBFS sine at [hz] comes out as through the engine, in dB relative to going in. */
    private fun engineGainDbAt(hz: Float): Float {
        val amplitude = 0.1
        val frames = 480
        val chunks = 60
        var sum = 0.0
        var counted = 0
        var at = 0
        repeat(chunks) { n ->
            val buf = FloatArray(frames * 2)
            for (f in 0 until frames) {
                val v = (amplitude * sin(2.0 * PI * hz * (at + f) / rate)).toFloat()
                buf[f * 2] = v
                buf[f * 2 + 1] = v
            }
            engine.processRealtimeStereoChunk(
                samples = buf,
                frameCount = frames,
                eqPreset = EqualizerPreset.FLAT_STUDIO,
                sampleRate = rate,
                reverbState = ReverbState()
            )
            // Judge the second half, once the filters and the pre-gain have settled.
            if (n >= chunks / 2) {
                for (f in 0 until frames) sum += buf[f * 2].toDouble().pow(2)
                counted += frames
            }
            at += frames
        }
        val rms = sqrt(sum / counted)
        val inRms = amplitude / sqrt(2.0)
        return (20.0 * log10(rms / inRms)).toFloat()
    }

    @Test
    fun shelvesReachTheRealtimeEngineAndReset() {
        engine.setEqualizerBandsDb(List(5) { 0f }, bassDb = 6f, trebleDb = -6f)
        assertTrue(engineGainDbAt(40f) - engineGainDbAt(1000f) > 5f)
        assertTrue(engineGainDbAt(1000f) - engineGainDbAt(18000f) > 5f)
        engine.setEqualizerBandsDb(List(5) { 0f })
        assertEquals(0f, engineGainDbAt(40f), .1f)
    }

    @Test
    fun secondBandIsHeardThroughTheEngine() {
        engine.setEqualizerBandsDb(listOf(0f, 6f, 0f, 0f, 0f))
        assertTrue(engineGainDbAt(230f) - engineGainDbAt(60f) > 5f)
    }

    @Test
    fun fourthBandIsHeardThroughTheEngine() {
        engine.setEqualizerBandsDb(listOf(0f, 0f, 0f, 6f, 0f))
        assertTrue(engineGainDbAt(3600f) - engineGainDbAt(910f) > 5f)
    }

    @Test
    fun flatLeavesTheSoundAlone() {
        assertEquals(0f, engineGainDbAt(1000f), 0.01f)
    }

    /**
     * Loudest sample once the filters and the pre-gain have settled (the first few buffers are
     * skipped; the pre-gain may glide there). The master clamp holds anything louder at exactly 1.
     */
    private fun settledPeak(hz: Double, amplitude: Double): Float {
        val frames = 480
        var at = 0
        var peak = 0f
        repeat(40) { n ->
            val buf = FloatArray(frames * 2)
            for (f in 0 until frames) {
                val v = (amplitude * sin(2.0 * PI * hz * (at + f) / rate)).toFloat()
                buf[f * 2] = v
                buf[f * 2 + 1] = v
            }
            engine.processRealtimeStereoChunk(buf, frames, EqualizerPreset.FLAT_STUDIO, rate, reverbState = ReverbState())
            if (n >= 3) for (s in buf) peak = maxOf(peak, kotlin.math.abs(s))
            at += frames
        }
        return peak
    }

    @Test
    fun aBoostIsTurnedDownSoTheMusicDoesNotClip() {
        // Without the pre-gain this tone would come out at about 2.0 and be flattened at 1.0.
        engine.setEqualizerBandsDb(listOf(0f, 0f, 12f, 0f, 0f))
        val peak = settledPeak(910.0, 0.5)
        assertTrue("peak=$peak", peak < 0.99f)
    }

    @Test
    fun everyBandBoostedStillDoesNotClip() {
        engine.setEqualizerBandsDb(List(5) { 12f })
        val peak = settledPeak(910.0, 0.8)
        assertTrue("peak=$peak", peak < 0.99f)
    }

    @Test
    fun twelveIsKeptNotTen() {
        val prefs = app.getSharedPreferences("engine_eq_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val sound = SoundController(prefs, engine) { }
        sound.updateCustomEqBand(0, 12f)
        assertEquals(12f, sound.customEqBands.value[0], 0f)
        sound.updateCustomEqBand(0, -12f)
        assertEquals(-12f, sound.customEqBands.value[0], 0f)
        sound.updateCustomEqBand(0, 40f)
        assertEquals(12f, sound.customEqBands.value[0], 0f)
    }

    @Test
    fun twelveDbSurvivesSavingAndReloadingACurve() {
        val prefs = app.getSharedPreferences("engine_eq_reload_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val first = SoundController(prefs, engine) { }
        first.updateCustomEqBand(0, 12f)
        first.updateCustomEqBand(4, -12f)
        first.saveEqCurve("Big")

        // A second controller on the same prefs is what the next launch of the app is.
        val next = SoundController(prefs, engine) { }
        assertEquals(12f, next.customEqBands.value[0], 0f)
        assertEquals(-12f, next.customEqBands.value[4], 0f)
        val curve = next.savedEqCurves.value.single { it.name == "Big" }
        assertEquals(12f, curve.bandsDb[0], 0f)
        assertEquals(-12f, curve.bandsDb[4], 0f)

        // And a sound saved for a song, as the database stores it, reads back whole too.
        val stored = first.currentSnapshot().stored()
        val back = stored.snapshot()
        assertEquals(12f, back.eqBandsDb[0], 0f)
        assertEquals(-12f, back.eqBandsDb[4], 0f)
    }
}
