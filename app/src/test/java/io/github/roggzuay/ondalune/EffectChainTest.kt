package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.audio.fx.EffectChain
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.data.recipe.*
import io.github.roggzuay.ondalune.audio.OndaluneAudioEngine
import kotlinx.coroutines.*
import org.junit.After
import java.io.File
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EffectChainTest {
    private val rate = 48_000
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private fun engine() = OndaluneAudioEngine(ApplicationProvider.getApplicationContext<Application>(), OpenSubsonicClient(), scope)
    @After fun close() { scope.cancel() }
    private fun signal(frames: Int, offset: Int = 0) = FloatArray(frames * 2) {
        (0.25 * sin(2 * PI * 440 * (it / 2 + offset) / rate)).toFloat()
    }

    @Test fun neutralRecipeIsBitTransparentThroughEngine() {
        val engine = engine()
        engine.vinylMode = VinylMode.OFF
        engine.crossfeed = CrossfeedLevel.OFF
        engine.setOutputVolume(1f)
        engine.setEqualizerBandsDb(List(5) { 0f })
        engine.setRecipeSound(RecipeSound(), null, null)
        val input = signal(2048)
        val output = input.copyOf()
        engine.processRealtimeStereoChunk(output, 2048, EqualizerPreset.FLAT_STUDIO, rate, reverbState = ReverbState())
        assertArrayEquals(input, output, 0f)
    }

    @Test fun recipeFromFixtureChangesOutput() {
        val sound = (RecipeCodec.decode(File("../presets/schema/fixtures/valid/full-every-effect.json").readText()) as RecipeResult.Ok).recipe.sound
        val engine = engine()
        engine.setRecipeSound(sound, null, 120f)
        val input = signal(rate)
        val output = input.copyOf()
        engine.processRealtimeStereoChunk(output, rate, EqualizerPreset.FLAT_STUDIO, rate)
        assertTrue(output.all { it.isFinite() && abs(it) <= 1f })
        assertFalse(input.contentEquals(output))
        engine.setRecipeSound(RecipeSound(eq = RecipeEq(List(5) { 0f }), vinyl = VinylMode.OFF), null, null)
    }

    @Test fun steppedSwitchHasNoClick() {
        val chain = EffectChain()
        chain.apply(RecipeSound(filter = FilterSettings(FilterMode.LOW_PASS, 1000f, 0.707f)), null, null)
        repeat(8) { n -> chain.processPre(signal(480, n * 480), 480, rate) }
        chain.apply(RecipeSound(filter = FilterSettings(FilterMode.HIGH_PASS, 1000f, 0.707f)), null, null)
        val output = signal(1920, 3840)
        chain.processPre(output, 1920, rate)
        val jump = (1 until 1920).maxOf { abs(output[it * 2] - output[(it - 1) * 2]) }
        assertTrue("filter mode switch jump=$jump", jump < 0.05f)
    }

    @Test fun enablingAndDisablingWidthFadesAcrossBlocks() {
        val chain = EffectChain()
        chain.apply(RecipeSound(), null, null)
        chain.processPre(signal(1), 1, rate)
        chain.apply(RecipeSound(width = 0f), null, null)
        val first = FloatArray(480 * 2) { if (it % 2 == 0) 0.2f else -0.2f }
        chain.processPost(first, 480, rate)
        assertEquals(0.2f, first[0], 0.001f)
        val next = FloatArray(960 * 2) { if (it % 2 == 0) 0.2f else -0.2f }
        chain.processPost(next, 960, rate)
        assertEquals(0f, next.last(), 0.001f)
        chain.apply(RecipeSound(), null, null)
        val disabled = FloatArray(1440 * 2) { if (it % 2 == 0) 0.2f else -0.2f }
        chain.processPost(disabled, 1440, rate)
        assertEquals(0f, disabled[0], 0.001f)
        assertEquals(-0.2f, disabled.last(), 0.001f)
    }

    @Test fun omittedEqUsesListenerAndExplicitEqOverridesIt() {
        val chain = EffectChain()
        val boost = RecipeEq(listOf(0f, 0f, 0f, 12f, 0f))
        chain.apply(RecipeSound(), boost, null)
        val withListener = signal(4096)
        chain.processPre(withListener, 4096, rate)
        chain.apply(RecipeSound(eq = RecipeEq(List(5) { 0f })), boost, null)
        repeat(4) { chain.processPre(signal(4096), 4096, rate) }
        val explicit = signal(4096)
        chain.processPre(explicit, 4096, rate)
        assertArrayEquals(signal(4096), explicit, 0.0001f)
        assertFalse(withListener.contentEquals(explicit))
    }

    @Test fun latestSettingCancelsAnOlderQueuedSwitch() {
        val chain = EffectChain()
        fun block() = FloatArray(480 * 2) { if (it % 2 == 0) .2f else -.2f }
        chain.processPost(block(), 480, rate)
        chain.apply(RecipeSound(width = 2f), null, null)
        chain.processPost(block(), 480, rate)
        chain.apply(RecipeSound(), null, null)
        chain.processPost(block(), 480, rate)
        chain.apply(RecipeSound(width = 2f), null, null)
        repeat(4) { chain.processPost(block(), 480, rate) }
        val result = block()
        chain.processPost(result, 480, rate)
        assertEquals(.4f, result[0], .0001f)
        assertEquals(-.4f, result[1], .0001f)
    }

    @Test fun aSwitchQueuedBehindABlendStillLandsAfterAReset() {
        val chain = EffectChain()
        fun block(frames: Int = 480) = FloatArray(frames * 2) { if (it % 2 == 0) .2f else -.2f }
        chain.apply(RecipeSound(width = 2f), null, null)
        chain.processPost(block(), 480, rate)
        // Width off starts a 20 ms blend; width back on mid-blend is queued behind it.
        chain.apply(RecipeSound(), null, null)
        chain.processPost(block(100), 100, rate)
        chain.apply(RecipeSound(width = 2f), null, null)
        chain.processPost(block(100), 100, rate)
        // A track change resets the chain, which drops the queued switch.
        chain.reset()
        repeat(4) { chain.processPost(block(), 480, rate) }
        val result = block()
        chain.processPost(result, 480, rate)
        assertEquals("the queued width must still land", .4f, result[0], .0001f)
        assertEquals(-.4f, result[1], .0001f)
    }

    @Test fun anEchoTakenBackForAnotherStepStartsFromSilence() {
        fun echo(ping: Boolean) = RecipeSound(echo = EchoSettings(100f, null, 0.6f, 0.5f, ping, 20_000f))
        val reused = EffectChain().also { it.prepare(rate) }
        reused.apply(echo(false), null, null)
        reused.processPre(signal(4800), 4800, rate)
        reused.apply(echo(true), null, null)
        reused.processPre(signal(4800, 4800), 4800, rate)
        // Ping-pong off again: the stage takes back the instance that played the first block.
        reused.apply(echo(false), null, null)
        val fresh = EffectChain().also { it.prepare(rate) }
        fresh.apply(echo(false), null, null)
        val a = signal(4800, 9600)
        val b = a.copyOf()
        reused.processPre(a, 4800, rate)
        fresh.processPre(b, 4800, rate)
        // Past the 20 ms blend, nothing from its earlier use may be heard.
        for (i in 960 * 2 until a.size) assertEquals("sample $i", b[i], a[i], 1e-6f)
    }

    @Test fun invalidFramesNeverTouchTheUnusedTail() {
        val chain = EffectChain()
        chain.apply(RecipeSound(width = 0f), null, null)
        val output = floatArrayOf(0.2f, 0f, 7f, 8f, 9f)
        chain.processPre(output, -1, rate)
        chain.processPost(output, 1, rate)
        assertArrayEquals(floatArrayOf(7f, 8f, 9f), output.copyOfRange(2, 5), 0f)
    }

    @Test fun resetClearsEchoHistory() {
        val chain = EffectChain()
        chain.apply(RecipeSound(echo = EchoSettings(20f, null, 0.7f, 0.5f, false, 20_000f)), null, null)
        val impulse = FloatArray(480 * 2).also { it[0] = 1f }
        chain.processPre(impulse, 480, rate)
        chain.reset()
        val silence = FloatArray(rate * 2)
        chain.processPre(silence, rate, rate)
        assertTrue(silence.all { it == 0f })
    }
}
