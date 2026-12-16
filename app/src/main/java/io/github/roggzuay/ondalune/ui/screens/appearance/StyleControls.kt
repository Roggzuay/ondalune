package io.github.roggzuay.ondalune.ui.screens.appearance

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.ArtShape
import io.github.roggzuay.ondalune.data.model.MotionStyle
import io.github.roggzuay.ondalune.data.model.NowPlayingRow
import io.github.roggzuay.ondalune.ui.screens.ChoiceTile
import io.github.roggzuay.ondalune.ui.theme.artShape
import io.github.roggzuay.ondalune.ui.theme.colors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp

/** Every shape a cover can be cut into, each drawn as that shape. */
@Composable
fun ArtShapeTiles(selected: ArtShape, onSelect: (ArtShape) -> Unit, tagPrefix: String = "art") {
    val scheme = MaterialTheme.colorScheme
    val perRow = 4
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ArtShape.entries.chunked(perRow).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { shape ->
                    ChoiceTile(
                        label = shape.label,
                        selected = shape == selected,
                        testTag = "${tagPrefix}_${shape.name}",
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .selectable(shape == selected, role = Role.RadioButton) { onSelect(shape) }
                    ) {
                        Row(
                            Modifier.fillMaxSize().padding(6.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Mixed gives each album its own shape, so it shows more than one.
                            repeat(if (shape == ArtShape.MIXED) 3 else 1) { key ->
                                Box(
                                    Modifier
                                        .then(if (shape == ArtShape.MIXED) Modifier.weight(1f) else Modifier.fillMaxHeight())
                                        .aspectRatio(1f)
                                        .clip(artShape(shape, key))
                                        .background(Brush.linearGradient(listOf(scheme.primary, scheme.tertiary)))
                                )
                            }
                        }
                    }
                }
                repeat(perRow - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** The playing song's row in a list, each drawn in the colours it would have. */
@Composable
fun NowPlayingRowTiles(selected: NowPlayingRow, onSelect: (NowPlayingRow) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        NowPlayingRow.entries.forEach { row ->
            val colors = row.colors(scheme)
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .selectable(row == selected, role = Role.RadioButton) { onSelect(row) }
                    .testTag("npr_${row.name}")
                    .background(colors.container)
                    .then(if (row == selected) Modifier.border(2.dp, scheme.outline, shape) else Modifier)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Text(row.label, style = MaterialTheme.typography.titleSmall, color = colors.accent, modifier = Modifier.weight(1f))
                if (row == selected) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = colors.content, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** Springy or calm, each drawn as the path a moving thing takes: one overshoots, one settles. */
@Composable
fun MotionTiles(selected: MotionStyle, onSelect: (MotionStyle) -> Unit) {
    val line = MaterialTheme.colorScheme.primary
    val rest = MaterialTheme.colorScheme.outlineVariant
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        MotionStyle.entries.forEach { style ->
            ChoiceTile(
                label = style.label,
                selected = style == selected,
                testTag = "motion_${style.name}",
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .selectable(style == selected, role = Role.RadioButton) { onSelect(style) }
            ) {
                Canvas(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    val target = size.height * 0.36f
                    fun y(t: Float): Float {
                        val left = if (style == MotionStyle.CALM) exp(-5f * t) else exp(-4f * t) * cos(3.2f * PI.toFloat() * t)
                        return target + (size.height - target) * left
                    }
                    drawLine(rest, center.copy(x = 0f, y = target), center.copy(x = size.width, y = target), 1.dp.toPx())
                    val path = Path().apply {
                        moveTo(0f, y(0f))
                        for (step in 1..40) lineTo(size.width * step / 40f, y(step / 40f))
                    }
                    drawPath(path, line, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
    }
}
