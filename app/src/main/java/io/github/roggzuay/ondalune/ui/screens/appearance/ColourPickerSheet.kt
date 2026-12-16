package io.github.roggzuay.ondalune.ui.screens.appearance

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.ColorSeedPattern
import io.github.roggzuay.ondalune.data.model.ThemePalette
import io.github.roggzuay.ondalune.ui.theme.buildOndaluneColorScheme
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Colours to start from, as hex to name. */
internal val SeedSwatches = listOf(
    "#FF6B5B" to "Coral", "#F2E3C6" to "Warm cream", "#E8A33D" to "Amber", "#D9534F" to "Tomato",
    "#2BB3A3" to "Atomic teal", "#3A7BD5" to "Cobalt", "#8E7CC3" to "Lavender", "#C9CED6" to "Chrome silver",
    "#7BC47F" to "Mint", "#F48FB1" to "Bubblegum", "#5D4037" to "Cocoa", "#222831" to "Ink"
)

/** A typed colour as #RRGGBB in capitals, with or without its #, or null when it isn't one. */
fun parseSeedHex(text: String): String? {
    val trimmed = text.trim()
    val hex = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
    return hex.takeIf(ColorSeedPattern::matches)?.uppercase()
}

private data class Hsv(val hue: Float, val saturation: Float, val value: Float) {
    fun toHex() = "#%06X".format(Color.hsv(hue, saturation, value).toArgb() and 0xFFFFFF)
}

/** Greys and black have no hue or depth of their own, so those keep whatever the wheel showed. */
private fun hsvOf(hex: String, previous: Hsv? = null): Hsv {
    val hsv = FloatArray(3).also { AndroidColor.colorToHSV(AndroidColor.parseColor(hex), it) }
    return Hsv(
        hue = if (hsv[1] == 0f && previous != null) previous.hue else hsv[0],
        saturation = if (hsv[2] == 0f && previous != null) previous.saturation else hsv[1],
        value = hsv[2]
    )
}

private fun seedColor(hex: String) = Color(AndroidColor.parseColor(hex))

/** Pick the colour the app is painted from. Nothing changes until Use colour. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColourPickerSheet(
    initialHex: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
    palette: ThemePalette = ThemePalette.VIBRANT,
    contrast: Float = 0f
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        ColourPickerContent(initialHex, palette, contrast, onPick)
    }
}

@Composable
internal fun ColourPickerContent(initialHex: String, palette: ThemePalette, contrast: Float, onPick: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initialHex) }
    val typed = parseSeedHex(text)
    var hex by rememberSaveable { mutableStateOf(parseSeedHex(initialHex) ?: SeedSwatches.first().first) }
    var hsv by remember { mutableStateOf(hsvOf(hex)) }
    fun use(newHex: String) {
        hex = newHex
        hsv = hsvOf(newHex, hsv)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .navigationBarsPadding()
            .padding(bottom = 16.dp)
            .testTag("colour_picker_sheet"),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("My colour", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.fillMaxWidth())
        SeedWheel(
            hsv = hsv,
            onChange = {
                hsv = it
                hex = it.toHex()
                text = hex
            },
            modifier = Modifier.widthIn(max = 248.dp).fillMaxWidth().aspectRatio(1f).testTag("seed_wheel")
        )
        SchemeStrip(hex, palette, contrast)
        SwatchGrid(selected = typed, onSelect = { text = it; use(it) })
        OutlinedTextField(
            value = text,
            onValueChange = { new ->
                text = new.take(9)
                parseSeedHex(text)?.let(::use)
            },
            label = { Text("Colour code") },
            supportingText = { if (typed == null) Text("Six characters, 0–9 and A–F, like #2BB3A3") },
            isError = typed == null,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            ),
            modifier = Modifier.fillMaxWidth().testTag("seed_hex_field")
        )
        Button(
            onClick = { typed?.let(onPick) },
            enabled = typed != null,
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("seed_use_button")
        ) { Text("Use colour") }
    }
}

// The wheel's parts, as fractions of its width.
private const val RingCentre = 0.44f
private const val RingWidth = 0.11f
private const val RingInner = RingCentre - RingWidth / 2f
private const val SquareHalf = 0.25f

/**
 * Hue round the ring, how deep and how bright in the square. Screen readers use the swatches and
 * the code field below it, which reach every colour.
 */
