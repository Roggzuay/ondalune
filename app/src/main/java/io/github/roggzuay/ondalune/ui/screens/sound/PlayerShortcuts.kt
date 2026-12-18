package io.github.roggzuay.ondalune.ui.screens.sound

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import io.github.roggzuay.ondalune.data.recipe.RecipeSound
import io.github.roggzuay.ondalune.audio.MomentPlayer
import io.github.roggzuay.ondalune.ui.viewmodel.LoopUi
import io.github.roggzuay.ondalune.ui.viewmodel.SoundShortcut
import io.github.roggzuay.ondalune.ui.viewmodel.isOn
import io.github.roggzuay.ondalune.ui.viewmodel.withShortcutDefault
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.roundToInt

/** Transient player UI only; sound and loop state remain owned by their controllers. */
@Stable
internal class PlayerShortcutState {
    var ringOpen by mutableStateOf(false)
    var openShortcut by mutableStateOf<SoundShortcut?>(null)
    fun dismissRing() { ringOpen = false }
    fun closeMenu() { openShortcut = null }
    fun close() { dismissRing(); closeMenu() }

    fun choose(
        shortcut: SoundShortcut,
        sound: RecipeSound,
        loop: LoopUi,
        onChange: ((RecipeSound) -> RecipeSound) -> Unit,
        onReset: (SoundShortcut) -> Unit,
        onLoopFire: () -> Boolean,
        onLoopStop: () -> Unit
    ) {
        if (shortcut == SoundShortcut.LOOP && !loop.available) return
        close()
        if (shortcut == SoundShortcut.LOOP) {
            if (loop.running != null) onLoopStop()
            else if (onLoopFire()) openShortcut = shortcut
        } else if (sound.isOn(shortcut)) onReset(shortcut)
        else {
            onChange { it.withShortcutDefault(shortcut) }
            openShortcut = shortcut
        }
    }
}

@Composable
fun ShortcutRing(
    visible: Boolean,
    sound: RecipeSound,
    loop: LoopUi,
    onChoose: (SoundShortcut) -> Unit,
    onAllSounds: () -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = visible
    if (!visibility.currentState && !visibility.targetState) return
    val lift = with(LocalDensity.current) { 104.dp.roundToPx() }
    Popup(Alignment.BottomCenter, IntOffset(0, -lift), onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)) {
        AnimatedVisibility(visibility, enter = fadeIn(tween(100)), exit = fadeOut(tween(120))) {
        Surface(Modifier.widthIn(max = 420.dp).padding(horizontal = 12.dp).testTag("shortcut_ring"),
            shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp, shadowElevation = 8.dp) {
            Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    SoundShortcut.entries.forEachIndexed { index, shortcut ->
                        val shown = remember { Animatable(0f) }
                        LaunchedEffect(Unit) {
                            delay(index * 30L)
                            shown.animateTo(1f, spring(dampingRatio = .55f, stiffness = Spring.StiffnessMediumLow))
                        }
                        val on = if (shortcut == SoundShortcut.LOOP) loop.running != null else sound.isOn(shortcut)
                        Column(Modifier.weight(1f).graphicsLayer {
                            scaleX = shown.value; scaleY = shown.value
                            translationY = (1f - shown.value) * 18.dp.toPx()
                        }, horizontalAlignment = Alignment.CenterHorizontally) {
                            FilledTonalIconButton(
                                onClick = { onChoose(shortcut) },
                                enabled = visible && (shortcut != SoundShortcut.LOOP || loop.available),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier.size(48.dp).testTag("shortcut_${shortcut.key()}").semantics {
                                    contentDescription = shortcut.title()
                                    stateDescription = if (on) "On" else "Off"
                                }
                            ) { Icon(shortcutIcons.getValue(shortcut), contentDescription = null, Modifier.size(24.dp)) }
                            Text(shortcut.title(), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = { onDismiss(); onAllSounds() }, Modifier.testTag("shortcut_all_sounds"), enabled = visible) { Text("All sounds") }
                    TextButton(onClick = { onDismiss(); onResetAll() }, Modifier.testTag("shortcut_reset_all"), enabled = visible) { Text("Reset all") }
                }
            }
        }
        }
    }
}

