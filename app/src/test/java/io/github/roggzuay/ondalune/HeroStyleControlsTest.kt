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
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import io.github.roggzuay.ondalune.data.model.HeroLayout
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.data.model.HeroVariety
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.ui.screens.LookActions
import io.github.roggzuay.ondalune.ui.screens.hero.HeroStyleControls
import io.github.roggzuay.ondalune.ui.screens.hero.HomeHero
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Choosing the hero's style, in Appearance and from a long press on Home. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class HeroStyleControlsTest {
    @get:Rule val compose = createComposeRule()

    private val before = PlayerCustomizationSettings()
    private var settings by mutableStateOf(before)
    private var plays = 0

    private val look = LookActions(
        setHeroLayout = { settings = settings.copy(heroLayout = it) },
        setHeroShapes = { settings = settings.copy(heroShapes = it) },
        setHeroVariety = { settings = settings.copy(heroVariety = it) },
        setHeroLast = { settings = settings.copy(heroLast = it) }
    )

    private fun controls() = compose.setContent {
        MaterialTheme {
            Column(Modifier.verticalScroll(rememberScrollState())) { HeroStyleControls(settings, mixOf(8), look) }
        }
    }

    private fun home() = compose.setContent {
        MaterialTheme {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                HomeHero(
                    settings, look, mixOf(8),
                    onPlay = { plays++; null }, onNewMix = {}, onMakeAMix = {}, onOpenPlayer = {}
                )
            }
        }
    }

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.waitForIdle()
    }

    @Test
    fun layoutTileSelects() {
        controls()
        tap("hero_layout_BLOOM")
        assertEquals(before.copy(heroLayout = HeroLayout.BLOOM), settings)
        compose.onNodeWithTag("hero_layout_BLOOM").assertIsSelected()
    }

    @Test
    fun shapeChipSelects() {
        controls()
        tap("hero_shapes_PIXEL")
        assertEquals(before.copy(heroShapes = HeroShapeSet.PIXEL), settings)
    }

    @Test
    fun varietySwitchSetsEachMixAndSavesNoDeal() {
        controls()
        tap("toggle_hero_each_mix")
        assertEquals(HeroVariety.EACH_MIX, settings.heroVariety)
        assertNull(settings.heroLast)
        tap("toggle_hero_each_mix")
        assertEquals(before, settings)
    }

    /** With a style per mix on, a choice must show: it holds, and keeps the half that wasn't touched. */
    @Test
    fun choosingWhileEachMixPinsWhatIsShown() {
        settings = before.copy(heroVariety = HeroVariety.EACH_MIX, heroLast = null)
        controls()
        tap("hero_layout_STACK")
        val shapes = settings.heroShapes
        assertEquals(HeroVariety.FIXED, settings.heroVariety)
        assertEquals(HeroLayout.STACK, settings.heroLayout)
        compose.onNodeWithTag("hero_shapes_${shapes.name}").performScrollTo().assertIsSelected()
    }

    @Test
    fun longPressOpensHeroStyleSheet() {
        home()
        compose.onNodeWithTag("hero_piece_0").performTouchInput { longClick() }
        compose.onNodeWithText("Hero style").assertIsDisplayed()
        assertEquals(0, plays)
    }

    @Test
    fun longPressOnPlayButtonAlsoOpensSheetAndItsPreviewNeverPlays() {
        home()
        compose.onNodeWithTag("home_your_mix_play").performTouchInput { longClick() }
        compose.onNodeWithText("Hero style").assertIsDisplayed()
        compose.onNodeWithTag("preview_hero_piece_0").performClick()
        compose.onNodeWithTag("preview_your_mix_play").performClick()
        compose.waitForIdle()
        assertEquals(0, plays)
    }
}
