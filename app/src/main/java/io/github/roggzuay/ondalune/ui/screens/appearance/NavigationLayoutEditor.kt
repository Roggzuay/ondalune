package io.github.roggzuay.ondalune.ui.screens.appearance

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.ui.components.LocalHapticFeedbackManager
import io.github.roggzuay.ondalune.ui.components.NavigationEntries
import io.github.roggzuay.ondalune.ui.components.rememberHapticFeedbackManager
import kotlin.math.roundToInt

/**
 * The navigation bar as it will be, to rearrange by dragging an icon sideways: the others step
 * aside as it passes over them. The buttons under it do the same one step at a time, and take an
 * icon off the bar or put another on.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NavigationLayoutEditor(layout: NavigationLayout, onChange: (NavigationLayout) -> Unit) {
    val haptics = LocalHapticFeedbackManager.current ?: rememberHapticFeedbackManager()
    val scheme = MaterialTheme.colorScheme
    var draft by remember(layout) { mutableStateOf(layout.sanitized()) }
    var selected by rememberSaveable { mutableStateOf("home") }
    if (selected !in draft.ids) selected = draft.ids.first()
    var dragging by remember { mutableStateOf<String?>(null) }
    var dragLeft by remember { mutableFloatStateOf(0f) }
    val currentLayout by rememberUpdatedState(layout.sanitized())
    val save by rememberUpdatedState(onChange)
    fun commit(next: NavigationLayout) {
        if (next == draft) return
        haptics.performSubtleTick()
        draft = next
        save(next)
    }

    Text("Icon order", style = MaterialTheme.typography.titleSmall)
    Text("Drag an icon to its place. They share the bar evenly.",
        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).height(72.dp)
            .background(scheme.surfaceContainerHighest, RoundedCornerShape(24.dp))
            .testTag("nav_layout_preview")
            // A saved change brings a new draft, which the gesture has to pick up.
            .pointerInput(layout) {
                var grab = 0f
                detectDragGestures(
                    orientationLock = Orientation.Horizontal,
                    onDragStart = { down, _, _ ->
                        val slots = draft.slots(size.width.toFloat())
                        val slot = slots[NavigationLayout.indexAt(down.position.x, size.width.toFloat(), slots.size)]
                        grab = down.position.x - slot.left
                        dragLeft = slot.left
                        selected = slot.id
                        dragging = slot.id
                        haptics.performGluePressStart()
                    },
                    onDrag = { change, _ ->
                        val id = dragging ?: return@detectDragGestures
                        change.consume()
                        val width = size.width.toFloat()
                        val cell = width / draft.ids.size
                        dragLeft = (change.position.x - grab).coerceIn(0f, width - cell)
                        val index = NavigationLayout.indexAt(dragLeft + cell / 2f, width, draft.ids.size)
                        if (draft.ids.indexOf(id) != index) {
                            draft = draft.moved(id, index)
                            haptics.performSubtleTick()
                        }
                    },
                    onDragEnd = { dragging = null; if (draft != currentLayout) save(draft) },
                    onDragCancel = { dragging = null; draft = currentLayout }
                )
            }
    ) {
        val width = constraints.maxWidth.toFloat()
        val slots = draft.slots(width)
        val cellDp = with(LocalDensity.current) { (width / slots.size).toDp() }
        slots.forEachIndexed { index, slot ->
            key(slot.id) {
                val entry = NavigationEntries.getValue(slot.id)
                val held = dragging == slot.id
                val left = remember { Animatable(slot.left) }
                LaunchedEffect(slot.left, held) {
                    if (held) return@LaunchedEffect
                    left.animateTo(slot.left, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium))
                }
                LaunchedEffect(held) { if (held) snapshotFlow { dragLeft }.collect { left.snapTo(it) } }
                val lift by animateFloatAsState(if (held) 1.16f else 1f, spring(dampingRatio = 0.55f), label = "navLift")
                val isSelected = selected == slot.id
                val ground by animateColorAsState(if (isSelected) scheme.secondaryContainer else scheme.secondaryContainer.copy(alpha = 0f), label = "navGround")
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .align(AbsoluteAlignment.TopLeft)
                        .zIndex(if (held) 1f else 0f)
                        .absoluteOffset { IntOffset((if (held) dragLeft else left.value).roundToInt(), 0) }
                        .width(cellDp)
                        .fillMaxHeight()
                        .graphicsLayer { scaleX = lift; scaleY = lift }
                        .clip(RoundedCornerShape(18.dp))
                        .selectable(isSelected, role = Role.RadioButton) { selected = slot.id }
                        .semantics {
                            contentDescription = entry.label
                            stateDescription = "Place ${index + 1} of ${slots.size}"
                            customActions = buildList {
                                if (index > 0) add(CustomAccessibilityAction("Move left") { commit(draft.moved(slot.id, index - 1)); true })
                                if (index < slots.lastIndex) add(CustomAccessibilityAction("Move right") { commit(draft.moved(slot.id, index + 1)); true })
                                if (draft.canRemove(slot.id)) add(CustomAccessibilityAction("Take off the bar") { commit(draft.without(slot.id)); true })
                            }
                        }
                        .testTag("nav_position_${slot.id}")
                ) {
                    val ink = if (isSelected) scheme.onSecondaryContainer else scheme.onSurfaceVariant
                    Box(
                        Modifier.size(width = 44.dp, height = 32.dp).background(ground, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) { Icon(if (isSelected) entry.selectedIcon else entry.unselectedIcon, contentDescription = null, tint = ink) }
                    Text(entry.label, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    // Left and right are the bar's own, so these don't swap over in right-to-left languages.
    val label = NavigationEntries.getValue(selected).label
    val place = draft.ids.indexOf(selected)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onClick = { commit(draft.moved(selected, place - 1)) }, enabled = place > 0,
                modifier = Modifier.testTag("nav_move_left")) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "Move $label left")
            }
            FilledTonalIconButton(onClick = { commit(draft.moved(selected, place + 1)) }, enabled = place < draft.ids.lastIndex,
                modifier = Modifier.testTag("nav_move_right")) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "Move $label right")
            }
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
            if (selected !in NavigationLayout.Required) {
                TextButton(onClick = { commit(draft.without(selected)) }, enabled = draft.canRemove(selected),
                    modifier = Modifier.testTag("nav_remove")) { Text("Take off") }
            }
        }
    }

    val offBar = NavigationLayout.Known - draft.ids.toSet()
    if (offBar.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            offBar.forEach { id ->
                val entry = NavigationEntries.getValue(id)
                AssistChip(
                    onClick = { commit(draft.with(id)); selected = id },
                    enabled = draft.canAdd(id),
                    label = { Text(entry.label) },
                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = "Add", modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("nav_add_$id")
                )
            }
        }
    }
    Text(
        when {
            draft.ids.size == NavigationLayout.MaxShown -> "The bar is full. Take one off to add another."
            offBar.any { it != NavigationLayout.Search && it != NavigationLayout.Settings } -> "Pages left off the bar are in Library."
            else -> "Home and Library always stay on the bar."
        },
        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant
    )
    TextButton(onClick = { commit(NavigationLayout.Default) }, enabled = draft != NavigationLayout.Default,
        modifier = Modifier.testTag("nav_positions_reset")) { Text("Reset order") }
}
