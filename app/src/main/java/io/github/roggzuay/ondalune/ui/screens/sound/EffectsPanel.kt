package io.github.roggzuay.ondalune.ui.screens.sound

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.recipe.AutoPanSettings
import io.github.roggzuay.ondalune.data.recipe.EchoDivision
import io.github.roggzuay.ondalune.data.recipe.EchoSettings
import io.github.roggzuay.ondalune.data.recipe.FilterMode
import io.github.roggzuay.ondalune.data.recipe.MovementKind
import io.github.roggzuay.ondalune.data.recipe.MovementSettings
import io.github.roggzuay.ondalune.data.recipe.RecipeSound
import java.util.Locale
import kotlin.math.roundToInt

/** The hosting sound-lab sheet owns scrolling. Every edit transforms the latest sound. */
@Composable
fun EffectsPanel(
    sound: RecipeSound,
    tempoBpm: Float?,
    onChange: ((RecipeSound) -> RecipeSound) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EffectCard("filter", "Filter", sound.filter?.mode?.let { it != FilterMode.OFF } == true,
            { enabled -> onChange { it.copy(filter = if (enabled) defaultFilter else null) } },
            { onChange { it.copy(filter = null) } }) {
            FilterControls(sound, onChange)
        }
        EffectCard("echo", "Echo", sound.echo != null,
            { enabled -> onChange { it.copy(echo = if (enabled) defaultEcho else null) } },
            { onChange { it.copy(echo = null) } }) {
            EchoControls(sound, tempoBpm, onChange)
        }
        EffectCard("movement", "Movement", sound.movement?.kind?.let { it != MovementKind.OFF } == true,
            { enabled -> onChange { it.copy(movement = if (enabled) defaultMovement else null) } },
            { onChange { it.copy(movement = null) } }) {
            val movement = sound.movement ?: defaultMovement
            EffectChoices("effect_movement_kind", MovementKind.entries, movement.kind, { kind ->
                onChange { it.copy(movement = if (kind == MovementKind.OFF) null else (it.movement ?: defaultMovement).copy(kind = kind)) }
            }) { when (it) { MovementKind.OFF -> "Off"; MovementKind.CHORUS -> "Chorus"; MovementKind.FLANGER -> "Flanger" } }
            EffectSlider("effect_movement_rate", "Rate", movement.rateHz, .05f..8f,
                valueText = "${decimal(movement.rateHz)} Hz") { value ->
                onChange { it.copy(movement = (it.movement ?: defaultMovement).copy(rateHz = value)) }
            }
            EffectSlider("effect_movement_depth", "Movement depth", movement.depth, 0f..1f) { value ->
                onChange { it.copy(movement = (it.movement ?: defaultMovement).copy(depth = value)) }
            }
            EffectSlider("effect_movement_mix", "Movement mix", movement.mix, 0f..1f) { value ->
                onChange { it.copy(movement = (it.movement ?: defaultMovement).copy(mix = value)) }
            }
            if (movement.kind == MovementKind.FLANGER) {
                EffectSlider("effect_movement_feedback", "Flanger feedback", movement.feedback, 0f..0.9f) { value ->
                    onChange { it.copy(movement = (it.movement ?: defaultMovement).copy(feedback = value)) }
                }
            }
        }
        EffectCard("pan8d", "8D pan", sound.pan8d != null,
            { enabled -> onChange { it.copy(pan8d = if (enabled) defaultPan else null) } },
            { onChange { it.copy(pan8d = null) } }) {
            val pan = sound.pan8d ?: defaultPan
            EffectSlider("effect_pan8d_period", "Rotation period", pan.periodSec, 2f..30f,
                valueText = "${decimal(pan.periodSec)} s") { value ->
                onChange { it.copy(pan8d = (it.pan8d ?: defaultPan).copy(periodSec = value)) }
            }
            EffectSlider("effect_pan8d_depth", "Pan depth", pan.depth, 0f..1f) { value ->
                onChange { it.copy(pan8d = (it.pan8d ?: defaultPan).copy(depth = value)) }
            }
        }
        EffectCard("width", "Width", sound.width != null,
            { enabled -> onChange { it.copy(width = if (enabled) 1f else null) } },
            { onChange { it.copy(width = null) } }) {
            Text("0 · mono    1 · as recorded    2 · wide", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            EffectSlider("effect_width_amount", "Stereo width", sound.width ?: 1f, 0f..2f) { value ->
                onChange { it.copy(width = value) }
            }
        }
        EffectCard("warmth", "Tape warmth", sound.warmth != null,
            { enabled -> onChange { it.copy(warmth = if (enabled) .25f else null) } },
            { onChange { it.copy(warmth = null) } }) {
            EffectSlider("effect_warmth_amount", "Warmth drive", sound.warmth ?: .25f, 0f..1f) { value ->
                onChange { it.copy(warmth = value) }
            }
        }
        EffectCard("lofi", "Lo-fi", sound.lofi != null,
            { enabled -> onChange { it.copy(lofi = if (enabled) defaultLofi else null) } },
            { onChange { it.copy(lofi = null) } }) {
            LofiControls(sound, onChange)
        }
        EffectCard("punch", "Punch", sound.punch != null,
            { enabled -> onChange { it.copy(punch = if (enabled) defaultPunch else null) } },
            { onChange { it.copy(punch = null) } }) {
            PunchControls(sound, onChange)
        }
    }
}