@Composable
fun ShortcutMenu(
    shortcut: SoundShortcut,
    sound: RecipeSound,
    tempoBpm: Float?,
    loop: LoopUi,
    onChange: ((RecipeSound) -> RecipeSound) -> Unit,
    onLoopLength: (Float) -> Unit,
    onLoopRepeats: (Int) -> Unit,
    onLoopRemember: (Boolean) -> Unit,
    onDone: () -> Unit,
    onLoopMove: (Long) -> Unit = {},
    positionMs: () -> Long = { 0L },
    durationMs: Long = 0L,
    /** How loud the song is along its length, 0 to 1; null draws a plain bar. */
    waveform: FloatArray? = null,
    onLoopHere: () -> Unit = {},
    onLoopPlayOn: () -> Unit = {}
) {
    val visibility = remember(shortcut) { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(visibility, enter = fadeIn() + scaleIn(initialScale = .94f)) {
        Surface(Modifier.fillMaxSize().testTag("shortcut_menu_${shortcut.key()}"),
            shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = .94f)) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(shortcutIcons.getValue(shortcut), null, Modifier.size(24.dp))
                    Text(shortcut.title(), Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleLarge)
                    // Up here it leaves the card's last row to the bar that picks the part.
                    if (shortcut == SoundShortcut.LOOP) Row(
                        Modifier.heightIn(min = 48.dp).testTag("loop_remember")
                            .toggleable(loop.remembered, role = Role.Switch, onValueChange = onLoopRemember),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Remember", Modifier.padding(end = 8.dp), style = MaterialTheme.typography.labelLarge)
                        Switch(loop.remembered, onCheckedChange = null)
                    }
                    TextButton(onDone, Modifier.testTag("shortcut_done")) { Text("Done") }
                }
                // Loop has the most rows, and one to drag along: it should never need to scroll.
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (shortcut == SoundShortcut.LOOP) 4.dp else 8.dp)) {
                    when (shortcut) {
                        SoundShortcut.PUNCH -> PunchControls(sound, onChange)
                        SoundShortcut.LOFI -> LofiControls(sound, onChange)
                        SoundShortcut.ECHO -> EchoControls(sound, tempoBpm, onChange)
                        SoundShortcut.FILTER -> FilterControls(sound, onChange)
                        SoundShortcut.LOOP -> {
                            val beats = tempoBpm != null && tempoBpm.isFinite() && tempoBpm > 0f
                            val chosen = if (beats) loop.settings.beats else loop.settings.seconds
                            Text("Length · ${loopLength(chosen, beats)}", style = MaterialTheme.typography.labelLarge)
                            EffectChoices("loop_length", if (beats) listOf(1f, 2f, 4f, 8f, 16f) else listOf(.5f, 1f, 2f, 4f, 8f),
                                chosen, onLoopLength,
                                enabled = { !beats || it * 60000f / tempoBpm!! >= MomentPlayer.MinLoopMs },
                                label = ::shortNumber)
                            if (beats && 60000f / tempoBpm!! < MomentPlayer.MinLoopMs) {
                                Text("Loops need at least ¼ second", style = MaterialTheme.typography.bodySmall)
                            }
                            EffectSlider("loop_repeats", "Repeats", loop.settings.repeats.toFloat(), 2f..16f, steps = 13,
                                valueText = "×${loop.settings.repeats}") { onLoopRepeats(it.roundToInt()) }
                            LoopPartBar(loop, tempoBpm.takeIf { beats }, positionMs, durationMs, waveform, onLoopMove, onLoopHere, onLoopPlayOn)
                            loop.message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }
    }
}

private fun shortNumber(value: Float) =
    if (value == value.roundToInt().toFloat()) value.roundToInt().toString() else value.toString()

private fun loopLength(value: Float, beats: Boolean) =
    "${shortNumber(value)} ${if (!beats) "s" else if (value == 1f) "beat" else "beats"}"

/** 1:05.3: tenths, because a loop a few tenths off is off the beat. */
internal fun loopTime(ms: Long): String {
    val tenths = ms.coerceAtLeast(0L) / 100L
    return String.format(Locale.ROOT, "%d:%02d.%d", tenths / 600, tenths / 10 % 60, tenths % 10)
}

/** The smallest move of the loop's start, while an arrow is held. */
internal const val LoopNudgeMs = 100L

/** How often a held arrow moves the loop by [LoopNudgeMs]. */
private const val NudgeRepeatMs = 90L