@Composable
private fun SeedWheel(hsv: Hsv, onChange: (Hsv) -> Unit, modifier: Modifier = Modifier) {
    val current by rememberUpdatedState(hsv)
    val change by rememberUpdatedState(onChange)
    val ring = remember { Brush.sweepGradient((0..12).map { Color.hsv(it * 30f % 360f, 1f, 1f) }) }
    val hue = Color.hsv(hsv.hue, 1f, 1f)
    Canvas(
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                val side = size.width.toFloat()
                val centre = Offset(side / 2f, size.height / 2f)
                val distance = (down.position - centre).getDistance()
                // The corners outside the ring still scroll the sheet.
                if (distance > side / 2f) return@awaitEachGesture
                val onRing = distance > side * RingInner
                fun pick(at: Offset) {
                    val d = at - centre
                    change(
                        if (onRing) {
                            val degrees = Math.toDegrees(atan2(d.y, d.x).toDouble()).toFloat()
                            current.copy(hue = (degrees + 360f) % 360f)
                        } else {
                            val half = side * SquareHalf
                            current.copy(
                                saturation = ((d.x + half) / (2 * half)).coerceIn(0f, 1f),
                                value = (1f - (d.y + half) / (2 * half)).coerceIn(0f, 1f)
                            )
                        }
                    )
                }
                down.consume()
                pick(down.position)
                drag(down.id) { it.consume(); pick(it.position) }
            }
        }
    ) {
        val side = size.width
        drawCircle(ring, radius = side * RingCentre, style = Stroke(side * RingWidth))
        val half = side * SquareHalf
        val topLeft = center - Offset(half, half)
        val square = Size(half * 2, half * 2)
        val corner = CornerRadius(side * 0.04f)
        drawRoundRect(Brush.horizontalGradient(listOf(Color.White, hue), topLeft.x, topLeft.x + square.width), topLeft, square, corner)
        drawRoundRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black), topLeft.y, topLeft.y + square.height), topLeft, square, corner)
        val angle = Math.toRadians(hsv.hue.toDouble())
        handle(center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * (side * RingCentre), hue)
        handle(
            topLeft + Offset(hsv.saturation * square.width, (1f - hsv.value) * square.height),
            Color.hsv(hsv.hue, hsv.saturation, hsv.value)
        )
    }
}

private fun DrawScope.handle(at: Offset, fill: Color) {
    drawCircle(Color.Black.copy(alpha = 0.35f), radius = 13.dp.toPx(), center = at)
    drawCircle(Color.White, radius = 12.dp.toPx(), center = at)
    drawCircle(fill, radius = 9.dp.toPx(), center = at)
}

/** What the app would be painted in with this colour. */
@Composable
private fun SchemeStrip(hex: String, palette: ThemePalette, contrast: Float) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val scheme = remember(hex, palette, contrast, isDark) {
        buildOndaluneColorScheme(context, hex, isDark, isAmoled = false, palette = palette, contrast = contrast.toDouble())
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .semantics { contentDescription = "Colours made from this one" }
            .testTag("seed_scheme_strip")
    ) {
        listOf(scheme.primary, scheme.primaryContainer, scheme.secondaryContainer, scheme.tertiary, scheme.surfaceContainerHighest)
            .forEach { Box(Modifier.weight(1f).fillMaxHeight().background(it)) }
    }
}

@Composable
private fun SwatchGrid(selected: String?, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SeedSwatches.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { (hex, name) ->
                    val color = seedColor(hex)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .selectable(selected == hex, role = Role.RadioButton) { onSelect(hex) }
                            .semantics { contentDescription = name }
                            .testTag("swatch_$hex")
                            .background(color)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    ) {
                        if (selected == hex) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = if (color.luminance() > 0.4f) Color.Black else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
