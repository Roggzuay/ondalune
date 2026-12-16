package io.github.roggzuay.ondalune

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.roggzuay.ondalune.data.model.AppColorSource
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.data.model.ThemePalette
import io.github.roggzuay.ondalune.ui.theme.DynamicSurfacePalette
import io.github.roggzuay.ondalune.ui.theme.appSeedHex
import io.github.roggzuay.ondalune.ui.theme.buildOndaluneColorScheme
import io.github.roggzuay.ondalune.ui.theme.rememberSeededScheme
import io.github.roggzuay.ondalune.ui.theme.resolveDynamicSurfacePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Which colour paints the app, and how palette and contrast shape the scheme made from it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ColourPipelineTest {
    @get:Rule val compose = createComposeRule()

    private val context: Context get() = RuntimeEnvironment.getApplication()
    private fun scheme(seed: String?, palette: ThemePalette = ThemePalette.VIBRANT, contrast: Double = 0.0): ColorScheme =
        buildOndaluneColorScheme(context, seed, isDark = true, isAmoled = false, palette = palette, contrast = contrast)

    @Test fun seededPathFollowsPalette() {
        assertNotEquals(scheme("#2BB3A3").primary, scheme("#2BB3A3", ThemePalette.MONOCHROME).primary)
    }

    @Test fun contrastChangesScheme() {
        assertNotEquals(scheme("#2BB3A3").onSurfaceVariant, scheme("#2BB3A3", contrast = 1.0).onSurfaceVariant)
    }

    @Test fun greySeedStillMonochrome() {
        assertEquals(schemeColors(scheme("#808080", ThemePalette.MONOCHROME)), schemeColors(scheme("#808080")))
    }

    @Test @Config(sdk = [31]) fun materialYouPathIgnoresPalette() {
        assertEquals(schemeColors(scheme(null)), schemeColors(scheme(null, ThemePalette.MONOCHROME, 1.0)))
    }

    @Test fun playerSchemeFollowsPaletteChange() {
        var palette by mutableStateOf(ThemePalette.VIBRANT)
        var contrast by mutableStateOf(0f)
        lateinit var shown: ColorScheme
        compose.setContent {
            shown = rememberSeededScheme("#2BB3A3", isDark = true, isAmoled = false, palette = palette, contrast = contrast)
        }
        compose.waitForIdle()
        assertEquals(schemeColors(scheme("#2BB3A3")), schemeColors(shown))
        palette = ThemePalette.MONOCHROME
        compose.waitForIdle()
        assertEquals(schemeColors(scheme("#2BB3A3", ThemePalette.MONOCHROME)), schemeColors(shown))
        contrast = 1f
        compose.waitForIdle()
        assertEquals(schemeColors(scheme("#2BB3A3", ThemePalette.MONOCHROME, 1.0)), schemeColors(shown))
    }

    /** Recorded from 2.3.1, before palette and contrast existed. */
    @Test fun widgetPaletteUnchanged() {
        assertEquals(
            DynamicSurfacePalette(
                primaryArgb = -4915214, accentArgb = -10368513, containerArgb = -16769507, containerHighArgb = -16766165,
                onContainerArgb = -4853522, onSurfaceVariantArgb = -10183268, seedHex = "#B4FFF2", accentHex = "#61C9FF"
            ),
            resolveDynamicSurfacePalette(context, "#2BB3A3")
        )
    }

    private fun from(source: AppColorSource) = PlayerCustomizationSettings(appColorSource = source, colorSeedHex = "#2BB3A3")

    @Test fun customSourceUsesColorSeed() {
        assertEquals("#2BB3A3", appSeedHex(null, null, from(AppColorSource.CUSTOM)))
        assertEquals("#2BB3A3", appSeedHex(null, "#222222", from(AppColorSource.CUSTOM)))
    }

    @Test fun portraitBeatsCustomSeed() {
        AppColorSource.entries.forEach { assertEquals("#111111", appSeedHex("#111111", "#222222", from(it))) }
    }

    @Test fun solidSourceGivesNull() = assertNull(appSeedHex(null, "#222222", from(AppColorSource.SOLID)))

    @Test fun coverSourceUsesCover() = assertEquals("#222222", appSeedHex(null, "#222222", from(AppColorSource.COVER)))
}
