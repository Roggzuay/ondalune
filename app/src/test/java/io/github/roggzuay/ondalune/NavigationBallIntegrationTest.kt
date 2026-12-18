package io.github.roggzuay.ondalune

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.DockStyle
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.ui.components.ExpressiveNavItem
import io.github.roggzuay.ondalune.ui.components.ExpressiveNavigationDock
import io.github.roggzuay.ondalune.ui.components.NavigationBallBar
import io.github.roggzuay.ondalune.ui.components.NavigationBallState
import io.github.roggzuay.ondalune.ui.components.ballTurns
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

/** The Ball bar: at rest in its corner beside the mini player, and rolled out into every tab. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-mdpi")
class NavigationBallIntegrationTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val ball = NavigationBallState()
    private val tabs = listOf("home", "library", "favourites", "playlists", "artists")
    private var selected by mutableStateOf("home")
    private var chosen = 0

    private fun open(reduced: Boolean = false, player: Boolean = true) = compose.setContent {
        CompositionLocalProvider(LocalReducedMotion provides reduced, LocalDensity provides Density(1f)) {
            MaterialTheme {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    NavigationBallBar(ball, { if (player) Box(Modifier.padding(horizontal = 12.dp).fillMaxWidth().height(64.dp).testTag("player")) }) {
                        ExpressiveNavigationDock(
                            tabs.map { ExpressiveNavItem(it, it, if (it == "home") Icons.Filled.Home else Icons.Filled.Favorite, Icons.Filled.Home, "tab_$it") },
                            selected, DockStyle.BALL, { selected = it; chosen++ }, navigationLayout = NavigationLayout(tabs), ballState = ball
                        )
                    }
                }
            }
        }
    }
    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    /** Frames passed by hand, with what each one posts. */
    private fun frames(n: Int) = repeat(n) { compose.mainClock.advanceTimeByFrame(); ShadowLooper.idleMainLooper() }
    /** What a finger, a test or TalkBack can reach; tabs kept ready out of sight are not. */
    private fun count(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes(false).size

    @Test fun atRestItIsOneBallInTheRightCornerBesideThePlayer() {
        open()
        val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val at = bounds("navigation_ball")
        assertTrue(at.width in 48f..60f && at.height in 48f..60f)
        assertTrue(screen.right - at.right in 4f..20f && screen.bottom - at.bottom in 4f..24f)
        val player = bounds("player")
        assertTrue(player.right <= at.left)
        assertEquals(player.center.y, at.center.y, 2f)
        for (tab in tabs) assertEquals(tab, 0, count("tab_$tab"))
        compose.onNodeWithTag("navigation_ball").assertContentDescriptionEquals("Navigation, on home")
    }

    @Test fun itsTabsAreReadyBeforeTheTapButOutOfReachUntilIt() {
        open()
        compose.mainClock.advanceTimeBy(3000); compose.waitForIdle()
        for (tab in tabs) assertEquals(tab, 0, count("tab_$tab"))
        compose.onNodeWithTag("navigation_ball").performClick(); compose.waitForIdle()
        for (tab in tabs) assertEquals(tab, 1, count("tab_$tab"))
        val library = bounds("tab_library").center
        compose.onNodeWithTag("tab_playlists").performClick(); compose.waitForIdle()
        for (tab in tabs) assertEquals(tab, 0, count("tab_$tab"))
        // Where a tab stood is the page again.
        compose.onRoot().performTouchInput { click(library) }; compose.waitForIdle()
        assertEquals("playlists", selected)
        assertEquals(1, chosen)
        assertFalse(ball.open)
    }

    @Test fun aTapRollsItOutAndATabRollsItUpAgain() {
        open()
        compose.onNodeWithTag("navigation_ball").performClick()
        compose.waitForIdle()
        assertTrue(ball.open)
        val slots = tabs.map { bounds("tab_$it") }
        slots.zipWithNext().forEach { (a, b) -> assertTrue(a.center.x < b.center.x) }
        slots.forEach { assertTrue("$it", it.width >= 48f && it.height >= 48f) }
        assertTrue("the player steps up", bounds("player").bottom <= slots[0].top + 4f && bounds("player").width >= 375f)
        compose.onNodeWithTag("tab_playlists").performClick()
        compose.waitForIdle()
        assertEquals("playlists", selected)
        assertEquals(1, chosen)
        assertFalse(ball.open)
        assertEquals(0, count("tab_home"))
        compose.onNodeWithTag("navigation_ball").assertIsDisplayed().assertContentDescriptionEquals("Navigation, on playlists")
    }

    @Test fun backOnlyRollsItUp() {
        open()
        compose.onNodeWithTag("navigation_ball").performClick(); compose.waitForIdle()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertFalse(ball.open)
        assertFalse(compose.activity.isFinishing)
        assertEquals(0, chosen)
        assertEquals("home", selected)
    }

    @Test fun theBarGrowsToTheLeftFromWhereTheBallWas() {
        open(player = false)
        val rest = bounds("navigation_ball")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("navigation_ball").performClick()
        var last = 1f
        repeat(8) {
            frames(2)
            val seen = ball.roll.value
            assertTrue(seen >= 0f)
            last = seen
        }
        assertTrue("part of the way: $last", last > 0.05f && ball.roll.isRunning)
        frames(160)
        assertEquals(1f, ball.roll.value, 0.001f)
        assertEquals(rest.right, bounds("tab_artists").right, 16f)
        assertTrue(bounds("tab_home").left < 40f)
    }

    @Test fun reducedMotionOpensItAtOnce() {
        open(reduced = true)
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("navigation_ball").performClick()
        frames(4)
        assertEquals(1f, ball.roll.value, 0f)
        assertEquals(1, count("tab_artists"))
    }

    @Test fun aQuickSecondTapNeverLeavesItHalfOpen() {
        open()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("navigation_ball").performClick()
        frames(8)
        assertTrue("on its way: ${ball.roll.value}", ball.roll.value > 0.05f && ball.roll.isRunning)
        compose.runOnIdle { ball.open = false }
        frames(190)
        assertEquals(0f, ball.roll.value, 0.001f)
        compose.mainClock.autoAdvance = true
        compose.onNodeWithTag("navigation_ball").performClick(); compose.waitForIdle()
        assertEquals(1, count("tab_library"))
    }

    @Test fun theBallTurnsAWholeNumberOfTimes() {
        assertEquals(0, ballTurns(0f, 56f))
        assertEquals(0, ballTurns(100f, 0f))
        assertEquals(1, ballTurns(20f, 56f))
        assertEquals(2, ballTurns(320f, 56f))
        assertEquals(4, ballTurns(700f, 56f))
    }
}
