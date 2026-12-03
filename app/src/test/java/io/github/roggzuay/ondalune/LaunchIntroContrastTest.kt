package io.github.roggzuay.ondalune

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import io.github.roggzuay.ondalune.ui.components.LauncherIconGeometry
import io.github.roggzuay.ondalune.ui.screens.launchRing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The launch rings are the icon's own grooves set moving: they must start exactly on them, stay
 * visible on the launch canvas while they travel, and leave nothing behind.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LaunchIntroContrastTest {
    private val background = Color(LauncherIconGeometry.BACKGROUND)
    private val glyph = Color(LauncherIconGeometry.GLYPH)

    @Test fun `the first frame's rings are the icon's grooves`() {
        val inner = launchRing(0, 0f, travel = 40f)
        val outer = launchRing(1, 0f, travel = 40f)
        assertEquals(LauncherIconGeometry.INNER_GROOVE_RADIUS, inner.radius)
        assertEquals(LauncherIconGeometry.OUTER_GROOVE_RADIUS, outer.radius)
        listOf(inner, outer).forEach {
            assertEquals(LauncherIconGeometry.GROOVE_STROKE, it.stroke)
            assertEquals(LauncherIconGeometry.GROOVE_ALPHA, it.alpha, 1e-6f)
        }
    }

    @Test fun `the rings expand outward and keep their spacing`() {
        var last = 0f
        for (step in 0..10) {
            val inner = launchRing(0, step / 10f, travel = 40f)
            val outer = launchRing(1, step / 10f, travel = 40f)
            assertTrue(inner.radius >= last)
            assertTrue(outer.radius > inner.radius)
            last = inner.radius
        }
        assertEquals(LauncherIconGeometry.INNER_GROOVE_RADIUS + 40f, launchRing(0, 1f, 40f).radius)
    }

    @Test fun `the rings fade to nothing, once`() {
        assertEquals(0f, launchRing(0, 1f, 40f).alpha)
        assertEquals(0f, launchRing(1, 1f, 40f).alpha)
        // Past the end (an overshooting easing) they stay gone instead of coming back.
        assertEquals(0f, launchRing(0, 1.3f, 40f).alpha)
        assertEquals(LauncherIconGeometry.GROOVE_ALPHA, launchRing(0, -0.2f, 40f).alpha, 1e-6f)
    }

    @Test fun `the moving rings are visible on the launch canvas`() {
        // At their brightest the rings stand out more than the still grooves do.
        val peak = (0..20).map { launchRing(0, it / 20f, 40f).alpha }.max()
        assertTrue(peak > LauncherIconGeometry.GROOVE_ALPHA)
        val ring = glyph.copy(alpha = peak).compositeOver(background)
        val contrast = (ring.luminance() + 0.05f) / (background.luminance() + 0.05f)
        assertTrue("rings vanish on the launch canvas ($contrast)", contrast >= 1.5f)
    }
}
