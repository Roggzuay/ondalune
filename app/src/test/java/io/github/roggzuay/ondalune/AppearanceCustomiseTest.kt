package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.roggzuay.ondalune.data.model.AppColorSource
import io.github.roggzuay.ondalune.data.model.ArtShape
import io.github.roggzuay.ondalune.data.model.MotionStyle
import io.github.roggzuay.ondalune.data.model.NowPlayingRow
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.ui.screens.AppearanceSettingsContent
import io.github.roggzuay.ondalune.ui.screens.LookActions
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** The Appearance groups that set the look: each control reports its own choice and nothing else. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppearanceCustomiseTest {
    @get:Rule val compose = createComposeRule()

    private val before = PlayerCustomizationSettings()
    private var settings by mutableStateOf(before)

    private fun open(group: String) {
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    AppearanceSettingsContent(
                        settings = settings,
                        onSetThemeMode = {},
                        onSetAppColorSource = { settings = settings.copy(appColorSource = it) },
                        onSetHeaderFont = {},
                        onSetBodyFont = {},
                        onSetHomeSections = {},
                        onResetHomeSections = {},
                        onSetDockStyle = {},
                        onSetHideMiniPlayerOnScroll = {},
                        onSetCornerStylePreset = {},
                        onSetPlayerBackgroundStyle = { settings = settings.copy(playerBackgroundStyle = it) },
                        onSetHapticFeedback = { settings = settings.copy(hapticWobbleButtons = it) },
                        look = LookActions(
                            setColorSeed = { settings = settings.copy(colorSeedHex = it, appColorSource = AppColorSource.CUSTOM) },
                            setPaletteStyle = { settings = settings.copy(paletteStyle = it) },
                            setContrast = { settings = settings.copy(contrast = it) },
                            setArtShape = { settings = settings.copy(artShape = it) },
                            setRowArtShape = { settings = settings.copy(rowArtShape = it) },
                            setArtBorder = { settings = settings.copy(artBorder = it) },
                            setStandardShapes = { settings = settings.copy(standardShapes = it) },
                            setCardRows = { settings = settings.copy(cardRows = it) },
                            setCardTiles = { settings = settings.copy(cardTiles = it) },
                            setShelfPlayButtons = { settings = settings.copy(shelfPlayButtons = it) },
                            setNowPlayingRow = { settings = settings.copy(nowPlayingRow = it) },
                            setMonoBadges = { settings = settings.copy(monoBadges = it) },
                            setEyebrows = { settings = settings.copy(eyebrows = it) },
                            setMotionStyle = { settings = settings.copy(motionStyle = it) }
                        )
                    )
                }
            }
        }
        tap("${group}_header")
    }

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun expect(expected: PlayerCustomizationSettings) = compose.runOnIdle { assertEquals(expected, settings) }

    @Test fun everyPlayerBackgroundChoiceReportsItsSelection() {
        open("group_player_background")
        for (style in io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle.entries) {
            tap("player_background_${style.name}")
            expect(before.copy(playerBackgroundStyle = style))
            compose.onNodeWithTag("player_background_${style.name}").assertIsSelected()
        }
    }

    @Test fun storedGlassChoiceIsSelectedAndReplacedByComic() {
        settings = before.copy(playerBackgroundStyle = io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle.MESH_SPIN)
        open("group_player_background")
        compose.onNodeWithTag("player_background_MESH_SPIN").performScrollTo().assertIsSelected()
        tap("player_background_COMIC")
        compose.onNodeWithTag("player_background_MESH_SPIN").assertIsNotSelected()
        compose.onNodeWithTag("player_background_COMIC").assertIsSelected()
    }

    @Test
    fun coverShapeTileSetsArtShape() {
        open("group_artwork")
        tap("art_FLOWER")
        expect(before.copy(artShape = ArtShape.FLOWER))
        compose.onNodeWithTag("art_FLOWER").assertIsSelected()
    }

    @Test
    fun listShapeTileSetsRowArtShape() {
        open("group_artwork")
        tap("row_art_CIRCLE")
        expect(before.copy(rowArtShape = ArtShape.CIRCLE))
    }

    @Test
    fun outlineSwitchToggles() {
        open("group_artwork")
        tap("toggle_art_border")
        expect(before.copy(artBorder = false))
    }

    @Test
    fun rowsAsCardsToggles() {
        open("group_lists")
        tap("toggle_card_rows")
        expect(before.copy(cardRows = true))
    }

    @Test
    fun tilesAsCardsAndShelfPlayToggle() {
        open("group_lists")
        tap("toggle_card_tiles")
        tap("toggle_shelf_play")
        expect(before.copy(cardTiles = false, shelfPlayButtons = true))
    }

    @Test
    fun nowPlayingRowTileSelects() {
        open("group_lists")
        tap("npr_SOFT")
        expect(before.copy(nowPlayingRow = NowPlayingRow.SOFT))
        compose.onNodeWithTag("npr_SOFT").assertIsSelected()
    }

    @Test
    fun monoBadgesToggles() {
        open("group_fonts")
        tap("toggle_mono_badges")
        tap("toggle_eyebrows")
        expect(before.copy(monoBadges = false, eyebrows = true))
    }

    @Test
    fun standardShapesToggles() {
        open("group_corner_roundness")
        tap("toggle_standard_shapes")
        expect(before.copy(standardShapes = true))
    }

    @Test
    fun calmMotionSelects() {
        open("group_feel")
        tap("motion_CALM")
        expect(before.copy(motionStyle = MotionStyle.CALM))
    }

    /** My colour opens the picker; the colours change only once one is used. */
    @Test
    fun myColourOpensThePicker() {
        open("group_theme")
        compose.onNodeWithText("My colour").performScrollTo().performClick()
        compose.waitForIdle()
        expect(before)
        tap("swatch_#2BB3A3")
        compose.onNodeWithText("Use colour").performScrollTo().performClick()
        compose.waitForIdle()
        expect(before.copy(colorSeedHex = "#2BB3A3", appColorSource = AppColorSource.CUSTOM))
    }

    @Test
    fun paletteAndContrastExplainWhatTheyChange() {
        open("group_theme")
        compose.onNodeWithText(
            "Shapes the colours made from your colour and from covers. Your phone's own colours stay as they are."
        ).assertExists()
        tap("palette_FIDELITY")
        expect(before.copy(paletteStyle = io.github.roggzuay.ondalune.data.model.ThemePalette.FIDELITY))
    }

    @Test
    fun hapticsLivesInAppearanceOnly() {
        open("group_feel")
        tap("toggle_haptics")
        expect(before.copy(hapticWobbleButtons = !before.hapticWobbleButtons))
        // The playback section used to hold it; two switches for one setting is the bug to prevent.
        val playback = File("src/main/java/io/github/roggzuay/ondalune/ui/screens/DiscoverAndServerScreens.kt")
        assertEquals(0, Regex("toggle_haptics").findAll(playback.readText()).count())
    }
}
