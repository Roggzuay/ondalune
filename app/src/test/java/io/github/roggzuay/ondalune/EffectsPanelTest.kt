package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import io.github.roggzuay.ondalune.data.recipe.*
import io.github.roggzuay.ondalune.ui.screens.sound.EffectsPanel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EffectsPanelTest {
    @get:Rule val compose = createComposeRule()
    private val effects = listOf("filter", "echo", "movement", "pan8d", "width", "warmth", "lofi", "punch")

    private fun show(initial: RecipeSound = RecipeSound(), bpm: Float? = null, fontScale: Float = 1f): () -> RecipeSound {
        var sound by mutableStateOf(initial)
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Column(Modifier.width(280.dp).verticalScroll(rememberScrollState())) {
                        EffectsPanel(sound, bpm, { change -> sound = change(sound) })
                    }
                }
            }
        }
        return { sound }
    }

    private fun click(tag: String) = compose.onNodeWithTag(tag).performScrollTo().performClick()
    private fun open(effect: String) = click("effect_${effect}_expand")
    private fun set(tag: String, value: Float) {
        compose.onNodeWithTag(tag).performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(value) }
    }
    private fun range(tag: String, expected: ClosedFloatingPointRange<Float>, steps: Int = 0) {
        val info = compose.onNodeWithTag(tag).fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(expected, info.range)
        assertEquals(steps, info.steps)
        assertTrue(compose.onNodeWithTag(tag).fetchSemanticsNode().config.contains(SemanticsProperties.ContentDescription))
    }

    @Test fun everyEffectCardIsShown() {
        show()
        effects.forEach { compose.onNodeWithTag("effect_${it}_card").assertExists() }
    }

    @Test fun controlsRemainReachableAtLargeFontOnNarrowScreen() {
        val sound = show(fontScale = 2f)
        open("lofi")
        click("effect_lofi_enable")
        compose.onNodeWithTag("effect_lofi_bits").performScrollTo().assertIsDisplayed()
        set("effect_lofi_bits", 6f)
        assertEquals(6, sound().lofi!!.bits)
        click("effect_lofi_reset")
        assertNull(sound().lofi)
    }

    @Test fun movingFilterCutoffUpdatesSoundLogarithmically() {
        val sound = show(RecipeSound(speed = .8f))
        open("filter")
        click("effect_filter_enable")
        set("effect_filter_cutoff", .5f)
        assertEquals(632.4555f, sound().filter!!.cutoffHz, .01f)
        assertEquals(.8f, sound().speed)
        set("effect_filter_cutoff", 0f)
        assertEquals(20f, sound().filter!!.cutoffHz, .001f)
        set("effect_filter_cutoff", 1f)
        assertEquals(20000f, sound().filter!!.cutoffHz, .01f)
    }

    @Test fun resetReturnsEffectToNullAndPreservesOtherEffects() {
        val initial = RecipeSound(filter = FilterSettings(FilterMode.HIGH_PASS, 900f, 1.2f), punch = .4f, warmth = .3f)
        val sound = show(initial)
        open("filter")
        click("effect_filter_reset")
        assertEquals(initial.copy(filter = null), sound())
    }

    @Test fun echoDivisionHiddenWithoutTempo() {
        show()
        open("echo")
        click("effect_echo_enable")
        compose.onNodeWithTag("effect_echo_divisions").assertDoesNotExist()
        compose.onNodeWithTag("effect_echo_time").assertExists()
    }

    @Test fun validTempoAllowsDivisionAndManualTimeSelection() {
        val sound = show(bpm = 120f)
        open("echo")
        click("effect_echo_enable")
        click("effect_echo_division_QUARTER")
        assertEquals(EchoDivision.QUARTER, sound().echo!!.division)
        assertNull(sound().echo!!.timeMs)
        click("effect_echo_manual")
        set("effect_echo_time", 400f)
        assertNull(sound().echo!!.division)
        assertEquals(400f, sound().echo!!.timeMs)
    }

    @Test fun invalidTempoNeverOffersDivisions() {
        var bpm by mutableStateOf(Float.NaN)
        var sound by mutableStateOf(RecipeSound(echo = EchoSettings(200f, null, .3f, .3f, false, 10000f)))
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    EffectsPanel(sound, bpm, { sound = it(sound) })
                }
            }
        }
        open("echo")
        listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, 0f, -120f).forEach {
            compose.runOnIdle { bpm = it }
            compose.onNodeWithTag("effect_echo_divisions").assertDoesNotExist()
        }
    }

    @Test fun offTogglesReturnEveryEffectToNull() {
        val sound = show()
        effects.forEach { effect ->
            open(effect)
            click("effect_${effect}_enable")
            assertFalse(sound().isEmpty)
            click("effect_${effect}_enable")
            assertTrue(sound().isEmpty)
            open(effect)
        }
    }

    @Test fun everyResetPreservesUnrelatedSound() {
        val initial = RecipeSound(speed = .9f, punch = .7f)
        val sound = show(initial)
        effects.filter { it != "punch" }.forEach { effect ->
            open(effect)
            click("effect_${effect}_enable")
            click("effect_${effect}_reset")
            assertEquals(initial, sound())
            open(effect)
        }
    }

    @Test fun filterModesAndResonanceUseApprovedRange() {
        val sound = show()
        open("filter")
        click("effect_filter_enable")
        range("effect_filter_cutoff", 0f..1f)
        range("effect_filter_resonance", .5f..8f)
        click("effect_filter_mode_HIGH_PASS")
        set("effect_filter_resonance", 8f)
        assertEquals(FilterMode.HIGH_PASS, sound().filter!!.mode)
        assertEquals(8f, sound().filter!!.resonance)
        click("effect_filter_mode_OFF")
        assertNull(sound().filter)
    }

    @Test fun echoParametersUseApprovedRanges() {
        val sound = show()
        open("echo")
        click("effect_echo_enable")
        range("effect_echo_time", 20f..2000f)
        range("effect_echo_feedback", 0f..0.9f)
        range("effect_echo_mix", 0f..1f)
        range("effect_echo_tone", 1000f..20000f)
        set("effect_echo_feedback", .9f)
        click("effect_echo_ping_pong")
        assertEquals(.9f, sound().echo!!.feedback)
        assertTrue(sound().echo!!.pingPong)
    }

    @Test fun movementFeedbackIsAvailableForFlanger() {
        val sound = show()
        open("movement")
        click("effect_movement_enable")
        range("effect_movement_rate", .05f..8f)
        range("effect_movement_depth", 0f..1f)
        range("effect_movement_mix", 0f..1f)
        compose.onNodeWithTag("effect_movement_feedback").assertDoesNotExist()
        click("effect_movement_kind_FLANGER")
        range("effect_movement_feedback", 0f..0.9f)
        set("effect_movement_feedback", .8f)
        assertEquals(MovementKind.FLANGER, sound().movement!!.kind)
        assertEquals(.8f, sound().movement!!.feedback)
        click("effect_movement_kind_OFF")
        assertNull(sound().movement)
    }

    @Test fun panWidthWarmthAndPunchRanges() {
        show()
        listOf("pan8d", "width", "warmth", "punch").forEach { effect ->
            open(effect)
            click("effect_${effect}_enable")
            when (effect) {
                "pan8d" -> { range("effect_pan8d_period", 2f..30f); range("effect_pan8d_depth", 0f..1f) }
                "width" -> range("effect_width_amount", 0f..2f)
                else -> range("effect_${effect}_amount", 0f..1f)
            }
            open(effect)
        }
    }

    @Test fun lofiSlidersHaveIntegerStepsAndUpdateIntegers() {
        val sound = show()
        open("lofi")
        click("effect_lofi_enable")
        range("effect_lofi_bits", 4f..16f, 11)
        range("effect_lofi_rate", 1f..16f, 14)
        range("effect_lofi_mix", 0f..1f)
        set("effect_lofi_bits", 7f)
        set("effect_lofi_rate", 4f)
        assertEquals(7, sound().lofi!!.bits)
        assertEquals(4, sound().lofi!!.rateReduction)
    }
}
