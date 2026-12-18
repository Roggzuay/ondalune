package io.github.roggzuay.ondalune.ui.components

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import dev.chrisbanes.haze.HazeState
import io.github.roggzuay.ondalune.data.model.NavLabels
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion
import io.github.roggzuay.ondalune.ui.theme.LocalStyleSpec
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BallSize = 56.dp
private val OpenHeight = 62.dp
private val SideRoom = 12.dp
private val FootRoom = 10.dp
private val RollerSize = 42.dp

/** How long after the ball arrives its tabs are made, out of the way of the page's own start. */
private const val WarmUpMs = 800L

/** Where the roll hands over from the rolling ball to the tab it stops on. */
private const val Landing = 0.82f

/** Whether the Ball bar is open. [roll] is 0 for the ball and 1 for the full bar; springs pass 1 and come back. */
@Stable
class NavigationBallState {
    var open by mutableStateOf(false)
    internal val roll = Animatable(0f)
    internal val spread: Float get() = roll.value.coerceIn(0f, 1f)
}

/** How many whole turns a ball [size] wide makes over [distance], so its icon always lands upright. */
internal fun ballTurns(distance: Float, size: Float): Int =
    if (distance <= 0f || size <= 0f) 0 else (distance / (PI.toFloat() * size)).roundToInt().coerceAtLeast(1)

/**
 * The Ball bar: a small glass ball in the bottom right corner with the open tab's icon in it. A tap
 * pops it and it rolls to the left, unrolling the bar behind it, and comes to rest on the tab it
 * stands for. Choosing a tab, Back, or touching the page rolls it up again. Right and left are the
 * screen's own, like the order of the tabs, in every language.
 */
