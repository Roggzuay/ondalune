package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.lyrics.lyricSearchResults
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LyricsSearchFlowTest {
    private val song = SubsonicTrack(
        id = "one", serverId = 7, title = "Song", artist = "Artist", artistId = "a",
        album = "Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC",
        syncedLyricsRaw = "morning sunshine"
    )

    @Test fun `library changes replace a populated index`() = runTest {
        val tracks = MutableStateFlow(listOf(song))
        val query = MutableStateFlow("sunshine")
        var hits = emptyList<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            lyricSearchResults(tracks, query, null,
                StandardTestDispatcher(testScheduler)).collect { hits = it.map { hit -> hit.track.id } }
        }
        advanceTimeBy(221); runCurrent()
        assertEquals(listOf("one"), hits)
        tracks.value = listOf(song.copy(id = "two"))
        advanceTimeBy(221); runCurrent()
        assertEquals(listOf("two"), hits)
        tracks.value = emptyList()
        advanceTimeBy(221); runCurrent()
        assertTrue(hits.isEmpty())
    }

    @Test fun `query changes cancel old results and short queries clear immediately`() = runTest {
        val query = MutableStateFlow("sunshine")
        var lines = emptyList<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            lyricSearchResults(MutableStateFlow(listOf(song)), query, null,
                StandardTestDispatcher(testScheduler)).collect { lines = it.map { hit -> hit.line } }
        }
        advanceTimeBy(221); runCurrent()
        assertEquals(listOf("morning sunshine"), lines)
        query.value = "moonlight"
        runCurrent()
        assertTrue(lines.isEmpty())
        advanceTimeBy(100)
        query.value = "morning"
        advanceTimeBy(221); runCurrent()
        assertEquals(listOf("morning sunshine"), lines)
        query.value = ""
        runCurrent()
        assertTrue(lines.isEmpty())
    }

    @Test fun `an initially empty library becomes searchable`() = runTest {
        val tracks = MutableStateFlow(emptyList<SubsonicTrack>())
        var count = -1
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            lyricSearchResults(tracks, MutableStateFlow("sunshine"), null,
                StandardTestDispatcher(testScheduler)).collect { count = it.size }
        }
        advanceTimeBy(221); runCurrent()
        assertEquals(0, count)
        tracks.value = listOf(song)
        advanceTimeBy(221); runCurrent()
        assertEquals(1, count)
    }
}
