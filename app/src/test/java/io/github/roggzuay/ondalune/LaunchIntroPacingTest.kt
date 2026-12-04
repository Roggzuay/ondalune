package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.ui.screens.INTRO_EXIT_MS
import io.github.roggzuay.ondalune.ui.screens.INTRO_HOLD_MS
import io.github.roggzuay.ondalune.ui.screens.INTRO_RINGS_MS
import io.github.roggzuay.ondalune.ui.screens.INTRO_WORD_DELAY_MS
import io.github.roggzuay.ondalune.ui.screens.INTRO_WORD_MS
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.screens.awaitSteadyFrames
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The launch intro was quick and stuttered: its rings started while Home was still being put
 * together, and a library sync started under it.
 */
class LaunchIntroPacingTest {
    @Before fun reset() = OndaluneLaunchIntroTracker.resetForTesting()
    @After fun cleanUp() = OndaluneLaunchIntroTracker.resetForTesting()

    private val ms = 1_000_000L

    /** Frames at [gapsMs] apart; returns how many were drawn before the rings could start. */
    private fun framesBeforeStart(vararg gapsMs: Long): Int = runBlocking {
        var t = 0L
        var i = 0
        awaitSteadyFrames(count = 4) {
            val now = t
            t += gapsMs.getOrElse(i) { 16L } * ms
            i++
            now
        }
        i
    }

    @Test
    fun `even frames start the rings at once`() {
        assertEquals("one frame to start from, four even ones", 5, framesBeforeStart(16, 16, 16, 16))
    }

    @Test
    fun `a stutter starts the count again`() {
        // Two even frames, a 90 ms hitch, then even frames: the four must follow the hitch.
        assertEquals(8, framesBeforeStart(16, 16, 90, 16, 16, 16, 16))
    }

    @Test
    fun `a 120 Hz screen counts as even`() {
        assertEquals(5, framesBeforeStart(8, 8, 8, 8))
    }

    @Test
    fun `half a frame late at 60 Hz still counts, a dropped frame doesn't`() {
        assertEquals(5, framesBeforeStart(25, 25, 25, 25))
        assertEquals(6, framesBeforeStart(34, 16, 16, 16, 16))
    }

    @Test
    fun `the intro takes its time, about 1800 ms rather than the 1100 that felt rushed`() {
        val wordEnds = INTRO_WORD_DELAY_MS + INTRO_WORD_MS
        val total = maxOf(INTRO_RINGS_MS.toLong(), wordEnds) + INTRO_HOLD_MS + INTRO_EXIT_MS
        assertTrue("total $total ms", total in 1_600L..2_000L)
        assertTrue("the name is in before the rings settle", wordEnds < INTRO_RINGS_MS)
    }

    @Test
    fun `launch work waits while the intro plays, and goes once it's over`() {
        assertTrue(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = false))
        assertFalse(OndaluneLaunchIntroTracker.settled.value)
        OndaluneLaunchIntroTracker.markCompleted()
        assertTrue(OndaluneLaunchIntroTracker.settled.value)
    }

    @Test
    fun `with no intro to play, launch work doesn't wait`() {
        assertFalse(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = true))
        assertTrue("reduced motion", OndaluneLaunchIntroTracker.settled.value)

        OndaluneLaunchIntroTracker.resetForTesting()
        OndaluneLaunchIntroTracker.onRoute(LaunchRoute.STRAIGHT)
        assertTrue("opened from a notification", OndaluneLaunchIntroTracker.settled.value)

        OndaluneLaunchIntroTracker.resetForTesting()
        OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = false)
        OndaluneLaunchIntroTracker.markCompleted()
        OndaluneLaunchIntroTracker.settled.value = false
        assertFalse(OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion = false))
        assertTrue("already shown in this process", OndaluneLaunchIntroTracker.settled.value)
    }
}
