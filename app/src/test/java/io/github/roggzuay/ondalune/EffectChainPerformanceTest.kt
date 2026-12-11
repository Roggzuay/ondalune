package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.audio.OndaluneAudioEngine
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.data.recipe.*
import kotlin.math.*
import kotlin.system.measureNanoTime
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.coroutines.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EffectChainPerformanceTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    @After fun close() { scope.cancel() }
    @Test fun fullChainWithEveryEffectOnStaysWithinFiftyMsPerSecond() {
        val sound = RecipeSound(
            eq = RecipeEq(listOf(3f, -2f, 1f, 2f, -1f), 2f, 1f),
            filter = FilterSettings(FilterMode.LOW_PASS, 12_000f, 0.7f),
            echo = EchoSettings(250f, null, 0.5f, 0.25f, true, 8000f),
            movement = MovementSettings(MovementKind.CHORUS, 0.5f, 0.5f, 0.3f, 0.2f),
            pan8d = AutoPanSettings(8f, 0.5f), width = 1.5f, warmth = 0.5f,
            lofi = LofiSettings(12, 2, 0.25f), punch = 0.5f,
            reverb = ReverbState(enabled = true, preset = ReverbPreset.SMALL_ROOM, wetDryMix = 0.3f),
            vinyl = VinylMode.LIGHT
        )
        val engine = OndaluneAudioEngine(ApplicationProvider.getApplicationContext<Application>(), OpenSubsonicClient(), scope)
        engine.setRecipeSound(sound, null, 120f)
        engine.crossfeed = CrossfeedLevel.NATURAL
        engine.setOutputVolume(1f)
        val input = FloatArray(96_000) { (0.1 * sin(2 * PI * 440 * (it / 2) / 48_000)).toFloat() }
        val samples = input.copyOf()
        val times = (0 until 30).map { n ->
            input.copyInto(samples)
            val elapsedMs = measureNanoTime {
                engine.processRealtimeStereoChunk(samples, 48_000, EqualizerPreset.FLAT_STUDIO, 48_000)
            } / 1_000_000.0
            assertTrue(samples.all { it.isFinite() })
            elapsedMs.takeIf { n >= 10 }
        }.filterNotNull().sorted()
        val elapsedMs = (times[9] + times[10]) / 2
        println("full effects chain 48 kHz stereo elapsedMs=$elapsedMs budgetMs=50")
        assertTrue("full chain elapsedMs=$elapsedMs budgetMs=50", elapsedMs <= 50)
    }

    /**
     * Echo's delay lines are 3 MB at 48 kHz. Switching Echo on, flipping ping-pong or picking a
     * division used to make a new pair on the PCM thread for every tap; they are sized once when
     * the PCM path starts. Counts only what the audio thread allocates while it processes.
     */
    @Test fun steppingEchoWhilePlayingAllocatesNoNewDelayLine() {
        val bean = java.lang.management.ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
        assertTrue("this JVM can measure allocation", bean.isThreadAllocatedMemorySupported && bean.isThreadAllocatedMemoryEnabled)
        val rate = 48_000
        val engine = OndaluneAudioEngine(ApplicationProvider.getApplicationContext<Application>(), OpenSubsonicClient(), scope)
        engine.setOutputVolume(1f)
        engine.enterPcmPath(rate)
        val input = FloatArray(1024 * 2) { (0.1 * sin(2 * PI * 440 * (it / 2) / rate)).toFloat() }
        val samples = input.copyOf()
        val thread = Thread.currentThread().id
        var allocated = 0L
        fun play(chunks: Int) = repeat(chunks) {
            input.copyInto(samples)
            val before = bean.getThreadAllocatedBytes(thread)
            engine.processRealtimeStereoChunk(samples, 1024, EqualizerPreset.FLAT_STUDIO, rate)
            allocated += bean.getThreadAllocatedBytes(thread) - before
        }
        fun echo(division: EchoDivision, pingPong: Boolean, mix: Float = .3f) =
            RecipeSound(echo = EchoSettings(null, division, .5f, mix, pingPong, 8_000f))
        val steps = listOf(
            echo(EchoDivision.QUARTER, false), echo(EchoDivision.QUARTER, true), echo(EchoDivision.EIGHTH, true),
            echo(EchoDivision.BAR, false), echo(EchoDivision.HALF, false), echo(EchoDivision.HALF, true),
            echo(EchoDivision.SIXTEENTH, true, mix = 0f), echo(EchoDivision.SIXTEENTH, false)
        )
        // Warm up: every kind of step once (class loading, JIT, the blend's scratch block).
        steps.forEach { engine.setRecipeSound(it, null, 120f); play(4) }
        allocated = 0L
        repeat(3) { steps.forEach { engine.setRecipeSound(it, null, 120f); play(4) } }
        val oneDelayLine = rate * 8L * Float.SIZE_BYTES
        println("echo steps=${steps.size * 3} allocatedBytes=$allocated oneDelayLineBytes=$oneDelayLine")
        assertTrue("PCM thread allocated $allocated bytes over ${steps.size * 3} echo steps; one delay line is $oneDelayLine",
            allocated < oneDelayLine)
    }
}
