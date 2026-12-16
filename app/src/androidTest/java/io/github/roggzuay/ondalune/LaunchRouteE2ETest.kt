package io.github.roggzuay.ondalune

import android.content.Intent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.theme.isSystemReducedMotionEnabled
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Opening Ondalune from a notification or widget goes straight to the app, with no intro in
 * between; from the app icon the intro plays once and gets out of the way by itself.
 */
@RunWith(AndroidJUnit4::class)
class LaunchRouteE2ETest {
    /** Generous for a slow CI emulator clearing its splash; nothing asserted after start depends on it. */
    private val AppStartMs = 60_000L
    private val Intro = "ondalune_launch_intro_overlay"

    @get:Rule val compose = createEmptyComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before fun allowNotifications() {
        // These tests exercise app routing, with no system permission dialog covering the UI.
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /**
     * Every value the intro's on-screen flag takes while [block] runs. Watched from outside the UI
     * because Compose's test clock waits for running animations to end before any check, so the
     * overlay itself can't be caught on screen.
     */
    private fun introStates(onStart: () -> Unit = {}, block: () -> Unit): List<Boolean> {
        val seen = java.util.Collections.synchronizedList(mutableListOf<Boolean>())
        val watch = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            OndaluneLaunchIntroTracker.playing.collect {
                seen += it
                if (it) onStart()
            }
        }
        try { block() } finally { watch.cancel() }
        return seen.toList()
    }

    private fun waitForApp() = compose.waitUntil(AppStartMs) {
        compose.onAllNodes(androidx.compose.ui.test.isRoot()).fetchSemanticsNodes(false).isNotEmpty()
    }

    @Test fun aNotificationTapOpensTheAppWithNoIntro() {
        OndaluneLaunchIntroTracker.resetForTesting()
        // What the player notification and widget send: MainActivity, no action.
        val tap = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val states = introStates {
            ActivityScenario.launch<MainActivity>(tap).use {
                waitForApp()
                // Longer than the intro would take.
                Thread.sleep(2_500L)
                compose.waitForIdle()
                assertTrue(compose.onAllNodesWithTag(Intro).fetchSemanticsNodes(false).isEmpty())
            }
        }
        assertFalse("the intro covered a notification tap: $states", true in states)
        assertTrue(OndaluneLaunchIntroTracker.straightToDestination.value)
    }

    @Test fun theAppIconPlaysTheIntroOnceAndItEndsByItself() {
        assumeFalse("the intro is off under reduced motion", isSystemReducedMotionEnabled(context))
        OndaluneLaunchIntroTracker.resetForTesting()
        val icon = Intent.makeMainActivity(android.content.ComponentName(context, MainActivity::class.java))
        val reveals = java.util.Collections.synchronizedList(mutableListOf<Float>())
        val revealWatch = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Default).launch {
            androidx.compose.runtime.snapshotFlow { OndaluneLaunchIntroTracker.homeReveal }.collect { reveals += it }
        }
        val states = try { introStates {
            ActivityScenario.launch<MainActivity>(icon).use {
                waitForApp()
                compose.waitUntil(10_000L) { !OndaluneLaunchIntroTracker.playing.value }
                compose.waitForIdle()
                assertTrue(compose.onAllNodesWithTag(Intro).fetchSemanticsNodes(false).isEmpty())
                // Back to the same activity: it does not play again.
                it.recreate()
                waitForApp()
                assertFalse(OndaluneLaunchIntroTracker.playing.value)
            }
        } } finally { revealWatch.cancel() }
        assertEquals("played exactly once: $states", 1, states.count { it })
        assertTrue("Home waits behind the splash: $reveals", reveals.any { it == 0f })
        assertTrue("Home arrives while the intro leaves: $reveals", reveals.any { it > 0f && it < 1f })
        assertEquals(1f, OndaluneLaunchIntroTracker.homeReveal)
        assertFalse(OndaluneLaunchIntroTracker.straightToDestination.value)
    }

    @Test fun aNotificationTappedDuringTheIntroEndsIt() {
        assumeFalse("the intro is off under reduced motion", isSystemReducedMotionEnabled(context))
        OndaluneLaunchIntroTracker.resetForTesting()
        val icon = Intent.makeMainActivity(android.content.ComponentName(context, MainActivity::class.java))
        val tap = Intent(context, MainActivity::class.java).addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        )
        val states = introStates(onStart = { context.startActivity(tap) }) {
            ActivityScenario.launch<MainActivity>(icon).use { scenario ->
                try {
                    waitForApp()
                    compose.waitUntil(10_000L) { OndaluneLaunchIntroTracker.straightToDestination.value }
                    compose.waitForIdle()
                    assertTrue(compose.onAllNodesWithTag(Intro).fetchSemanticsNodes(false).isEmpty())
                    scenario.onActivity { assertEquals(null, it.intent.action) }
                } finally {
                    // ActivityScenario matches lifecycle events to the original intent. Restore
                    // its bookkeeping only after checking the real notification replaced it.
                    scenario.onActivity { it.intent = icon }
                }
            }
        }
        assertTrue("the intro never started: $states", true in states)
        assertFalse(OndaluneLaunchIntroTracker.playing.value)
    }
}