@Composable
internal fun <T> NavigationBall(
    items: List<ExpressiveNavItem<T>>,
    selectedId: T,
    onSelect: (T) -> Unit,
    state: NavigationBallState,
    hazeState: HazeState?,
    navigationLayout: NavigationLayout,
    itemKey: (T) -> String,
    modifier: Modifier = Modifier
) {
    val reduced = LocalReducedMotion.current
    val haptics = LocalHapticFeedbackManager.current ?: rememberHapticFeedbackManager()
    val roll = state.roll
    val pop = remember { Animatable(1f) }
    LaunchedEffect(state.open, reduced) {
        val target = if (state.open) 1f else 0f
        when {
            roll.value == target && !roll.isRunning -> Unit
            reduced -> roll.snapTo(target)
            else -> {
                launch {
                    pop.snapTo(0.82f)
                    pop.animateTo(1f, spring(dampingRatio = 0.36f, stiffness = 420f))
                }
                roll.animateTo(target, if (state.open) spring(0.58f, 170f) else spring(0.72f, 240f))
            }
        }
    }
    DisposableEffect(state) { onDispose { state.open = false } }
    if (state.open) BackHandler { state.open = false }

    val selected = items.firstOrNull { it.id == selectedId }
    val scheme = MaterialTheme.colorScheme
    val pill = RoundedCornerShape(percent = 50)
    val labelled = LocalStyleSpec.current.pages.nav.labels != NavLabels.NEVER
    val showItems by remember(state) { derivedStateOf { state.open || roll.value > 0.02f } }
    // The tabs are made ready once the page has settled, so the first tap has only to show them.
    var warm by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(WarmUpMs)
        warm = true
    }
    val showRoller by remember(state) { derivedStateOf { roll.value < 0.995f } }

    BoxWithConstraints(modifier.fillMaxWidth().height(OpenHeight + FootRoom)) {
        val full = minOf(maxWidth, 760.dp) - SideRoom * 2
        val density = LocalDensity.current
        val fullPx = with(density) { full.toPx() }
        // From the right edge: where the rolling ball starts, and the tab it stops on.
        val start = with(density) { (BallSize / 2).toPx() }
        val stop = navigationLayout.slots(fullPx).firstOrNull { slot -> selected != null && slot.id == itemKey(selected.id) }
            ?.let { fullPx - it.center } ?: start
        val turns = ballTurns(stop - start, with(density) { BallSize.toPx() })

        fun widthAt(t: Float): Dp = lerp(BallSize, full, t).coerceIn(BallSize * 0.9f, full + SideRoom / 2)

        Box(
            Modifier
                .align(AbsoluteAlignment.BottomRight)
                .absolutePadding(right = SideRoom, bottom = FootRoom)
                .layout { measurable, _ ->
                    val w = widthAt(roll.value).roundToPx()
                    val h = lerp(BallSize, OpenHeight, state.spread).roundToPx()
                    val placeable = measurable.measure(Constraints.fixed(w, h))
                    layout(w, h) { placeable.place(0, 0) }
                }
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                    transformOrigin = TransformOrigin(1f - (start / size.width.coerceAtLeast(1f)).coerceAtMost(0.5f), 0.5f)
                }
                .shadow(10.dp, pill, ambientColor = Color.Black.copy(alpha = 0.4f), spotColor = Color.Black.copy(alpha = 0.4f))
                .frosted(hazeState, pill)
                // Glass catches the light on its top edge and fades to a hairline below.
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.32f), scheme.onSurface.copy(alpha = 0.08f))), pill)
                .then(
                    if (state.open) Modifier else Modifier
                        .clickable(onClickLabel = "Open the navigation bar", role = Role.Button) {
                            haptics.performSubtleTick()
                            state.open = true
                        }
                        .semantics { contentDescription = selected?.let { "Navigation, on ${it.label}" } ?: "Navigation" }
                        .testTag("navigation_ball")
                )
        ) {
            if (showItems || warm) DockItems(
                items = items,
                selectedId = selectedId,
                onSelect = { state.open = false; onSelect(it) },
                hazeState = hazeState,
                compact = true,
                navigationLayout = navigationLayout,
                itemKey = itemKey,
                // Always as wide as the open bar and held to its right end, so the tabs stand still
                // while the bar unrolls over them.
                modifier = (if (showItems) Modifier else Modifier.clearAndSetSemantics {})
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(Constraints.fixed(full.roundToPx(), OpenHeight.roundToPx()))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            if (showItems) placeable.place(constraints.maxWidth - placeable.width, (constraints.maxHeight - placeable.height) / 2)
                        }
                    }
                    .padding(horizontal = if (items.size > 5) 2.dp else 6.dp, vertical = 4.dp),
                reveal = { center, isSelected ->
                    val t = roll.value
                    val shown = if (isSelected) {
                        ((t - Landing) / (1f - Landing)).coerceIn(0f, 1f)
                    } else {
                        // Each tab tumbles in as the bar's end passes it.
                        val edge = fullPx - widthAt(t).toPx()
                        // The first one stands closer to the end than that, and is whole once the bar is.
                        ((center - edge) / minOf(64.dp.toPx(), center).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    }
                    alpha = shown
                    if (!isSelected) {
                        scaleX = 0.4f + 0.6f * shown
                        scaleY = 0.4f + 0.6f * shown
                        rotationZ = 120f * (1f - shown)
                    }
                }
            )
            if (showRoller) Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .layout { measurable, constraints ->
                        val side = RollerSize.roundToPx()
                        val placeable = measurable.measure(Constraints.fixed(side, side))
                        layout(side, side) {
                            val fromRight = lerp(start, stop, roll.value)
                            placeable.place((constraints.maxWidth - fromRight - side / 2f).roundToInt(), 0)
                        }
                    }
                    .graphicsLayer {
                        val t = roll.value
                        alpha = 1f - ((t - Landing) / (1f - Landing)).coerceIn(0f, 1f)
                        rotationZ = -360f * turns * t
                        // A tab's icon stands above its name; the ball settles at the same height.
                        translationY = if (labelled) -8.dp.toPx() * state.spread else 0f
                    },
                contentAlignment = Alignment.Center
            ) {
                // Its colour comes up as it starts to roll: at rest it is only glass.
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = (roll.value * 4f).coerceIn(0f, 1f) }
                        .background(scheme.secondaryContainer, CircleShape)
                )
                Icon(
                    selected?.selectedIcon ?: Icons.Filled.Menu,
                    contentDescription = null,
                    tint = lerpColor(scheme.onSurface, scheme.onSecondaryContainer, if (state.open) 1f else 0f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * The mini player and the [NavigationBall] together: side by side while the ball is at rest, and the
 * player steps up out of the way, back to its full width, as the bar unrolls.
 */
@Composable
internal fun NavigationBallBar(state: NavigationBallState, miniPlayer: @Composable () -> Unit, ball: @Composable () -> Unit) {
    Layout(contents = listOf(miniPlayer, ball), modifier = Modifier.fillMaxWidth()) { (players, balls), constraints ->
        val t = state.spread
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val bar = balls.map { it.measure(loose) }
        val barHeight = bar.maxOfOrNull { it.height } ?: 0
        val beside = lerp((BallSize + SideRoom / 2).toPx(), 0f, t).roundToInt()
        val mini = players.map { it.measure(loose.copy(maxWidth = (constraints.maxWidth - beside).coerceAtLeast(0))) }
        val miniHeight = mini.maxOfOrNull { it.height } ?: 0
        // At rest the two share a middle line.
        val middle = (FootRoom + BallSize / 2).toPx()
        val foot = lerp((middle - miniHeight / 2f).coerceAtLeast(0f), barHeight.toFloat(), t).roundToInt()
        val height = maxOf(barHeight, if (miniHeight > 0) foot + miniHeight else 0)
        layout(constraints.maxWidth, height) {
            mini.forEach { it.place(0, height - foot - it.height) }
            bar.forEach { it.place(0, height - it.height) }
        }
    }
}

/** Touching this rolls the Ball bar up, and still does what it was for. */
internal fun Modifier.rollsUp(ball: NavigationBallState): Modifier = pointerInput(ball) {
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (ball.open && event.changes.any { it.changedToDownIgnoreConsumed() }) ball.open = false
        }
    }
}
