package io.github.roggzuay.ondalune.ui.screens.sound

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import io.github.roggzuay.ondalune.data.recipe.*
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

internal val defaultFilter = FilterSettings(FilterMode.LOW_PASS, 1000f, .707f)
internal val defaultEcho = EchoSettings(250f, null, .3f, .25f, false, 12000f)
internal val defaultLofi = LofiSettings(12, 2, .3f)
internal const val defaultPunch = .25f

@Composable
fun FilterControls(
    sound: RecipeSound,
    onChange: ((RecipeSound) -> RecipeSound) -> Unit
) {
    val filter = sound.filter ?: defaultFilter
    EffectChoices("effect_filter_mode", FilterMode.entries, filter.mode, { mode ->
        onChange { it.copy(filter = if (mode == FilterMode.OFF) null else (it.filter ?: defaultFilter).copy(mode = mode)) }
    }) { when (it) { FilterMode.OFF -> "Off"; FilterMode.LOW_PASS -> "Low-pass"; FilterMode.HIGH_PASS -> "High-pass" } }
    EffectSlider("effect_filter_cutoff", "Cutoff", (ln(filter.cutoffHz / 20f) / ln(1000f)).coerceIn(0f, 1f),
        0f..1f, valueText = frequency(filter.cutoffHz)) { value ->
        onChange { it.copy(filter = (it.filter ?: defaultFilter).copy(cutoffHz = (20f * 1000f.pow(value)).coerceIn(20f, 20000f))) }
    }
    EffectSlider("effect_filter_resonance", "Resonance", filter.resonance, .5f..8f) { value ->
        onChange { it.copy(filter = (it.filter ?: defaultFilter).copy(resonance = value)) }
    }
}

@Composable
fun EchoControls(
    sound: RecipeSound,
    tempoBpm: Float?,
    onChange: ((RecipeSound) -> RecipeSound) -> Unit
) {
    val hasTempo = tempoBpm != null && tempoBpm.isFinite() && tempoBpm > 0f
    val echo = sound.echo ?: defaultEcho
    if (hasTempo) {
        Column(Modifier.testTag("effect_echo_divisions")) {
            Text("Timing", style = MaterialTheme.typography.labelLarge)
            EchoTimingChoices(echo, onChange)
        }
    }
    // A stored tempo echo can still be changed to manual time if analysis is unavailable.
    if (echo.division == null || !hasTempo) {
        EffectSlider("effect_echo_time", "Time", echo.timeMs ?: 250f, 20f..2000f,
            valueText = "${(echo.timeMs ?: 250f).roundToInt()} ms") { value ->
            onChange { it.copy(echo = (it.echo ?: defaultEcho).copy(timeMs = value, division = null)) }
        }
    }
    EffectSlider("effect_echo_feedback", "Feedback", echo.feedback, 0f..0.9f) { value ->
        onChange { it.copy(echo = (it.echo ?: defaultEcho).copy(feedback = value)) }
    }
    EffectSlider("effect_echo_mix", "Echo mix", echo.mix, 0f..1f) { value ->
        onChange { it.copy(echo = (it.echo ?: defaultEcho).copy(mix = value)) }
    }
    EffectSwitch("effect_echo_ping_pong", "Ping-pong", echo.pingPong) { value ->
        onChange { it.copy(echo = (it.echo ?: defaultEcho).copy(pingPong = value)) }
    }
    EffectSlider("effect_echo_tone", "Tone · high-cut", echo.toneHz, 1000f..20000f,
        valueText = frequency(echo.toneHz)) { value ->
        onChange { it.copy(echo = (it.echo ?: defaultEcho).copy(toneHz = value)) }
    }
}

@Composable
fun LofiControls(
    sound: RecipeSound,
    onChange: ((RecipeSound) -> RecipeSound) -> Unit
) {
    val lofi = sound.lofi ?: defaultLofi
    EffectSlider("effect_lofi_bits", "Bit depth", lofi.bits.toFloat(), 4f..16f, steps = 11,
        valueText = "${lofi.bits} bit") { value ->
        onChange { it.copy(lofi = (it.lofi ?: defaultLofi).copy(bits = value.roundToInt())) }
    }
    EffectSlider("effect_lofi_rate", "Rate reduction", lofi.rateReduction.toFloat(), 1f..16f, steps = 14,
        valueText = "${lofi.rateReduction}×") { value ->
        onChange { it.copy(lofi = (it.lofi ?: defaultLofi).copy(rateReduction = value.roundToInt())) }
    }
    EffectSlider("effect_lofi_mix", "Lo-fi mix", lofi.mix, 0f..1f) { value ->
        onChange { it.copy(lofi = (it.lofi ?: defaultLofi).copy(mix = value)) }
    }
}

@Composable
fun PunchControls(
    sound: RecipeSound,
    onChange: ((RecipeSound) -> RecipeSound) -> Unit
) {
    EffectSlider("effect_punch_amount", "Punch amount", sound.punch ?: defaultPunch, 0f..1f) { value ->
        onChange { it.copy(punch = value) }
    }
}

