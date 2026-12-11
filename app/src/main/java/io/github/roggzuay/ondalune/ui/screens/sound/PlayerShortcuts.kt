package io.github.roggzuay.ondalune.ui.screens.sound

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    onDone: () -> Unit
) {
    val visibility = remember(shortcut) { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(visibility, enter = fadeIn() + scaleIn(initialScale = .94f)) {
        Surface(Modifier.fillMaxSize().testTag("shortcut_menu_${shortcut.key()}"),
            shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface.copy(alpha = .94f)) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(shortcutIcons.getValue(shortcut), null, Modifier.size(24.dp))
                    Text(shortcut.title(), Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleLarge)
                    TextButton(onDone, Modifier.testTag("shortcut_done")) { Text("Done") }
                }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (shortcut) {
                        SoundShortcut.PUNCH -> PunchControls(sound, onChange)
                        SoundShortcut.LOFI -> LofiControls(sound, onChange)
                        SoundShortcut.ECHO -> EchoControls(sound, tempoBpm, onChange)
                        SoundShortcut.FILTER -> FilterControls(sound, onChange)
                        SoundShortcut.LOOP -> {
                            val beats = tempoBpm != null && tempoBpm.isFinite() && tempoBpm > 0f
                            Text("Length", style = MaterialTheme.typography.labelLarge)
                            EffectChoices("loop_length", if (beats) listOf(1f, 2f, 4f, 8f, 16f) else listOf(.5f, 1f, 2f, 4f, 8f),
                                if (beats) loop.settings.beats else loop.settings.seconds, onLoopLength,
                                enabled = { !beats || it * 60000f / tempoBpm!! >= MomentPlayer.MinLoopMs }) {
                                "${if (it == it.roundToInt().toFloat()) it.roundToInt().toString() else it.toString()} ${if (beats) "beats" else "s"}"
                            }
                            if (beats && 60000f / tempoBpm!! < MomentPlayer.MinLoopMs) {
                                Text("Loops need at least ¼ second", style = MaterialTheme.typography.bodySmall)
                            }
                            EffectSlider("loop_repeats", "Repeats", loop.settings.repeats.toFloat(), 2f..16f, steps = 13,
                                valueText = "×${loop.settings.repeats}") { onLoopRepeats(it.roundToInt()) }
                            EffectSwitch("loop_remember", "Remember", loop.remembered, onLoopRemember)
                            loop.message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }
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
