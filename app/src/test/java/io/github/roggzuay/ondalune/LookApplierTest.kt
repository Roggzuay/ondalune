package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*
import org.junit.Assert.*
import org.junit.Test

class LookApplierTest {
    private val defaults = PlayerCustomizationSettings()
    private val id = "11111111-1111-4111-8111-111111111111"
    private val partial = Look(id, "Orbit", colors = LookColors(palette = ThemePalette.EXPRESSIVE), hero = LookHero(layout = HeroLayout.ORBIT))
    @Test fun appliesOnlyChosenSections() {
        assertEquals(defaults.copy(heroLayout = HeroLayout.ORBIT), LookApplier.apply(defaults, partial, setOf(LookSection.HERO)))
        assertEquals(defaults, LookApplier.apply(defaults, partial, emptySet()))
    }
    @Test fun absentFieldsKeepSettings() {
        assertEquals(defaults.copy(paletteStyle = ThemePalette.EXPRESSIVE), LookApplier.apply(defaults, partial.copy(hero = null)))
    }
    @Test fun captureAndApplyIdentityPreservesPrivateBehaviour() {
        val settings = defaults.copy(crossfadeSeconds = 8, checkForUpdates = false, motionArtwork = io.github.roggzuay.ondalune.data.motion.MotionArtworkSettings(autoRetrieve = false),
            highRefreshRate120Hz = false, heroLast = "last", appIconVariant = AppIconVariant.entries.last(), widgetThemeMode = WidgetThemeMode.entries.last())
        val capture = LookApplier.capture(defaults.copy(heroLayout = HeroLayout.DUO, navigationLayout = NavigationLayout.Default.moved("artists", 0)), id, "Mine")
        val changed = LookApplier.apply(settings, capture)
        assertEquals(settings.copy(heroLayout = HeroLayout.DUO, navigationLayout = capture.navigation!!.buttons!!), changed)
        assertEquals(LookSection.entries.toSet(), capture.sections)
        assertEquals(capture, LookApplier.capture(changed, id, "Mine"))
    }
    @Test fun homeDefaultClearsListAndExplicitSectionsKeepOrder() {
        val custom = defaults.copy(homeSections = listOf(HomeSection.TOP_ARTISTS))
        assertEquals(emptyList<HomeSection>(), LookApplier.apply(custom, Look(id, "Default", home = LookHome(HomeChoice.Default))).homeSections)
        assertEquals(listOf(HomeSection.TOP_ARTISTS), LookApplier.apply(defaults, LookApplier.capture(custom, id, "Home")).homeSections)
    }
    @Test fun seekBarSetsBothFieldsAndCaptureUsesActualFlag() {
        for (style in SeekBarStyle.entries) {
            val settings = LookApplier.apply(defaults, Look(id, "Seek", player = LookPlayer(seekBar = style)))
            assertEquals(style, settings.seekBarStyle)
            assertEquals(style == SeekBarStyle.SQUIGGLY_WAVE, settings.animatedSquigglyWave)
        }
        assertEquals(SeekBarStyle.CLASSIC_LINEAR, LookApplier.capture(defaults.copy(animatedSquigglyWave = false), id, "Linear").player!!.seekBar)
    }
    @Test fun editedOnlyComparesPresentFields() {
        assertFalse(LookApplier.isEdited(LookApplier.apply(defaults, partial), partial))
        assertTrue(LookApplier.isEdited(defaults, partial))
        assertFalse(LookApplier.isEdited(defaults.copy(heroLast = "other", headerFont = AppFont.MONO), Look(id, "Empty")))
        assertFalse(LookApplier.isEdited(defaults.copy(colorSeedHex = "#aabbcc"), Look(id, "Seed", colors = LookColors(seed = "#AABBCC"))))
    }
}
