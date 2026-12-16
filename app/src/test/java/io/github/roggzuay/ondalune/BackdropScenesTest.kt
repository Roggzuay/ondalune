package io.github.roggzuay.ondalune

import androidx.compose.ui.geometry.Offset
import io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle
import io.github.roggzuay.ondalune.ui.components.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class BackdropScenesTest {
    @Test fun comicDotsStayOnThePrintedGrid() {
        assertEquals(Offset(30f, 0f), comicDotCentre(3, 0, 10f))
        assertEquals(Offset(35f, 5f), comicDotCentre(3, 1, 10f))
        assertEquals(Offset.Zero, comicDotCentre(0, 0, 10f))
        assertFalse(PlayerBackgroundAnimationStyle.COMIC.listensToMusic)
        for (t in listOf(0f, 1f, 50f, 3_600f)) for (x in 0..10) for (y in 0..10) {
            assertTrue(comicInk(x / 10f, y / 10f, t) in 0f..1f)
        }
        assertTrue(abs(comicInk(0.4f, 0.7f, 1f) - comicInk(0.4f, 0.7f, 1.016f)) < 0.002f)
    }

    @Test fun glassSurfaceIsContinuousAcrossNeighbouringPoints() {
        val a = FloatArray(2)
        val b = FloatArray(2)
        for (t in listOf(0f, 2.4f, 3_600f)) for (x in 0..20) for (y in 0..20) {
            glassSlope(x / 20f, y / 20f, t, a)
            glassSlope(x / 20f + 0.0001f, y / 20f + 0.0001f, t, b)
            for (i in 0..1) {
                assertTrue(a[i].isFinite())
                assertTrue("joined glass has no seams", abs(a[i] - b[i]) < 0.003f)
            }
        }
    }

    @Test fun seaLayersStayOrderedThroughSilenceAndFullBass() {
        for (t in listOf(0f, 2.4f, 60f, 3_600f)) for (bass in listOf(0f, 1f)) for (x in 0..10) {
            var last = 0f
            for (i in 0 until TideWaves) {
                val edge = tideEdge(i, x / 10f, t, bass)
                assertTrue(edge in 0f..1f && edge > last)
                last = edge
            }
        }
    }

    @Test fun lavaBlobsRemainFiniteAndSlowlyChangePosition() {
        val a = FloatArray(3)
        val b = FloatArray(3)
        for (i in 0 until LavaBlobs) for (t in listOf(0f, 2.4f, 60f, 3_600f)) {
            lavaBlob(i, t, a)
            lavaBlob(i, t + 0.016f, b)
            assertTrue(a.all { it.isFinite() })
            assertTrue(a[0] in -0.1f..1.1f && a[1] in 0f..1.1f && a[2] in 0.1f..0.3f)
            for (j in 0..2) assertTrue(abs(a[j] - b[j]) < 0.002f)
        }
    }

    @Test fun starsTwinkleInPlaceAndElectronsNeverRace() {
        val places = (0 until Stars).map(::starPlace)
        assertEquals(Stars, places.distinct().size)
        assertTrue(places.all { it.x in 0f..1f && it.y in 0f..1f })
        for (i in 0 until Stars) for (t in listOf(0f, 2.4f, 3_600f)) {
            val quiet = starLight(i, t, 0f)
            val loud = starLight(i, t, 1f)
            assertTrue(quiet in 0f..1f && loud in quiet..1f)
        }
        for (i in 0 until OrbitCount) {
            assertTrue(abs(orbitAngle(i, 1f) - orbitAngle(i, 0f)) <= (2 * Math.PI / 11))
            assertTrue(orbitAngle(i, 3_600f).isFinite())
        }
    }

    @Test fun onlyReactiveScenesSampleAudioAndOpaqueScenesSkipCoverWork() {
        assertEquals(setOf("ARTWORK_REACTIVE", "RIPPLE", "TIDE", "ORBITS", "STARDUST"),
            PlayerBackgroundAnimationStyle.entries.filter { it.listensToMusic }.map { it.name }.toSet())
        assertEquals(setOf("COMIC", "TIDE", "LAVA", "ORBITS", "STARDUST"),
            PlayerBackgroundAnimationStyle.entries.filter { it.paintsItsOwnGround }.map { it.name }.toSet())
        assertFalse(PlayerBackgroundAnimationStyle.ARTWORK_GLOW.isDrawnScene)
        assertTrue(PlayerBackgroundAnimationStyle.MESH_SPIN.isDrawnScene)
    }
}