private val defaultMovement = MovementSettings(MovementKind.CHORUS, .8f, .4f, .3f, 0f)
private val defaultPan = AutoPanSettings(8f, .5f)

@Composable
private fun EffectCard(
    id: String,
    title: String,
    enabled: Boolean,
    onEnable: (Boolean) -> Unit,
    onReset: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Surface(Modifier.fillMaxWidth().testTag("effect_${id}_card"),
        shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()
                .testTag("effect_${id}_expand").semantics {
                    contentDescription = "$title controls"
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                }) {
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(if (enabled) "On" else "Off", style = MaterialTheme.typography.labelMedium)
                }
                Text(if (expanded) "−" else "+", style = MaterialTheme.typography.titleLarge)
            }
            if (expanded) {
                EffectSwitch("effect_${id}_enable", "$title enabled", enabled, onEnable)
                TextButton(onClick = onReset, modifier = Modifier.testTag("effect_${id}_reset")
                    .semantics { contentDescription = "Reset $title" }) { Text("Reset") }
                if (enabled) content()
            }
        }
    }
}

@Composable
internal fun EffectSwitch(tag: String, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Switch(checked, onChange, Modifier.testTag(tag).semantics { contentDescription = label })
    }
}

@Composable
internal fun EffectSlider(
    tag: String,
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    valueText: String = decimal(value),
    onChange: (Float) -> Unit
) {
    Column {
        Text("$label · $valueText", style = MaterialTheme.typography.labelLarge)
        Slider(value.coerceIn(range.start, range.endInclusive), onChange, valueRange = range, steps = steps,
            modifier = Modifier.fillMaxWidth().testTag(tag).semantics {
                contentDescription = label
                stateDescription = valueText
            })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> EffectChoices(
    tag: String,
    choices: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    enabled: (T) -> Boolean = { true },
    label: (T) -> String
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { choice ->
            FilterChip(selected == choice, { onSelect(choice) }, label = { Text(label(choice)) },
                enabled = enabled(choice),
                modifier = Modifier.testTag("${tag}_$choice"))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EchoTimingChoices(echo: EchoSettings, onChange: ((RecipeSound) -> RecipeSound) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(echo.division == null, { onChange {
            it.copy(echo = (it.echo ?: defaultEcho).copy(timeMs = it.echo?.timeMs ?: 250f, division = null))
        } }, label = { Text("Milliseconds") }, modifier = Modifier.testTag("effect_echo_manual"))
        EchoDivision.entries.forEach { division ->
            val label = when (division) {
                EchoDivision.SIXTEENTH -> "1/16"
                EchoDivision.EIGHTH -> "1/8"
                EchoDivision.QUARTER -> "1/4"
                EchoDivision.HALF -> "1/2"
                EchoDivision.BAR -> "1 bar"
            }
            FilterChip(echo.division == division, { onChange {
                it.copy(echo = (it.echo ?: defaultEcho).copy(timeMs = null, division = division))
            } }, label = { Text(label) }, modifier = Modifier.testTag("effect_echo_division_$division"))
        }
    }
}

internal fun decimal(value: Float): String = String.format(Locale.getDefault(), "%.2f", value)
internal fun frequency(hz: Float): String = if (hz >= 1000f) "${decimal(hz / 1000f)} kHz" else "${hz.roundToInt()} Hz"
