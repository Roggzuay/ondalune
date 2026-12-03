package io.github.roggzuay.ondalune

import android.content.Intent
import android.net.Uri
import io.github.roggzuay.ondalune.data.update.UpdateNotifier
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.widget.OndaluneMediaBridge
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Only an open from the app icon plays the intro; anything that asked for a place goes straight there. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LaunchRouteTest {
    @Before fun reset() = OndaluneLaunchIntroTracker.resetForTesting()
    @After fun cleanUp() = OndaluneLaunchIntroTracker.resetForTesting()

    private fun launcher() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    @Test fun `a restored notification task initializes the fresh process route`() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, Intent())
            .create(android.os.Bundle())
        try {
            assertTrue(OndaluneLaunchIntroTracker.straightToDestination.value)
            assertFalse(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = false))
        } finally { controller.destroy() }
    }

    @Test fun `a restored file task initializes the fresh process route`() {
        val open = Intent(Intent.ACTION_VIEW, Uri.parse("content://downloads/song.flac"))
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, open)
            .create(android.os.Bundle())
        try {
            assertTrue(OndaluneLaunchIntroTracker.straightToDestination.value)
            assertFalse(OndaluneLaunchIntroTracker.introPending())
        } finally { controller.destroy() }
    }

    @Test fun `a new destination remains the activity intent for later restoration`() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, launcher()).create()
        val notification = Intent().putExtra(OndaluneMediaBridge.EXTRA_OPEN_LYRICS, true)
        try {
            controller.newIntent(notification)
            assertEquals(notification, controller.get().intent)
            assertTrue(OndaluneLaunchIntroTracker.straightToDestination.value)
        } finally { controller.destroy() }
    }

    @Test fun `the app icon plays the intro`() {
        assertEquals(LaunchRoute.INTRO, launchRouteFor(launcher()))
        @Suppress("DEPRECATION")
        assertEquals(LaunchRoute.INTRO, launchRouteFor(Intent(android.provider.MediaStore.INTENT_ACTION_MUSIC_PLAYER)))
    }

    @Test fun `a song file opened from another app goes straight`() {
        val open = Intent(Intent.ACTION_VIEW, Uri.parse("content://downloads/song.flac"))
        assertEquals(LaunchRoute.STRAIGHT, launchRouteFor(open))
        // Even when a launcher forwards it as MAIN with data, the data wins.
        assertEquals(LaunchRoute.STRAIGHT, launchRouteFor(launcher().setData(Uri.parse("https://example.org/x"))))
    }

    @Test fun `notification and widget taps go straight`() {
        // The player notification and widget: an explicit intent with no action.
        assertEquals(LaunchRoute.STRAIGHT, launchRouteFor(Intent()))
        assertEquals(LaunchRoute.STRAIGHT, launchRouteFor(Intent().putExtra(OndaluneMediaBridge.EXTRA_OPEN_LYRICS, true)))
        assertEquals(LaunchRoute.STRAIGHT, launchRouteFor(Intent().putExtra(UpdateNotifier.EXTRA_SHOW_UPDATE, true)))
        // A lyrics or update tap counts even if it arrives as MAIN.
        assertEquals(LaunchRoute.STRAIGHT, launchRouteFor(launcher().putExtra(UpdateNotifier.EXTRA_SHOW_UPDATE, true)))
    }

    @Test fun `extras that are false do not change the route`() {
        assertEquals(LaunchRoute.INTRO, launchRouteFor(launcher().putExtra(OndaluneMediaBridge.EXTRA_OPEN_LYRICS, false)))
    }

    @Test fun `a straight start never plays the intro in that process`() {
        OndaluneLaunchIntroTracker.onRoute(LaunchRoute.STRAIGHT)
        assertTrue(OndaluneLaunchIntroTracker.straightToDestination.value)
        assertTrue(OndaluneLaunchIntroTracker.splashGone.value)
        assertFalse(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = false))
        assertFalse(OndaluneLaunchIntroTracker.introPending())
        // Back from the app icon later: release pages may show now, but the intro stays done.
        OndaluneLaunchIntroTracker.onRoute(LaunchRoute.INTRO)
        assertFalse(OndaluneLaunchIntroTracker.straightToDestination.value)
        assertFalse(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = false))
    }

    @Test fun `a notification tapped during the intro ends it`() {
        OndaluneLaunchIntroTracker.onRoute(LaunchRoute.INTRO)
        assertTrue(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = false))
        assertTrue(OndaluneLaunchIntroTracker.introPending())
        OndaluneLaunchIntroTracker.onRoute(LaunchRoute.STRAIGHT)
        assertFalse(OndaluneLaunchIntroTracker.playing.value)
    }

    @Test fun `reduced motion leaves nothing for the splash to wait on`() {
        OndaluneLaunchIntroTracker.onRoute(LaunchRoute.INTRO)
        assertFalse(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = true))
        assertFalse(OndaluneLaunchIntroTracker.introPending())
    }

    @Test fun `finishing the intro takes it off screen`() {
        assertTrue(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = false))
        OndaluneLaunchIntroTracker.markCompleted()
        assertFalse(OndaluneLaunchIntroTracker.playing.value)
        assertFalse(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = false))
    }
}
