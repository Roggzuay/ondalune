package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.ui.components.LauncherIconGeometry
import io.github.roggzuay.ondalune.ui.screens.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class LaunchIntroMotionTest {
    @Before fun reset() = OndaluneLaunchIntroTracker.resetForTesting()
    @After fun cleanup() = OndaluneLaunchIntroTracker.resetForTesting()

    @Test fun returningWavesMeetTheirGroovesWithoutJumping() {
        for (index in 0..1) {
            val outward = launchRing(index, IntroOutwardProgress, 40f)
            assertEquals(outward, returningLaunchRing(index, IntroOutwardProgress, 0f, 40f))
            var radius = outward.radius
            for (step in 1..10) {
                val ring = returningLaunchRing(index, IntroOutwardProgress, step / 10f, 40f)
                assertTrue("wave must return", ring.radius <= radius)
                assertTrue("wave remains visible", ring.alpha > 0f)
                radius = ring.radius
            }
            val groove = launchRing(index, 0f, 40f)
            assertEquals(groove, returningLaunchRing(index, IntroOutwardProgress, 1f, 40f))
        }
    }

    @Test fun logoShrinksContinuouslyAndEndpointsClamp() {
        assertEquals(1f, introLogoScale(-1f))
        var last = 1f
        for (step in 0..20) {
            val scale = introLogoScale(step / 20f)
            assertTrue(scale <= last && scale > 0f)
            last = scale
        }
        assertEquals(introLogoScale(1f), introLogoScale(2f))
        assertTrue(last < 0.3f)
    }

    @Test fun arrivalsStartApartBounceThenSettleExactly() {
        for (order in 0..8) {
            assertEquals(0f, homeArrival(0f, order))
            assertEquals(1f, homeArrival(1f, order))
            assertEquals(1f, homeArrival(2f, order))
            val samples = (0..100).map { homeArrival(it / 100f, order) }
            assertTrue(samples.all { it in 0f..1.12f })
            assertTrue("each item settles with a small bounce", samples.max() > 1f)
        }
        assertTrue(homeArrival(0.3f, 0) > homeArrival(0.3f, 8))
        assertEquals(0f, homeArrival(-1f, 0))
    }

    @Test fun coldStartHoldsHomeUntilTheRevealAndCompletionRestoresIt() {
        assertTrue(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(false))
        assertEquals(0f, OndaluneLaunchIntroTracker.homeReveal)
        OndaluneLaunchIntroTracker.homeReveal = 0.5f
        OndaluneLaunchIntroTracker.markCompleted()
        assertEquals(1f, OndaluneLaunchIntroTracker.homeReveal)
        assertTrue(OndaluneLaunchIntroTracker.settled.value)
    }

    @Test fun directRoutesAndReducedMotionRestoreHomeImmediately() {
        OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(false)
        OndaluneLaunchIntroTracker.onRoute(LaunchRoute.STRAIGHT)
        assertEquals(1f, OndaluneLaunchIntroTracker.homeReveal)
        assertFalse(OndaluneLaunchIntroTracker.playing.value)
        OndaluneLaunchIntroTracker.resetForTesting()
        assertFalse(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(true))
        assertEquals(1f, OndaluneLaunchIntroTracker.homeReveal)
    }
}