/**
 * The part to loop: the whole song's waveform with the looped stretch lit and the handle at its
 * start. Dragging moves the loop and what is heard with it. An arrow tap moves it one beat (a tenth
 * of a second without a tempo); holding one moves it a tenth at a time. While the loop plays,
 * Play on lets the song carry on; then Loop here starts the loop where the finger lands.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoopPartBar(
    loop: LoopUi,
    tempoBpm: Float?,
    positionMs: () -> Long,
    durationMs: Long,
    waveform: FloatArray?,
    onMove: (Long) -> Unit,
    onLoopHere: () -> Unit,
    onPlayOn: () -> Unit
) {
    if (durationMs <= MomentPlayer.MinLoopMs) return
    val scheme = MaterialTheme.colorScheme
    val lastStart = durationMs - MomentPlayer.MinLoopMs
    val start = loop.startMs.coerceIn(0L, lastStart)
    val end = (start + loop.lengthMs).coerceAtMost(durationMs)
    val part = "${loopTime(start)} – ${loopTime(end)}"
    fun move(to: Long) = onMove(to.coerceIn(0L, lastStart))
    val beatMs = tempoBpm?.let { (60_000f / it).roundToInt().toLong() } ?: LoopNudgeMs
    val bar = remember(durationMs) { SliderState(start.toFloat(), trackRange = 0f..durationMs.toFloat()) }
    bar.value = start.toFloat()
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Part · $part", Modifier.weight(1f).testTag("loop_part"), style = MaterialTheme.typography.labelLarge)
            if (loop.running != null) {
                FilledTonalButton(onPlayOn, Modifier.testTag("loop_play_on"), contentPadding = PaddingValues(horizontal = 14.dp)) {
                    Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                    Text("Play on", Modifier.padding(start = 6.dp), maxLines = 1, softWrap = false)
                }
            } else LoopHereButton(loop.available, onLoopHere)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            NudgeButton("loop_earlier", Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Start a beat earlier",
                "Start a tenth of a second earlier", loop.available && start > 0L) { fine -> move(start - if (fine) LoopNudgeMs else beatMs) }
            Slider(
                state = bar,
                onValueChange = { move(it.toLong()) },
                enabled = loop.available,
                modifier = Modifier.weight(1f).testTag("loop_part_bar").semantics {
                    contentDescription = "Part to loop"
                    stateDescription = part
                },
                track = {
                    Canvas(Modifier.fillMaxWidth().height(36.dp)) {
                        fun x(ms: Long) = size.width * (ms.toFloat() / durationMs).coerceIn(0f, 1f)
                        val alpha = if (loop.available) 1f else .38f
                        // Never thinner than it can be seen: one beat of a long song is under a pixel or two.
                        val from = x(start)
                        val to = from + (x(end) - from).coerceAtLeast(6.dp.toPx())
                        val radius = CornerRadius(4.dp.toPx())
                        if (waveform == null || waveform.isEmpty()) {
                            val y = size.height / 2 - 8.dp.toPx()
                            val plain = Size(size.width, 16.dp.toPx())
                            drawRoundRect(scheme.secondaryContainer, Offset(0f, y), plain, CornerRadius(8.dp.toPx()))
                            drawRoundRect(scheme.primary, Offset(from, y), Size(to - from, plain.height), CornerRadius(8.dp.toPx()), alpha = alpha)
                        } else {
                            drawRoundRect(scheme.primary.copy(alpha = .16f * alpha), Offset(from, 0f), Size(to - from, size.height), radius)
                            val step = size.width / waveform.size
                            val stroke = (step * .62f).coerceAtLeast(1f)
                            val least = 2.dp.toPx()
                            for (i in waveform.indices) {
                                val cx = step * (i + .5f)
                                val h = (waveform[i] * size.height).coerceAtLeast(least)
                                val lit = cx in from..to
                                drawLine(if (lit) scheme.primary.copy(alpha = alpha) else scheme.onSurfaceVariant.copy(alpha = .45f * alpha),
                                    Offset(cx, (size.height - h) / 2), Offset(cx, (size.height + h) / 2), stroke)
                            }
                        }
                        val now = x(positionMs())
                        drawLine(scheme.onSurface, Offset(now, 0f), Offset(now, size.height), 2.dp.toPx())
                    }
                }
            )
            NudgeButton("loop_later", Icons.AutoMirrored.Filled.KeyboardArrowRight, "Start a beat later",
                "Start a tenth of a second later", loop.available && start < lastStart) { fine -> move(start + if (fine) LoopNudgeMs else beatMs) }
        }
    }
}

/**
 * Starts the loop the moment the finger lands, not when it lifts: a tap on the beat should catch
 * that beat, and a lift comes a tenth of a second or so later.
 */
