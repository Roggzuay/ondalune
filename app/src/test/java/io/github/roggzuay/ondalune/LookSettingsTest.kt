package io.github.roggzuay.ondalune

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.theme.OndaluneStyle
import io.github.roggzuay.ondalune.ui.theme.styleSpec
import io.github.roggzuay.ondalune.ui.theme.toPaletteStyle
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The look settings: today's look by default, kept across a restart, and safe to read from any prefs. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LookSettingsTest {
    private lateinit var prefs: SharedPreferences

    @Before fun open() {
        prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("look_settings_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
    }

    @Test fun defaultsMatchOndaluneStyle() {
        val s = PlayerCustomizationSettings()
        assertEquals(OndaluneStyle, s.styleSpec())
        assertEquals(OndaluneStyle.artShape, s.artShape)
        assertEquals(OndaluneStyle.rowArtShape, s.rowArtShape)
        assertEquals(OndaluneStyle.cardRows, s.cardRows)
        assertEquals(OndaluneStyle.cardTiles, s.cardTiles)
        assertEquals(OndaluneStyle.nowPlayingRow, s.nowPlayingRow)
        assertEquals(OndaluneStyle.artBorder, s.artBorder)
        assertEquals(OndaluneStyle.monoBadges, s.monoBadges)
        assertEquals(OndaluneStyle.eyebrows, s.eyebrows)
        assertEquals(OndaluneStyle.shelfPlayButtons, s.shelfPlayButtons)
        assertEquals(OndaluneStyle.standardShapes, s.standardShapes)
        assertEquals(ThemePalette.VIBRANT, s.paletteStyle)
        assertEquals(0f, s.contrast)
        assertEquals("#FF6B5B", s.colorSeedHex)
        assertEquals(MotionStyle.EXPRESSIVE, s.motionStyle)
        assertEquals(HeroLayout.SCATTER, s.heroLayout)
        assertEquals(HeroShapeSet.CLASSIC, s.heroShapes)
        assertEquals(HeroVariety.FIXED, s.heroVariety)
    }

    @Test fun everyNewKeyRoundTrips() {
        SettingsStore(prefs).apply {
            setColorSeed("#2BB3A3")
            setPaletteStyle(ThemePalette.FRUIT_SALAD)
            setContrast(0.5f)
            setArtShape(ArtShape.FLOWER)
            setRowArtShape(ArtShape.CIRCLE)
            setArtBorder(false)
            setStandardShapes(true)
            setCardRows(true)
            setCardTiles(false)
            setShelfPlayButtons(true)
            setNowPlayingRow(NowPlayingRow.SOFT)
            setMonoBadges(false)
            setEyebrows(true)
            setMotionStyle(MotionStyle.CALM)
            setHeroLayout(HeroLayout.ORBIT)
            setHeroShapes(HeroShapeSet.PIXEL)
            setHeroVariety(HeroVariety.EACH_MIX)
        }
        val expected = PlayerCustomizationSettings(
            appColorSource = AppColorSource.CUSTOM, colorSeedHex = "#2BB3A3",
            paletteStyle = ThemePalette.FRUIT_SALAD, contrast = 0.5f,
            artShape = ArtShape.FLOWER, rowArtShape = ArtShape.CIRCLE, artBorder = false,
            standardShapes = true, cardRows = true, cardTiles = false, shelfPlayButtons = true,
            nowPlayingRow = NowPlayingRow.SOFT, monoBadges = false, eyebrows = true,
            motionStyle = MotionStyle.CALM, heroLayout = HeroLayout.ORBIT,
            heroShapes = HeroShapeSet.PIXEL, heroVariety = HeroVariety.EACH_MIX
        )
        assertEquals(expected, SettingsStore(prefs).customization.value)
    }

    @Test fun upgradeWithOnlyOldKeysLooksTheSame() {
        prefs.edit().putBoolean("cfg_initialized", true)
            .putString("cfg_theme_mode", "DARK")
            .putString("cfg_corner_preset", "SHARP_STUDIO")
            .putString("cfg_app_color_source", "COVER")
            .putBoolean("cfg_show_remaining_time", true)
            .commit()
        val expected = PlayerCustomizationSettings(
            themeMode = AppThemeMode.DARK, cornerStylePreset = CornerStylePreset.SHARP_STUDIO,
            appColorSource = AppColorSource.COVER, showRemainingTime = true
        )
        val loaded = SettingsStore(prefs).customization.value
        assertEquals(expected, loaded)
        assertEquals(OndaluneStyle, loaded.styleSpec())
    }

    @Test fun unknownStoredNamesFallBackToDefaults() {
        prefs.edit().putBoolean("cfg_initialized", true)
            .putString("cfg_theme_mode", "DARK")
            .putString("cfg_hero_layout", "SPIRAL")
            .putString("cfg_palette_style", "X")
            .putString("cfg_art_shape", "BLOB")
            .putString("cfg_color_seed", "teal")
            .putString("cfg_contrast", "abc")
            .putString("cfg_card_rows", "yes")
            .putInt("cfg_motion_style", 3)
            .commit()
        assertEquals(PlayerCustomizationSettings(themeMode = AppThemeMode.DARK), SettingsStore(prefs).customization.value)
    }

    @Test fun customColourSourceRoundTrips() {
        SettingsStore(prefs).setColorSeed("#2bb3a3")
        val loaded = SettingsStore(prefs).customization.value
        assertEquals(AppColorSource.CUSTOM, loaded.appColorSource)
        assertEquals("#2BB3A3", loaded.colorSeedHex)
    }

    @Test fun aColourThatIsNotHexIsIgnored() {
        val store = SettingsStore(prefs)
        listOf("", "2BB3A3", "#2BB3A", "#2BB3A3FF", "#GGGGGG").forEach(store::setColorSeed)
        assertEquals(PlayerCustomizationSettings(), store.customization.value)
    }

    @Test fun contrastIsCoercedInStore() {
        val store = SettingsStore(prefs)
        store.setContrast(3f)
        assertEquals(1f, store.customization.value.contrast)
        store.setContrast(-3f)
        assertEquals(-1f, store.customization.value.contrast)
        store.setContrast(Float.NaN)
        assertEquals(-1f, store.customization.value.contrast)
    }

    @Test fun paletteMapsOneToOne() {
        assertEquals(9, ThemePalette.entries.map { it.toPaletteStyle() }.toSet().size)
    }
}
