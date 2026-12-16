package io.github.roggzuay.ondalune.ui.screens.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.ThemePalette
import io.github.roggzuay.ondalune.ui.screens.ChoiceTile
import io.github.roggzuay.ondalune.ui.theme.buildOndaluneColorScheme
import kotlin.math.roundToInt

/** Every way of making a palette, each shown in the three main colours it makes from [seedHex]. */
@Composable
fun PaletteStyleTiles(selected: ThemePalette, seedHex: String, isDark: Boolean, onSelect: (ThemePalette) -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ThemePalette.entries.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { palette ->
                    val colors = remember(palette, seedHex, isDark) {
                        buildOndaluneColorScheme(context, seedHex, isDark, isAmoled = false, palette = palette)
                            .let { listOf(it.primary, it.secondary, it.tertiary) }
                    }
                    ChoiceTile(
                        label = palette.label,
                        selected = palette == selected,
                        testTag = "palette_${palette.name}",
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .selectable(palette == selected, role = Role.RadioButton) { onSelect(palette) }
                    ) {
                        Row(Modifier.fillMaxSize().clip(RoundedCornerShape(13.dp))) {
                            colors.forEach { Box(Modifier.weight(1f).fillMaxHeight().background(it)) }
                        }
                    }
                }
            }
        }
    }
}

/** From softer to stronger, -1 to 1. Told once, when the finger lifts, so the app repaints once. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ContrastSlider(value: Float, onChange: (Float) -> Unit) {
    val state = remember(value) { SliderState(value = value, trackRange = -1f..1f) }
    Column {
        Slider(
            state = state,
            // Tenths, so the middle is easy to land on again.
            onValueChange = { state.value = (it * 10).roundToInt() / 10f },
            onValueChangeFinished = { onChange(state.value) },
            track = { SliderDefaults.CenteredTrack(it) },
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Contrast" }
                .testTag("contrast_slider")
        )
        Row(Modifier.fillMaxWidth()) {
            listOf("Softer" to TextAlign.Start, "Default" to TextAlign.Center, "Stronger" to TextAlign.End).forEach { (label, align) ->
                Text(
                    text = label,
                    textAlign = align,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (label == "Default" && state.value == 0f) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
