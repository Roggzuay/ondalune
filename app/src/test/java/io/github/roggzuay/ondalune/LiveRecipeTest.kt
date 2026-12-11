package io.github.roggzuay.ondalune

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.data.recipe.*
import io.github.roggzuay.ondalune.ui.viewmodel.SoundController
import io.github.roggzuay.ondalune.audio.OndaluneAudioEngine
import kotlinx.coroutines.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveRecipeTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val prefs = app.getSharedPreferences("live_recipe_test", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val engine = OndaluneAudioEngine(app, OpenSubsonicClient(), scope)
    @After fun close() { scope.cancel() }
    private fun controller() = SoundController(prefs, engine) {}
    private val effects = RecipeSound(
        filter = FilterSettings(FilterMode.LOW_PASS, 3400f, 1.2f),
        echo = EchoSettings(320f, null, .3f, .4f, true, 8000f),
        movement = MovementSettings(MovementKind.CHORUS, .7f, .4f, .3f, .2f),
        pan8d = AutoPanSettings(8f, .4f), width = 1.3f, warmth = .2f,
        lofi = LofiSettings(12, 3, .2f), punch = .3f, vinyl = VinylMode.entries.last()
    )
    private fun encoded(sound: RecipeSound) = RecipeCodec.encode(SoundRecipe("live", sound = sound))
    private fun extras(sound: RecipeSound) = sound.copy(speed = null, pitch = null, eq = null, reverb = null)

    @Test fun newEffectsRoundTripThroughSnapshotsProfilesAndHistory() {
        val snapshot = effects.toSnapshot(SoundSnapshot())
        assertEquals(effects, extras(snapshot.toRecipeSound(true)))
        val decoded = (RecipeCodec.decode(encoded(snapshot.toRecipeSound(true))) as RecipeResult.Ok).recipe
        assertEquals(snapshot, decoded.sound.toSnapshot(SoundSnapshot()))
        assertFalse(snapshot.isNeutral)
        assertTrue(snapshot.differsFrom(SoundSnapshot()))
        assertNotEquals("As mastered", snapshot.summary)
        assertNotNull(snapshot.ribbon)
    }

    @Test fun allLegacyControlsPreserveNewEffects() {
        prefs.edit().clear().commit()
        val sound = controller()
        sound.updateLiveSound { effects }
        val controls: List<() -> Unit> = listOf(
            { sound.setPlaybackSpeed(.9f) }, { sound.setPitchCorrectionMode(PitchCorrectionMode.INDEPENDENT_SEMITONES) },
            { sound.setIndependentSemitones(2f) }, { sound.setIndependentPitchRatio(.95f) },
            { sound.resetSpeedAndPitch() }, { sound.setReverbEnabled(true) },
            { sound.selectReverbPreset(ReverbPreset.AMBIENT) }, { sound.setReverbWetDryMix(.4f) },
            { sound.setReverbRoomSize(.4f) }, { sound.setReverbDecay(.4f) }, { sound.setReverbDamping(.4f) },
            { sound.resetReverbToDry() }, { sound.selectEqualizerPreset(EqualizerPreset.WARM_ANALOG) },
            { sound.updateCustomEqBand(0, 2f) }, { sound.updateBassDb(3f) }, { sound.updateTrebleDb(-2f) }
        )
        controls.forEachIndexed { index, change ->
            change()
            assertEquals("control $index", effects, extras(sound.liveSound.value))
            assertEquals("persisted control $index", effects, extras(controller().liveSound.value))
        }
    }

    @Test fun previewDoesNotPersistAndNeutralResetClearsEffects() {
        prefs.edit().clear().commit()
        val sound = controller()
        val neutral = sound.currentSnapshot()
        sound.previewBlend(effects.toSnapshot(neutral))
        assertEquals(effects, extras(sound.liveSound.value))
        assertTrue(controller().currentSnapshot().isNeutral)
        sound.applySnapshot(neutral)
        assertTrue(sound.currentSnapshot().isNeutral)
        assertEquals(RecipeSound(), extras(controller().liveSound.value))
    }

    @Test fun liveRecipeWinsThenDspRecipeThenLegacyAndMigrationWritesBothKeys() {
        prefs.edit().clear().putFloat("dsp_speed", .8f)
            .putString("dsp_recipe", encoded(effects.copy(speed = .9f)))
            .putString("sound_live", encoded(effects.copy(speed = 1.2f))).commit()
        assertEquals(1.2f, controller().liveSound.value.speed!!, 0f)
        prefs.edit().remove("sound_live").putString("dsp_recipe", encoded(effects.copy(speed = .9f))).commit()
        assertEquals(.9f, controller().liveSound.value.speed!!, 0f)
        assertNotNull(prefs.getString("sound_live", null))
        prefs.edit().putString("sound_live", "broken").putString("dsp_recipe", "broken").commit()
        assertEquals(.8f, controller().liveSound.value.speed!!, 0f)
        assertTrue(RecipeCodec.decode(prefs.getString("sound_live", "")!!) is RecipeResult.Ok)
        assertEquals(prefs.getString("sound_live", null), prefs.getString("dsp_recipe", null))
    }

    @Test fun invalidTransformsLeaveLivePersistedAndPendingSoundUntouched() {
        prefs.edit().clear().commit()
        val sound = controller()
        sound.onPlaybackStarted()
        var changesByHand = 0
        sound.onChangedByHand = { changesByHand++ }
        val before = sound.liveSound.value
        sound.updateLiveSound { it.copy(width = Float.NaN) }
        sound.updateLiveSound { it.copy(warmth = 2f) }
        assertEquals(before, sound.liveSound.value)
        assertNull(sound.pendingSave.value)
        assertEquals(0, changesByHand)
        sound.updateLiveSound { it.copy(warmth = .4f) }
        assertEquals(1, changesByHand)
        assertNotNull(sound.pendingSave.value)
        assertEquals(.4f, controller().liveSound.value.warmth!!, 0f)
    }

    @Test fun glideSwitchesSteppedAtMidpointAndInterpolatesContinuousParameters() {
        val target = effects.copy(filter = effects.filter!!.copy(mode = FilterMode.HIGH_PASS, cutoffHz = 7400f),
            lofi = LofiSettings(6, 8, .8f), echo = effects.echo!!.copy(pingPong = false, mix = .8f), warmth = .8f)
        assertEquals(effects, effects.blendTo(target, 0f))
        assertEquals(target, effects.blendTo(target, 1f))
        assertEquals(FilterMode.LOW_PASS, effects.blendTo(target, .49f).filter!!.mode)
        val midpoint = effects.blendTo(target, .5f)
        assertEquals(FilterMode.HIGH_PASS, midpoint.filter!!.mode)
        assertEquals(5400f, midpoint.filter!!.cutoffHz, .01f)
        assertEquals(6, midpoint.lofi!!.bits)
        assertEquals(8, midpoint.lofi!!.rateReduction)
        assertFalse(midpoint.echo!!.pingPong)
        assertEquals(.5f, midpoint.warmth!!, .001f)
        assertEquals(effects, extras(SoundSnapshot().blendTo(effects.toSnapshot(SoundSnapshot()), 1f).toRecipeSound(true)))
    }

    @Test fun omittedEqKeepsListenersCurveAndOmittedVinylReturnsToGlobalSetting() {
        val listener = effects.copy(eq = RecipeEq(List(5) { 2f }, 3f, -2f)).toSnapshot(SoundSnapshot())
        val resolved = RecipeSound(warmth = .5f).toSnapshot(listener).toRecipeSound(true)
        assertNull(resolved.vinyl)
        assertEquals(listener.eqBandsDb, resolved.eq!!.bandsDb)
        assertNull(resolved.echo)
    }

    @Test fun glideEnablesAndDisablesStagesAtMidpointAndKeepsOmittedListenerPreferences() {
        val listener = effects.copy(eq = RecipeEq(List(5) { 2f }))
        val target = RecipeSound()
        assertNotNull(listener.blendTo(target, .49f).filter)
        assertNull(listener.blendTo(target, .5f).filter)
        assertNull(target.blendTo(listener, .49f).filter)
        assertNotNull(target.blendTo(listener, .5f).filter)
        val midpoint = listener.blendTo(target, .5f)
        assertEquals(listener.eq, midpoint.eq)
        assertEquals(listener.vinyl, listener.blendTo(target, .49f).vinyl)
        assertNull(midpoint.vinyl)
        assertEquals(listener, listener.blendTo(target, -.2f))
        assertEquals(target, listener.blendTo(target, 1.2f))
    }

    @Test fun clearingVinylOverrideReturnsToInheritedGlobalAndSurvivesRestart() {
        prefs.edit().clear().commit()
        val previousGlobal = engine.vinylMode
        try {
            engine.vinylMode = VinylMode.LIGHT
            val sound = controller()
            sound.updateLiveSound { it.copy(vinyl = VinylMode.entries.last()) }
            assertEquals(VinylMode.entries.last(), sound.liveSound.value.vinyl)
            assertEquals(VinylMode.LIGHT, engine.vinylMode)
            sound.updateLiveSound { it.copy(vinyl = null) }
            assertNull(sound.liveSound.value.vinyl)
            assertNull(sound.currentSnapshot().effects.vinyl)
            assertNull(controller().liveSound.value.vinyl)
            assertEquals(VinylMode.LIGHT, engine.vinylMode)
            sound.updateLiveSound { it.copy(vinyl = VinylMode.entries.last()) }
            sound.applySnapshot(RecipeSound().toSnapshot(sound.currentSnapshot()))
            assertNull(sound.liveSound.value.vinyl)
            assertEquals(VinylMode.LIGHT, engine.vinylMode)
        } finally {
            engine.setRecipeSound(RecipeSound(), null)
            engine.vinylMode = previousGlobal
        }
    }
}
