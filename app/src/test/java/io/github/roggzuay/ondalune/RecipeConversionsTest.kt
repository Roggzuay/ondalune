package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.data.recipe.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RecipeConversionsTest {
    @Test fun flatStoredEqBecomesAbsent() {
        val recipe = StoredSound().toRecipe("legacy")
        assertEquals("legacy", recipe.id)
        assertNull(recipe.sound.eq)
        assertNull(recipe.sound.reverb)
        assertTrue(recipe.moments.isEmpty())
    }

    @Test fun customStoredSoundSurvivesTheCodec() {
        val stored = StoredSound(speed = .85f, eqBandsDb = "3,0,-2,0,1", reverbEnabled = true,
            reverbPreset = "CUSTOM", wetDryMix = .4f)
        val recipe = stored.toRecipe("legacy")
        val decoded = (RecipeCodec.decode(RecipeCodec.encode(recipe)) as RecipeResult.Ok).recipe
        assertEquals(stored.snapshot(), decoded.sound.toSnapshot(SoundSnapshot()))
    }

    @Test fun absentEqKeepsListenersEqAndShelves() {
        val listener = SoundSnapshot(eqPreset = EqualizerPreset.DEEP_SUB,
            eqBandsDb = listOf(3f, 0f, 0f, 0f, -2f), bassDb = 2f, trebleDb = -3f)
        val result = RecipeSound(speed = .9f).toSnapshot(listener)
        assertEquals(listener.eqBandsDb, result.eqBandsDb)
        assertEquals(listener.eqPreset, result.eqPreset)
        assertEquals(2f, result.bassDb)
        assertEquals(-3f, result.trebleDb)
        assertEquals(.9f, result.speedPitch.speed)
        assertFalse(result.reverb.isActivelyProcessing)
    }

    @Test fun aCurveMatchingNoPresetKeepsTheListenersLabel() {
        val listener = SoundSnapshot(eqPreset = EqualizerPreset.WARM_ANALOG)
        val tweaked = RecipeSound(eq = RecipeEq(listOf(3.5f, 4.2f, 1.0f, -1.2f, 1f)))
        assertEquals(EqualizerPreset.WARM_ANALOG, tweaked.toSnapshot(listener).eqPreset)
        // A curve that is a preset is still called by that preset's name.
        val vocal = RecipeSound(eq = RecipeEq(EqualizerPreset.VOCAL_PRISM.bandsDb))
        assertEquals(EqualizerPreset.VOCAL_PRISM, vocal.toSnapshot(listener).eqPreset)
    }

    @Test fun nonFiniteLegacyValuesFallBackInsteadOfReachingTheEncoder() {
        val stored = StoredSound(speed = Float.NaN, independentPitchRatio = Float.NaN, eqBandsDb = "NaN,0,0,0,0")
        val snapshot = stored.snapshot()
        assertEquals(1f, snapshot.speedPitch.speed)
        assertEquals(1f, snapshot.speedPitch.independentPitchRatio)
        assertTrue(snapshot.eqBandsDb.all { it.isFinite() })
        assertTrue(RecipeCodec.decode(RecipeCodec.encode(stored.toRecipe("legacy"))) is RecipeResult.Ok)
    }

    @Test fun includeEqIsExplicitAndShelvesRoundTrip() {
        val snapshot = SoundSnapshot(bassDb = 6f, trebleDb = -4f)
        assertNull(snapshot.toRecipeSound(includeEq = false).eq)
        val recipe = snapshot.toRecipeSound(includeEq = true)
        assertEquals(6f, recipe.eq!!.bassDb)
        assertEquals(snapshot, recipe.toSnapshot(SoundSnapshot()))
        assertFalse(snapshot.isNeutral)
        assertTrue(snapshot.differsFrom(SoundSnapshot()))
        assertEquals(snapshot, SoundSnapshot().blendTo(snapshot, 1f))
        assertEquals(3f, SoundSnapshot().blendTo(snapshot, .5f).bassDb)
    }

    @Test fun oldInvalidEnumsAndRangesAreSanitizedBeforeConversion() {
        val recipe = StoredSound(speed = 50f, pitchMode = "unknown", eqBandsDb = "50,0,0,0,0")
            .toRecipe("legacy")
        assertTrue(RecipeCodec.decode(RecipeCodec.encode(recipe)) is RecipeResult.Ok)
        assertEquals(2f, recipe.sound.speed!!)
        assertEquals(12f, recipe.sound.eq!!.bandsDb[0])
    }
}
