package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.screens.YourMixHero
import io.github.roggzuay.ondalune.ui.screens.launchArrival
import io.github.roggzuay.ondalune.ui.screens.LocalLaunchReveal
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class LaunchRevealIntegrationTest {
    @get:Rule val compose = createComposeRule()
    @Before fun reset() = OndaluneLaunchIntroTracker.resetForTesting()
    @After fun cleanup() = OndaluneLaunchIntroTracker.resetForTesting()

    @Test fun standaloneComponentsIgnoreAnotherShellsPendingLaunch() {
        OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(false)
        compose.setContent {
            Box(Modifier.size(100.dp).launchArrival(x = 120.dp).testTag("standalone"))
        }
        val bounds = compose.onNodeWithTag("standalone").getUnclippedBoundsInRoot()
        assertEquals(0f, bounds.left.value, 0.1f)
        assertEquals(100f, bounds.right.value, 0.1f)
    }

    @Test fun arrivalLayerMovesFromItsCornerAndSettlesAtItsLaidOutPosition() {
        OndaluneLaunchIntroTracker.homeReveal = 0f
        compose.setContent {
            CompositionLocalProvider(LocalLaunchReveal provides { OndaluneLaunchIntroTracker.homeReveal }) {
            Box(Modifier.size(300.dp)) {
                Box(Modifier.size(100.dp).launchArrival(x = 120.dp, y = (-80).dp).testTag("arriving"))
            }
            }
        }
        val start = compose.onNodeWithTag("arriving").getUnclippedBoundsInRoot()
        compose.runOnIdle { OndaluneLaunchIntroTracker.homeReveal = 1f }
        val end = compose.onNodeWithTag("arriving").getUnclippedBoundsInRoot()
        assertTrue(start.left > end.left)
        assertTrue(start.top < end.top)
        assertEquals(0f, end.left.value, 0.1f)
        assertEquals(0f, end.top.value, 0.1f)
        assertEquals(100f, end.right.value, 0.1f)
    }

    @Test fun realHomeCoversArriveFromDifferentSidesAndCompletionRestoresTheirGeometry() {
        compose.setContent {
            CompositionLocalProvider(LocalLaunchReveal provides { OndaluneLaunchIntroTracker.homeReveal }) {
            MaterialTheme { YourMixHero(mixOf(8), { null }, {}, {}, {}) }
            }
        }
        val before = (0..1).map { compose.onNodeWithTag("hero_piece_$it").getUnclippedBoundsInRoot() }
        compose.runOnIdle { OndaluneLaunchIntroTracker.homeReveal = 0f }
        val outside = (0..1).map { compose.onNodeWithTag("hero_piece_$it").getUnclippedBoundsInRoot() }
        assertTrue(outside[0].left < before[0].left)
        assertTrue(outside[1].left > before[1].left)
        compose.runOnIdle { OndaluneLaunchIntroTracker.markCompleted() }
        val after = (0..1).map { compose.onNodeWithTag("hero_piece_$it").getUnclippedBoundsInRoot() }
        assertEquals(before, after)
    }
}
