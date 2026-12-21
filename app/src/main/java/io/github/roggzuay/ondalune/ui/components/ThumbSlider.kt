package io.github.roggzuay.ondalune.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/** How far from the handle a touch can land and still move it. */
internal val ThumbReach: Dp = 28.dp

/**
 * A slider that moves only when the touch starts on its handle.
 *
 * In a long scrolling sheet a plain slider takes any scroll that begins on its track with a little
 * sideways wobble, and jumps to wherever the finger landed: scroll the EQ sheet with your right
 * thumb and Bass quietly ends up at +4 dB. Here a touch away from the handle changes nothing and
 * the sheet scrolls as it should. TalkBack and keyboard changes still go through.
 */
@Composable
fun ThumbSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier
) {
    val reach = with(LocalDensity.current) { ThumbReach.toPx() }
    // Right to left, the slider runs from the right edge and so does its handle.
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val current by rememberUpdatedState(value)
    // Null while no finger is down, so changes that come from no touch at all are let through.
    var fromHandle by remember { mutableStateOf<Boolean?>(null) }
    Slider(
        value = value,
        onValueChange = { if (fromHandle != false) onValueChange(it) },
        valueRange = valueRange,
        modifier = modifier.pointerInput(valueRange, reach, rtl) {
            awaitEachGesture {
                try {
                    // Seen before the slider sees it, so the answer is ready for its first change.
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val width = size.width.toFloat()
                    val x = if (rtl) width - down.position.x else down.position.x
                    fromHandle = startsOnHandle(x, width, current, valueRange, reach)
                    // Cleared after the slider has had the lift too, since a tap changes it on the lift.
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                    } while (event.changes.any { it.pressed })
                } finally {
                    // Also when the gesture is called off, or TalkBack would stay locked out.
                    fromHandle = null
                }
            }
        }
    )
}

/** Whether a touch at [x] across a slider [width] wide lands within [reach] of the handle for [value]. */
internal fun startsOnHandle(
    x: Float,
    width: Float,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    reach: Float
): Boolean {
    val span = range.endInclusive - range.start
    if (width <= 0f || span <= 0f) return true
    val fraction = ((value - range.start) / span).coerceIn(0f, 1f)
    return abs(x - fraction * width) <= reach
}
