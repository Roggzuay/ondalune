package io.github.roggzuay.ondalune.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import kotlin.math.roundToInt

/** The bar's even slots, in the saved order. */
@Composable
fun NavigationButtonLayout(
    layout: NavigationLayout,
    modifier: Modifier = Modifier,
    content: @Composable (String) -> Unit
) {
    val safe = layout.sanitized()
    Layout(modifier = modifier, content = {
        safe.ids.forEach { id -> key(id) { content(id) } }
    }) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val slots = safe.slots(width.toFloat())
        val lefts = slots.map { it.left.roundToInt() }
        val children = measurables.mapIndexed { i, measurable ->
            val right = (slots[i].left + slots[i].width).roundToInt()
            measurable.measure(Constraints.fixed((right - lefts[i]).coerceAtLeast(0), height))
        }
        layout(width, height) {
            // place(), rather than placeRelative(): "on the left" stays on the left in every language.
            children.forEachIndexed { i, child -> child.place(lefts[i], 0) }
        }
    }
}
