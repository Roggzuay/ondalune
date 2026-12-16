package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.DockStyle
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.ui.components.ExpressiveNavItem
import io.github.roggzuay.ondalune.ui.components.ExpressiveNavigationDock
import io.github.roggzuay.ondalune.ui.screens.appearance.NavigationLayoutEditor
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NavigationPlacementIntegrationTest {
    @get:Rule val compose = createComposeRule()
    private var layout by mutableStateOf(NavigationLayout.Default)
    private var style by mutableStateOf(DockStyle.STATIC)
    private var selected by mutableStateOf("home")
    private val saved = mutableListOf<NavigationLayout>()
    private var width by mutableStateOf<Int?>(null)
    private fun items() = layout.ids.map { ExpressiveNavItem(it, it, Icons.Filled.Home, Icons.Filled.Home, "test_nav_$it") }

    private fun open(rtl: Boolean = false) {
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                LocalDensity provides Density(1f, if (rtl) 2f else 1f)) {
                MaterialTheme {
                    Column((width?.let { Modifier.width(it.dp) } ?: Modifier).verticalScroll(rememberScrollState())) {
                        NavigationLayoutEditor(layout) { saved += it; layout = it }
                        ExpressiveNavigationDock(items(), selected, style, { selected = it },
                            modifier = Modifier.testTag("test_dock"), navigationLayout = layout)
                    }
                }
            }
        }
    }

    /** The Ball bar shows its icons once it is tapped, and rolls up again after each choice. */
    private fun rollOut(dockStyle: DockStyle) {
        if (dockStyle != DockStyle.BALL || compose.onAllNodesWithTag("test_nav_home").fetchSemanticsNodes(false).isNotEmpty()) return
        compose.onNodeWithTag("navigation_ball").performClick()
        compose.waitForIdle()
    }

    private fun bounds(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    /** Drags an icon in the editor until its centre is over place [index]. */
    private fun drag(id: String, index: Int) {
        val preview = bounds("nav_layout_preview")
        val from = bounds("nav_position_$id").center - preview.topLeft
        val cell = preview.width / layout.ids.size
        compose.onNodeWithTag("nav_layout_preview").performTouchInput { swipe(from, Offset((index + .5f) * cell, from.y), 800) }
        compose.waitForIdle()
    }

    @Test fun draggingIconsPutsHomeInTheMiddleOfEveryBarStyle() {
        open()
        drag("home", 2)
        assertEquals(listOf("library", "favourites", "home", "playlists", "artists"), layout.ids)
        drag("favourites", 0)
        drag("playlists", 4)
        assertEquals(listOf("favourites", "library", "home", "artists", "playlists"), layout.ids)
        assertEquals(3, saved.size)
        for (dockStyle in DockStyle.entries) {
            compose.runOnIdle { style = dockStyle }
            compose.waitForIdle()
            rollOut(dockStyle)
            val dock = bounds("test_dock")
            val slots = layout.ids.map { bounds("test_nav_$it") }
            assertEquals("$dockStyle", dock.center.x, slots[2].center.x, 1f)
            slots.zipWithNext().forEach { (a, b) -> assertTrue(a.center.x < b.center.x) }
            slots.forEach { assertEquals("$dockStyle", slots[0].width, it.width, 1.01f) }
            for (id in layout.ids) {
                rollOut(dockStyle)
                compose.onNodeWithTag("test_nav_$id").performClick()
                assertEquals(id, selected)
            }
        }
    }

    @Test fun droppingAnIconBackWhereItWasSavesNothing() {
        open()
        val preview = bounds("nav_layout_preview")
        val at = bounds("nav_position_library").center - preview.topLeft
        compose.onNodeWithTag("nav_layout_preview").performTouchInput {
            down(at); repeat(6) { moveBy(Offset(30f, 0f)) }; repeat(6) { moveBy(Offset(-30f, 0f)) }; up()
        }
        compose.waitForIdle()
        assertEquals(NavigationLayout.Default, layout)
        assertTrue(saved.isEmpty())
    }

    @Test fun cancellingADragRestoresTheSavedOrderWithoutWriting() {
        open()
        compose.onNodeWithTag("nav_position_artists").performTouchInput {
            down(center); moveBy(Offset(-140f, 0f)); cancel()
        }
        compose.waitForIdle()
        assertEquals(NavigationLayout.Default, layout)
        assertTrue(saved.isEmpty())
    }

    @Test fun buttonsMoveTheSelectedIconOneStepAndStopAtTheEnds() {
        open()
        compose.onNodeWithTag("nav_move_left").assertIsNotEnabled()
        compose.onNodeWithTag("nav_move_right").performClick()
        compose.onNodeWithTag("nav_move_right").performClick()
        assertEquals(listOf("library", "favourites", "home", "playlists", "artists"), layout.ids)
        compose.onNodeWithTag("nav_position_artists").performClick()
        compose.onNodeWithTag("nav_move_right").assertIsNotEnabled()
        compose.onNodeWithTag("nav_move_left").performClick()
        assertEquals(listOf("library", "favourites", "home", "artists", "playlists"), layout.ids)
        compose.onNodeWithTag("nav_positions_reset").performClick()
        assertEquals(NavigationLayout.Default, layout)
    }

    @Test fun screenReadersGetTheSameMoves() {
        open()
        fun actions() = compose.onNodeWithTag("nav_position_artists").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("Move left", "Take off the bar"), actions().map { it.label })
        compose.runOnIdle { actions().first().action() }
        compose.waitForIdle()
        assertEquals(listOf("home", "library", "favourites", "artists", "playlists"), layout.ids)
        compose.runOnIdle { actions().first { it.label == "Take off the bar" }.action() }
        compose.waitForIdle()
        assertFalse("artists" in layout.ids)
    }

    @Test fun iconsCanBeTakenOffAndPutOnWithinTheLimits() {
        open()
        compose.onNodeWithTag("nav_remove").assertDoesNotExist() // Home always stays.
        compose.onNodeWithTag("nav_add_search").performClick()
        assertEquals("search", layout.ids.last())
        compose.onNodeWithTag("test_nav_search").assertExists()
        compose.onNodeWithTag("nav_add_settings").assertIsNotEnabled()
        compose.onNodeWithTag("nav_position_favourites").performClick()
        compose.onNodeWithTag("nav_remove").performClick()
        assertFalse("favourites" in layout.ids)
        compose.onNodeWithTag("nav_add_favourites").assertIsEnabled()
        compose.onNodeWithTag("test_nav_favourites").assertDoesNotExist()
    }

    @Test fun sixIconsStayEasyToHitOnANarrowPhone() {
        layout = NavigationLayout.Default.with("settings")
        width = 320
        open()
        for (dockStyle in DockStyle.entries) {
            compose.runOnIdle { style = dockStyle }
            compose.waitForIdle()
            rollOut(dockStyle)
            for (id in layout.ids) assertTrue("$dockStyle $id ${bounds("test_nav_$id").width}", bounds("test_nav_$id").width >= 48f)
        }
    }

    @Test fun holdingAndSlidingOpensTheIconUnderTheFinger() {
        layout = NavigationLayout(listOf("favourites", "library", "home", "artists", "playlists"))
        open()
        val dock = bounds("test_dock")
        compose.onNodeWithTag("test_dock").performTouchInput {
            down(bounds("test_nav_favourites").center - dock.topLeft); advanceEventTime(700)
            moveTo(bounds("test_nav_playlists").center - dock.topLeft); up()
        }
        compose.waitForIdle()
        assertEquals("playlists", selected)
    }

    @Test fun rtlSlidingLensStaysOverTheHeldIcon() {
        layout = NavigationLayout.Default.moved("artists", 0)
        open(rtl = true)
        val artists = bounds("test_nav_artists")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("test_nav_artists").performTouchInput {
            down(center); advanceEventTime(700); moveBy(Offset(2f, 0f))
        }
        compose.mainClock.advanceTimeBy(400)
        assertEquals(artists.center.x, bounds("navigation_slide_lens").center.x, 4f)
        compose.onNodeWithTag("test_nav_artists").performTouchInput { cancel() }
        compose.mainClock.autoAdvance = true
    }

    @Test fun leftStaysLeftInRtlAndWithLargeText() {
        layout = NavigationLayout.Default.moved("artists", 0)
        open(rtl = true)
        assertTrue(bounds("test_nav_artists").left < bounds("test_nav_home").left)
        assertTrue(bounds("nav_position_artists").left < bounds("nav_position_home").left)
        compose.onNodeWithTag("nav_position_artists").assertHasClickAction()
        drag("artists", 4)
        assertEquals("artists", layout.ids.last())
    }
}
