package io.github.roggzuay.ondalune

import androidx.compose.ui.geometry.Offset
import io.github.roggzuay.ondalune.data.model.RepeatMode
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.components.OrbitBallCount
import io.github.roggzuay.ondalune.ui.components.movedUpOne
import io.github.roggzuay.ondalune.ui.components.orbitBallPlace
import io.github.roggzuay.ondalune.ui.components.orbitBallRadius
import io.github.roggzuay.ondalune.ui.components.upcomingTracks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrbitBallsTest {
    private fun song(id: String) = SubsonicTrack(id, 1, id, "A", "a", "B", "b", 10, 320, "MP3")
    private val queue = "abcde".map { song(it.toString()) }
    private fun next(current: String, repeat: RepeatMode, from: List<SubsonicTrack> = queue) =
        upcomingTracks(from, song(current), repeat).joinToString("") { it.id }

    @Test fun theBallsAreTheNextThreeSongsInOrder() {
        assertEquals("bcd", next("a", RepeatMode.OFF))
        assertEquals("cde", next("b", RepeatMode.ALL))
    }

    @Test fun theEndOfTheQueueLeavesPlainBallsUnlessItRepeats() {
        assertEquals("e", next("d", RepeatMode.OFF))
        assertEquals("", next("e", RepeatMode.OFF))
        assertEquals("eab", next("d", RepeatMode.ALL))
        assertEquals("abc", next("e", RepeatMode.ALL))
    }

    @Test fun repeatingOneSongShowsThatSong() = assertEquals("c", next("c", RepeatMode.ONE))

    @Test fun oddQueuesNeverFail() {
        assertEquals("", next("a", RepeatMode.ALL, emptyList()))
        assertEquals("", next("a", RepeatMode.OFF, emptyList()))
        assertEquals("aaa", next("a", RepeatMode.ALL, listOf(song("a"))))
        assertEquals("bab", next("a", RepeatMode.ALL, queue.take(2)))
        // A song that is not in the queue is followed by its start, as the player does it.
        assertEquals("abc", next("z", RepeatMode.OFF))
    }

    @Test fun theBallsMoveUpOnlyWhenTheNextSongBeganPlaying() {
        assertTrue(movedUpOne(listOf("b", "c", "d"), listOf("c", "d", "e")))
        assertTrue(movedUpOne(listOf("d", "e"), listOf("e")))
        assertFalse(movedUpOne(listOf("b", "c", "d"), listOf("b", "c", "d")))
        assertFalse(movedUpOne(listOf("b", "c", "d"), listOf("a", "b", "c")))
        assertFalse(movedUpOne(listOf("b"), emptyList()))
        assertFalse(movedUpOne(emptyList(), listOf("a", "b")))
    }

    @Test fun theCirclingBallsNeverTouchTheMiddleOneAndStayInSight() {
        assertEquals(Offset.Zero, orbitBallPlace(0, 12f))
        assertTrue(orbitBallRadius(0) > orbitBallRadius(1) && orbitBallRadius(1) > orbitBallRadius(2))
        for (i in 1 until OrbitBallCount) for (step in 0..600) {
            val away = orbitBallPlace(i, step * 0.1f).getDistance()
            assertTrue("ball $i at $step: $away", away > orbitBallRadius(0) * 1.08f + orbitBallRadius(i))
            assertTrue(away < 0.75f)
        }
        // The one past the last is a ball that has not grown yet, where the last one is.
        assertEquals(0f, orbitBallRadius(OrbitBallCount), 0f)
        assertEquals(orbitBallPlace(OrbitBallCount - 1, 5f), orbitBallPlace(OrbitBallCount, 5f))
    }
}
