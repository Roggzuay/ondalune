package io.github.roggzuay.ondalune.ui.screens.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.Choice
import kotlin.math.roundToInt

/** One of a few named choices, all in sight. Each chip is tagged `<tag>_<key>`. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T : Choice> ChoiceChips(title: String, choices: List<T>, selected: T, tag: String, onPick: (T) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().selectableGroup().testTag(tag)
        ) {
            choices.forEach { choice ->
                FilterChip(
                    selected = choice == selected,
                    onClick = { if (choice != selected) onPick(choice) },
                    label = { Text(choice.label) },
                    modifier = Modifier.semantics { role = Role.RadioButton }.testTag("${tag}_${choice.key}")
                )
            }
        }
    }
}

/** A whole number on a line. It follows the finger and is saved once, on letting go. */
@Composable
internal fun NumberSlider(title: String, value: Int, range: IntRange, tag: String, label: (Int) -> String, onSet: (Int) -> Unit) {
    var draft by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val shown = draft.roundToInt()
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(label(shown), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = draft,
            onValueChange = { draft = it },
            onValueChangeFinished = { if (draft.roundToInt() != value) onSet(draft.roundToInt()) else draft = value.toFloat() },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            // A dot for every stop only while they can be told apart.
            steps = (range.last - range.first - 1).takeIf { it <= 12 } ?: 0,
            modifier = Modifier.fillMaxWidth().testTag(tag).semantics {
                contentDescription = title
                stateDescription = label(shown)
            }
        )
    }
}

/**
 * Things switched on and put in order: the chosen ones first, each with its arrows, then the rest.
 * At least one stays on (one of [needs], when given), and no more than [most] can be.
 */
@Composable
internal fun <T : Choice> OrderedSwitches(title: String, all: List<T>, chosen: List<T>, tag: String, most: Int = all.size, needs: List<T> = all, onChange: (List<T>) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.testTag(tag)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        (chosen + (all - chosen.toSet())).forEach { item ->
            key(item) {
                val at = chosen.indexOf(item)
                val on = at >= 0
                fun move(to: Int) = onChange(chosen.toMutableList().apply { add(to, removeAt(at)) })
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .background(if (on) MaterialTheme.colorScheme.surfaceContainerHighest else Color.Transparent, RoundedCornerShape(16.dp))
                        .padding(start = 14.dp, end = 10.dp)
                        .testTag("${tag}_${item.key}")
                ) {
                    Text(
                        item.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (on && chosen.size > 1) {
                        IconButton(onClick = { move(at - 1) }, enabled = at > 0, modifier = Modifier.testTag("${tag}_${item.key}_up")) {
                            Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Move ${item.label} up")
                        }
                        IconButton(onClick = { move(at + 1) }, enabled = at < chosen.lastIndex, modifier = Modifier.testTag("${tag}_${item.key}_down")) {
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Move ${item.label} down")
                        }
                    }
                    Switch(
                        checked = on,
                        enabled = if (on) (chosen - item).any { it in needs } else chosen.size < most,
                        onCheckedChange = { onChange(if (on) chosen - item else chosen + item) },
                        modifier = Modifier.testTag("${tag}_${item.key}_switch").semantics { contentDescription = item.label }
                    )
                }
            }
        }
    }
}
