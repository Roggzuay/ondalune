package io.github.roggzuay.ondalune

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performClick
import io.github.roggzuay.ondalune.data.recipe.RecipeSound
import io.github.roggzuay.ondalune.data.recipe.FilterMode
import io.github.roggzuay.ondalune.ui.screens.sound.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EffectControlsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun echoControlsAloneChangeMix() {
        var sound = RecipeSound(speed = .8f)
        compose.setContent { MaterialTheme { EchoControls(sound, null) { sound = it(sound) } } }
        compose.onNodeWithTag("effect_echo_mix").performSemanticsAction(SemanticsActions.SetProgress) { it(.65f) }
        assertEquals(.65f, sound.echo!!.mix, .001f)
        assertEquals(.8f, sound.speed!!, .001f)
    }

    @Test fun echoUpdatesLatestSoundInsteadOfCapturedSnapshot() {
        var sound = RecipeSound()
        compose.setContent { MaterialTheme { EchoControls(RecipeSound(), null) { sound = it(sound) } } }
        sound = sound.copy(punch = .7f)
        compose.onNodeWithTag("effect_echo_feedback").performSemanticsAction(SemanticsActions.SetProgress) { it(.5f) }
        compose.onNodeWithTag("effect_echo_mix").performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        assertEquals(.5f, sound.echo!!.feedback, .001f)
        assertEquals(0f, sound.echo!!.mix, .001f)
        assertEquals(.7f, sound.punch!!, .001f)
    }

    @Test fun filterControlsKeepModeAndLogarithmicCutoff() {
        var sound = RecipeSound()
        compose.setContent { MaterialTheme { FilterControls(sound) { sound = it(sound) } } }
        compose.onNodeWithTag("effect_filter_mode_HIGH_PASS").performClick()
        compose.onNodeWithTag("effect_filter_cutoff").performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }
        assertEquals(FilterMode.HIGH_PASS, sound.filter!!.mode)
        assertEquals(20000f, sound.filter!!.cutoffHz, .1f)
    }

    @Test fun filterOffRetainsOtherEffects() {
        var sound = RecipeSound(punch = .4f)
        compose.setContent { MaterialTheme { FilterControls(sound) { sound = it(sound) } } }
        compose.onNodeWithTag("effect_filter_mode_OFF").performClick()
        assertNull(sound.filter)
        assertEquals(.4f, sound.punch!!, .001f)
    }

    @Test fun lofiControlsChangeBitsAndRateIndependently() {
        var sound = RecipeSound()
        compose.setContent { MaterialTheme { LofiControls(sound) { sound = it(sound) } } }
        compose.onNodeWithTag("effect_lofi_bits").performSemanticsAction(SemanticsActions.SetProgress) { it(4f) }
        compose.onNodeWithTag("effect_lofi_rate").performSemanticsAction(SemanticsActions.SetProgress) { it(16f) }
        assertEquals(4, sound.lofi!!.bits)
        assertEquals(16, sound.lofi!!.rateReduction)
    }

    @Test fun lofiMixCanReachNeutral() {
        var sound = RecipeSound()
        compose.setContent { MaterialTheme { LofiControls(sound) { sound = it(sound) } } }
        compose.onNodeWithTag("effect_lofi_mix").performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        assertEquals(0f, sound.lofi!!.mix, .001f)
    }

    @Test fun punchCanReachBothEndpoints() {
        var sound = RecipeSound(speed = 1.2f)
        compose.setContent { MaterialTheme { PunchControls(sound) { sound = it(sound) } } }
        compose.onNodeWithTag("effect_punch_amount").performSemanticsAction(SemanticsActions.SetProgress) { it(1f) }
        assertEquals(1f, sound.punch!!, .001f)
        compose.onNodeWithTag("effect_punch_amount").performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        assertEquals(0f, sound.punch!!, .001f)
        assertEquals(1.2f, sound.speed!!, .001f)
    }
}
