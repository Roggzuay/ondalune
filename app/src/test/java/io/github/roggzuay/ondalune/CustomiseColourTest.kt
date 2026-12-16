package io.github.roggzuay.ondalune

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import io.github.roggzuay.ondalune.data.model.ThemePalette
import io.github.roggzuay.ondalune.ui.screens.appearance.ColourPickerSheet
import io.github.roggzuay.ondalune.ui.screens.appearance.ContrastSlider
import io.github.roggzuay.ondalune.ui.screens.appearance.PaletteStyleTiles
import io.github.roggzuay.ondalune.ui.screens.appearance.SeedSwatches
import io.github.roggzuay.ondalune.ui.screens.appearance.parseSeedHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Picking a colour of your own, the palette made from it, and how strong its contrast is. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomiseColourTest {
    @get:Rule val compose = createComposeRule()

    private var picked: String? = null

    private fun openPicker(initial: String = "#FF6B5B") = compose.setContent {
        MaterialTheme { ColourPickerSheet(initialHex = initial, onPick = { picked = it }, onDismiss = {}) }
    }

    @Test
    fun parseSeedHexAccepts() {
        assertEquals("#2BB3A3", parseSeedHex("#2bb3a3"))
        assertEquals("#2BB3A3", parseSeedHex(" 2BB3A3 "))
    }

    @Test
    fun parseSeedHexRejects() {
        listOf("#12345", "#GGGGGG", "", "#2BB3A3FF", "##2BB3A3").forEach { assertNull(it, parseSeedHex(it)) }
    }

    @Test
    fun everySwatchIsAColourTheStoreAccepts() {
        assertEquals(12, SeedSwatches.size)
        SeedSwatches.forEach { (hex, name) -> assertEquals(name, hex, parseSeedHex(hex)) }
    }

    @Test
    fun swatchTapPicksCustomColour() {
        openPicker()
        compose.onNodeWithTag("swatch_#2BB3A3").performScrollTo().performClick()
        compose.onNodeWithTag("swatch_#2BB3A3").assertIsSelected()
        assertNull("nothing is written before Use colour", picked)
        compose.onNodeWithText("Use colour").performScrollTo().performClick()
        assertEquals("#2BB3A3", picked)
    }

    @Test
    fun typedHexIsUsedAndABadOneCannotBe() {
        openPicker()
        compose.onNodeWithTag("seed_hex_field").performScrollTo().performTextReplacement("12")
        compose.onNodeWithText("Use colour").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("seed_hex_field").performScrollTo().performTextReplacement("3a7bd5")
        compose.onNodeWithText("Use colour").performScrollTo().assertIsEnabled().performClick()
        assertEquals("#3A7BD5", picked)
    }

    @Test
    fun draggingTheRingChangesTheColour() {
        openPicker("#FF0000")
        // Nine o'clock on the ring is half a turn from red.
        compose.onNodeWithTag("seed_wheel").performScrollTo().performTouchInput {
            down(androidx.compose.ui.geometry.Offset(width * 0.06f, height / 2f)); up()
        }
        compose.onNodeWithTag("seed_hex_field").assertTextContains("#00FFFF")
        compose.onNodeWithText("Use colour").performScrollTo().performClick()
        assertEquals("#00FFFF", picked)
    }

    /** Grey has no hue of its own, so turning the ring must still do something once it is coloured. */
    @Test
    fun draggingTheSquareTakesGreyToAColour() {
        openPicker("#808080")
        compose.onNodeWithTag("seed_wheel").performScrollTo().performTouchInput {
            down(androidx.compose.ui.geometry.Offset(width * 0.70f, height * 0.32f)); up()
        }
        compose.onNodeWithText("Use colour").performScrollTo().performClick()
        assertNotEquals("#808080", picked)
    }

    @Test
    fun paletteTileSelects() {
        var palette: ThemePalette? = null
        compose.setContent {
            MaterialTheme { PaletteStyleTiles(ThemePalette.VIBRANT, "#2BB3A3", isDark = true) { palette = it } }
        }
        compose.onNodeWithTag("palette_VIBRANT").assertIsSelected()
        compose.onNodeWithTag("palette_EXPRESSIVE").performClick()
        assertEquals(ThemePalette.EXPRESSIVE, palette)
    }

    @Test
    fun contrastSliderReportsRange() {
        var contrast = 0f
        compose.setContent { MaterialTheme { ContrastSlider(contrast) { contrast = it } } }
        fun setTo(value: Float) = compose.onNodeWithTag("contrast_slider")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(value) }
        setTo(1f)
        compose.runOnIdle { assertEquals(1f, contrast, 0f) }
        setTo(-1f)
        compose.runOnIdle { assertEquals(-1f, contrast, 0f) }
        setTo(0.03f) // Close to the middle lands on the default exactly.
        compose.runOnIdle { assertEquals(0f, contrast, 0f) }
    }
}
