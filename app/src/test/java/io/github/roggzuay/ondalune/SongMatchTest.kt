package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.recipe.*
import org.junit.Assert.*
import org.junit.Test

class SongMatchTest {
    private val track = SubsonicTrack("song", 1, "Song", "Beyoncé", "artist", "Album", "album", 200, 320, "FLAC")
    private val made = MadeOn("Song", "Beyoncé", durationMs = 200_000)

    @Test fun sameMbidMatchesEvenIfTitlesDiffer() {
        assertTrue(made.copy(musicBrainzId = "abc").matches(track.copy(title = "Different", musicBrainzId = "abc")))
    }
    @Test fun titleArtistAndDurationWithinTwoSecondsMatch() {
        for (duration in listOf(198, 200, 202)) assertTrue(made.matches(track.copy(durationSec = duration)))
    }
    @Test fun durationThreeSecondsOffDoesNotMatch() {
        assertFalse(made.matches(track.copy(durationSec = 203)))
        assertFalse(made.matches(track.copy(artist = "Other")))
        assertFalse(made.matches(track.copy(title = "Other")))
    }
    @Test fun remasterSuffixIsIgnored() {
        for (name in listOf("Song (2011 Remaster)", "Song [Remastered 2024]", "Song - 2024 Remaster")) {
            assertEquals("song", normalizeForMatch(name))
            assertTrue(made.matches(track.copy(title = name)))
        }
        assertEquals("song (live)", normalizeForMatch("Song (Live)"))
    }
    @Test fun diacriticsFoldAndWhitespaceCollapses() {
        assertEquals("beyonce", normalizeForMatch("  BEYONCÉ  "))
        assertEquals("one two", normalizeForMatch("One\t \nTwo"))
        assertTrue(made.matches(track.copy(artist = "beyonce")))
    }
    @Test fun missingMetadataNeverMatchesByEmptyNamesOrZeroDuration() {
        assertFalse(made.copy(title = "", artist = "", durationMs = 0).matches(track.copy(title = "", artist = "", durationSec = 0)))
        assertTrue(made.copy(musicBrainzId = "a").matches(track.copy(musicBrainzId = "b")))
    }
}
