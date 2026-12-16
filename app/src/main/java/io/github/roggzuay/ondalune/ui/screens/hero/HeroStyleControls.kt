package io.github.roggzuay.ondalune.ui.screens.hero

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.HeroLayout
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.data.model.HeroVariety
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.ui.screens.ChoiceTile
import io.github.roggzuay.ondalune.ui.screens.GroupLabel
import io.github.roggzuay.ondalune.ui.screens.LookActions
import io.github.roggzuay.ondalune.ui.screens.SettingsToggleRow
import io.github.roggzuay.ondalune.ui.screens.YourMixHero
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelves
import kotlin.math.roundToInt

/** The hero's layout and shapes, with the hero itself on top to see them on. */
@Composable
fun HeroStyleControls(settings: PlayerCustomizationSettings, shelves: HomeShelves, look: LookActions) {
    val style = rememberHeroStyle(settings, shelves)
    val eachMix = settings.heroVariety == HeroVariety.EACH_MIX

    /** Choosing one half keeps the other as it looks now, and stops the next mix from changing it. */
    fun keep(layout: HeroLayout, shapes: HeroShapeSet) {
        if (layout != settings.heroLayout) look.setHeroLayout(layout)
        if (shapes != settings.heroShapes) look.setHeroShapes(shapes)
        if (eachMix) look.setHeroVariety(HeroVariety.FIXED)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.fillMaxWidth().clipToBounds(), contentAlignment = Alignment.TopCenter) {
            YourMixHero(
                shelves = shelves,
                onPlay = { null },
                onNewMix = {},
                onMakeAMix = {},
                onOpenPlayer = {},
                modifier = Modifier.scaledTo(0.6f, PreviewWidth),
                layout = style.layout,
                shapes = style.shapes,
                preview = true
            )
        }
        GroupLabel("Layout")
        TileRows(HeroLayout.entries, perRow = 4) { layout, modifier ->
            ChoiceTile(
                label = layout.label,
                selected = layout == style.layout,
                testTag = "hero_layout_${layout.name}",
                modifier = modifier.selectable(layout == style.layout, role = Role.RadioButton) { keep(layout, style.shapes) }
            ) { HeroLayoutMiniature(layout, style.shapes, style.mixKey) }
        }
        GroupLabel("Shapes")
        TileRows(HeroShapeSet.entries, perRow = 3) { shapes, modifier ->
            ChoiceTile(
                label = shapes.label,
                selected = shapes == style.shapes,
                testTag = "hero_shapes_${shapes.name}",
                modifier = modifier.selectable(shapes == style.shapes, role = Role.RadioButton) { keep(style.layout, shapes) }
            ) { ShapesMiniature(shapes, style.mixKey) }
        }
        SettingsToggleRow(
            title = "A new style with each mix",
            subtitle = "Every new mix gets its own layout and shapes",
            checked = eachMix,
            onCheckedChange = { look.setHeroVariety(if (it) HeroVariety.EACH_MIX else HeroVariety.FIXED) },
            testTag = "toggle_hero_each_mix"
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeroStyleSheet(
    settings: PlayerCustomizationSettings,
    shelves: HomeShelves,
    look: LookActions,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
                .testTag("hero_style_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Hero style", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            HeroStyleControls(settings, shelves, look)
        }
    }
}

/** The widest the preview is laid out: under the width that puts the hero's title beside its covers. */
private val PreviewWidth = 440.dp

/** Lays its content out as wide as it would be on Home, then draws it, and takes room, at [scale]. */
private fun Modifier.scaledTo(scale: Float, maxWidth: Dp) = layout { measurable, constraints ->
    val width = (constraints.maxWidth / scale).roundToInt().coerceAtMost(maxWidth.roundToPx())
    val placeable = measurable.measure(Constraints(minWidth = width, maxWidth = width))
    layout((placeable.width * scale).roundToInt(), (placeable.height * scale).roundToInt()) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

@Composable
private fun <T> TileRows(items: List<T>, perRow: Int, tile: @Composable (T, Modifier) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { tile(it, Modifier.weight(1f).clip(RoundedCornerShape(16.dp))) }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun miniatureColors(): List<Color> =
    with(MaterialTheme.colorScheme) { listOf(primary, tertiary, secondary) }

/** The arrangement itself, shrunk to the tile. */
@Composable
fun HeroLayoutMiniature(layout: HeroLayout, shapes: HeroShapeSet, mixKey: Int, maxPieces: Int = Int.MAX_VALUE) {
    val colors = miniatureColors()
    val pieces = remember(layout, shapes, mixKey, maxPieces) {
        layout.arrangement().pieces.take(maxPieces).mapIndexed { i, piece ->
            piece.resolve(MiniatureWidth, 0.dp) to shapes.shapeFor(piece.role, piece.variant, i, mixKey)
        }
    }
    Canvas(Modifier.fillMaxSize().padding(4.dp)) {
        // The covers sit between 227 and 533 dp down the hero.
        val unit = minOf(size.width / MiniatureWidth.value, size.height / 306f)
        translate((size.width - MiniatureWidth.value * unit) / 2, (size.height - 306f * unit) / 2) {
            pieces.forEachIndexed { i, (rect, shape) ->
                drawShape(
                    shape, colors[i % colors.size],
                    Offset(rect.left.value, rect.top.value - 227f) * unit,
                    Size(rect.width.value, rect.height.value) * unit,
                    rect.rotation
                )
            }
        }
    }
}

private val MiniatureWidth = 340.dp

/** One of each role's shapes, the long one drawn long. */
@Composable
private fun ShapesMiniature(shapes: HeroShapeSet, mixKey: Int) {
    val colors = miniatureColors()
    val cut = remember(shapes, mixKey) {
        HeroRole.entries.mapIndexed { i, role -> role to shapes.shapeFor(role, 0, i, mixKey) }
    }
    Canvas(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
        val gap = 3.dp.toPx()
        // Three square shapes and one half as long again.
        val side = minOf((size.width - gap * 3) / 4.5f, size.height * 0.6f)
        var x = (size.width - side * 4.5f - gap * 3) / 2
        cut.forEachIndexed { i, (role, shape) ->
            val width = if (role == HeroRole.LONG) side * 1.5f else side
            drawShape(shape, colors[i % colors.size], Offset(x, (size.height - side) / 2), Size(width, side))
            x += width + gap
        }
    }
}

private fun DrawScope.drawShape(shape: Shape, color: Color, at: Offset, size: Size, degrees: Float = 0f) =
    rotate(degrees, pivot = at + Offset(size.width / 2, size.height / 2)) {
        translate(at.x, at.y) { drawOutline(shape.createOutline(size, layoutDirection, this), color) }
    }