@Composable
private fun LoopHereButton(enabled: Boolean, onLoopHere: () -> Unit) {
    val fire by rememberUpdatedState(onLoopHere)
    val interactions = remember { MutableInteractionSource() }
    val scheme = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = if (enabled) scheme.secondaryContainer else scheme.onSurface.copy(alpha = .12f),
        contentColor = if (enabled) scheme.onSecondaryContainer else scheme.onSurface.copy(alpha = .38f),
        modifier = Modifier.heightIn(min = 40.dp).testTag("loop_here")
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (enabled) onClick { fire(); true } else disabled()
            }
            .indication(interactions, ripple())
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    fire()
                    val press = PressInteraction.Press(down.position)
                    interactions.tryEmit(press)
                    waitForUpOrCancellation()
                    interactions.tryEmit(PressInteraction.Release(press))
                }
            }
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Repeat, null, Modifier.size(18.dp))
            Text("Loop here", Modifier.padding(start = 6.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
        }
    }
}

/** An arrow: a tap is one step, holding it moves in fine steps until it lets go. */
@Composable
private fun NudgeButton(tag: String, icon: ImageVector, label: String, fineLabel: String, enabled: Boolean, step: (fine: Boolean) -> Unit) {
    val onStep by rememberUpdatedState(step)
    val interactions = remember { MutableInteractionSource() }
    Box(
        Modifier.size(48.dp).testTag(tag)
            .semantics {
                role = Role.Button
                contentDescription = label
                if (enabled) {
                    onClick { onStep(false); true }
                    customActions = listOf(CustomAccessibilityAction(fineLabel) { onStep(true); true })
                } else disabled()
            }
            .indication(interactions, ripple(bounded = false, radius = 20.dp))
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val press = PressInteraction.Press(down.position)
                    interactions.tryEmit(press)
                    var released = false
                    try {
                        withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                            if (waitForUpOrCancellation() != null) onStep(false)
                            released = true
                        }
                        while (!released) {
                            onStep(true)
                            withTimeoutOrNull(NudgeRepeatMs) {
                                waitForUpOrCancellation()
                                released = true
                            }
                        }
                    } finally {
                        // Also when a held arrow reaches the song's edge and stops: the ripple must not stay on.
                        interactions.tryEmit(PressInteraction.Release(press))
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = LocalContentColor.current.copy(alpha = if (enabled) 1f else .38f))
    }
}

private fun SoundShortcut.key() = name.lowercase(Locale.ROOT)
private fun SoundShortcut.title() = when (this) {
    SoundShortcut.PUNCH -> "Punch"
    SoundShortcut.LOFI -> "Lo-fi"
    SoundShortcut.ECHO -> "Echo"
    SoundShortcut.FILTER -> "Filter"
    SoundShortcut.LOOP -> "Loop"
}

/** Original 24-unit line icons: impact, stair-step waveform, echoes, filter and looped segment. */
private val shortcutIcons = mapOf(
    SoundShortcut.PUNCH to shortcutIcon("Punch") {
        moveTo(13f, 2f); lineTo(5f, 13f); lineTo(11f, 13f); lineTo(10f, 22f); lineTo(19f, 10f); lineTo(13f, 10f); close()
    },
    SoundShortcut.LOFI to shortcutIcon("Lofi") {
        moveTo(2f, 15f); lineTo(6f, 15f); lineTo(6f, 8f); lineTo(10f, 8f); lineTo(10f, 17f); lineTo(14f, 17f); lineTo(14f, 6f); lineTo(18f, 6f); lineTo(18f, 12f); lineTo(22f, 12f)
    },
    SoundShortcut.ECHO to shortcutIcon("Echo") {
        moveTo(4f, 9f); lineTo(4f, 15f); moveTo(9f, 6f); curveTo(14f, 8f, 14f, 16f, 9f, 18f)
        moveTo(15f, 3f); curveTo(23f, 7f, 23f, 17f, 15f, 21f)
    },
    SoundShortcut.FILTER to shortcutIcon("Filter") {
        moveTo(3f, 6f); lineTo(10f, 6f); curveTo(15f, 6f, 13f, 18f, 20f, 18f); lineTo(22f, 18f)
        moveTo(3f, 21f); lineTo(3f, 3f)
    },
    SoundShortcut.LOOP to shortcutIcon("Loop segment") {
        moveTo(5f, 7f); lineTo(5f, 17f); curveTo(5f, 20f, 19f, 20f, 19f, 17f); lineTo(19f, 9f)
        moveTo(2f, 10f); lineTo(5f, 7f); lineTo(8f, 10f)
        moveTo(9f, 5f); lineTo(9f, 9f); moveTo(12f, 3f); lineTo(12f, 11f); moveTo(15f, 5f); lineTo(15f, 9f)
    }
)

private fun shortcutIcon(name: String, draw: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round, pathBuilder = draw)
    }.build()
