package io.github.roggzuay.ondalune

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.theme.LocalStyleSpec
import io.github.roggzuay.ondalune.ui.theme.OndaluneExpressiveTheme
import io.github.roggzuay.ondalune.ui.theme.OndaluneStyle
import io.github.roggzuay.ondalune.ui.theme.StyleSpec
import io.github.roggzuay.ondalune.ui.theme.appFontFamily
import io.github.roggzuay.ondalune.ui.theme.buildOndaluneColorScheme
import io.github.roggzuay.ondalune.ui.theme.buildShapesForPreset
import io.github.roggzuay.ondalune.ui.theme.styleSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Settings → style → what screens read from the theme. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ThemeEngineIntegrationTest {
    @get:Rule val compose = createComposeRule()

    private fun scheme(seed: String, palette: ThemePalette = ThemePalette.VIBRANT, contrast: Double = 0.0) =
        buildOndaluneColorScheme(RuntimeEnvironment.getApplication(), seed, isDark = true, isAmoled = false, palette = palette, contrast = contrast)

    @Test fun defaultSettingsGiveOndaluneStyle() = assertEquals(OndaluneStyle, PlayerCustomizationSettings().styleSpec())

    @Test fun blackModeIsPureBlack() {
        assertTrue(PlayerCustomizationSettings(themeMode = AppThemeMode.AMOLED).styleSpec().pureBlack)
    }

    @Test fun settingsReachLocalStyleSpec() {
        lateinit var read: StyleSpec
        val settings = PlayerCustomizationSettings(artShape = ArtShape.FLOWER, monoBadges = false)
        compose.setContent { OndaluneExpressiveTheme(spec = settings.styleSpec()) { read = LocalStyleSpec.current } }
        compose.waitForIdle()
        assertEquals(ArtShape.FLOWER, read.artShape)
        assertEquals(false, read.monoBadges)
    }

    @Test fun calmMotionUsesStandardScheme() {
        var style by mutableStateOf(MotionStyle.EXPRESSIVE)
        lateinit var read: FiniteAnimationSpec<Float>
        compose.setContent { OndaluneExpressiveTheme(motionStyle = style) { read = MaterialTheme.motionScheme.defaultSpatialSpec() } }
        compose.waitForIdle()
        assertEquals(MotionScheme.expressive().defaultSpatialSpec<Float>(), read)
        style = MotionStyle.CALM
        compose.waitForIdle()
        assertEquals(MotionScheme.standard().defaultSpatialSpec<Float>(), read)
        assertNotEquals(MotionScheme.expressive().defaultSpatialSpec<Float>(), read)
    }

    @Test fun headerFontAutoFollowsSpec() {
        lateinit var type: Typography
        compose.setContent {
            OndaluneExpressiveTheme(headerFont = AppFont.AUTO, spec = OndaluneStyle.copy(headerFont = AppFont.SYNE)) { type = MaterialTheme.typography }
        }
        compose.waitForIdle()
        assertEquals(appFontFamily(AppFont.SYNE, display = true), type.displayLarge.fontFamily)
    }

    @Test fun themeResolvesTypographyShapesAndScheme() {
        val settings = PlayerCustomizationSettings(
            cornerStylePreset = CornerStylePreset.SHARP_STUDIO, paletteStyle = ThemePalette.EXPRESSIVE, contrast = 0.5f
        )
        lateinit var type: Typography
        lateinit var shapes: Shapes
        lateinit var colors: ColorScheme
        compose.setContent {
            OndaluneExpressiveTheme(
                seedHex = "#2BB3A3", themeMode = AppThemeMode.DARK, cornerStylePreset = settings.cornerStylePreset,
                spec = settings.styleSpec(), palette = settings.paletteStyle, contrast = settings.contrast
            ) {
                type = MaterialTheme.typography
                shapes = MaterialTheme.shapes
                colors = MaterialTheme.colorScheme
            }
        }
        compose.waitForIdle()
        assertEquals(appFontFamily(OndaluneStyle.headerFont, display = true), type.displayLarge.fontFamily)
        assertEquals(appFontFamily(OndaluneStyle.bodyFont, display = false), type.bodyLarge.fontFamily)
        assertEquals(buildShapesForPreset(CornerStylePreset.SHARP_STUDIO), shapes)
        assertEquals(schemeColors(scheme("#2BB3A3", ThemePalette.EXPRESSIVE, 0.5)), schemeColors(colors))
    }

    @Test fun changingTheKeyAndTheColourFadesOnce() {
        var key by mutableStateOf("app|theme:0")
        var seed by mutableStateOf("#2BB3A3")
        lateinit var colors: ColorScheme
        compose.setContent {
            OndaluneExpressiveTheme(transitionKey = key, seedHex = seed, themeMode = AppThemeMode.DARK) { colors = MaterialTheme.colorScheme }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        key = "app|theme:1"
        seed = "#7B61FF"
        // With the clock held, this only delivers the change; it moves no time.
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(100)
        assertNotEquals(schemeColors(scheme("#7B61FF")), schemeColors(colors))
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(schemeColors(scheme("#7B61FF")), schemeColors(colors))
    }

    @Test fun shapeOnlyChangeDoesNotLeaveStaleFadeKey() {
        var key by mutableStateOf("app|theme:0")
        var seed by mutableStateOf("#2BB3A3")
        lateinit var colors: ColorScheme
        compose.setContent {
            OndaluneExpressiveTheme(transitionKey = key, seedHex = seed, themeMode = AppThemeMode.DARK) { colors = MaterialTheme.colorScheme }
        }
        compose.waitForIdle()
        // A theme that changes only shapes: a new key, the same colours.
        key = "app|theme:1"
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        // The next cover must switch at once, not fade on the key left over from the theme.
        seed = "#7B61FF"
        // With the clock held, this only delivers the change; it moves no time.
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(100)
        assertEquals(schemeColors(scheme("#7B61FF")), schemeColors(colors))
    }
}
