package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.lyrics.LyricsIndex
import io.github.roggzuay.ondalune.data.lyrics.LyricsStore
import io.github.roggzuay.ondalune.data.lyrics.ServerLyricsIndexer
import io.github.roggzuay.ondalune.data.lyrics.lyricSearchResults
import io.github.roggzuay.ondalune.data.model.LyricLine
import io.github.roggzuay.ondalune.data.model.LyricsAvailability
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The whole chain for a song nobody has played: the server is asked, the lyrics are saved, and the
 * search index finds the song by a line of its words.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(ExperimentalCoroutinesApi::class)
class ServerLyricsIndexIntegrationTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var store: LyricsStore

    @Before fun emptyTheStore() {
        File(app.filesDir, "lyrics").deleteRecursively()
        store = LyricsStore(app)
    }

    private val unplayed = SubsonicTrack(
        id = "never-played", serverId = 7, title = "Chrominance Drift", artist = "Klangwerk",
        artistId = "a", album = "Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC"
    )

    private val fromServer = TrackLyricsResult(
        availability = LyricsAvailability.SYNCED,
        syncedLines = listOf(
            LyricLine(0, "Neon geometry folding across the glass horizon"),
            LyricLine(4_000, "We carry on past the harbour light")
        )
    )

    @Test fun `a song nobody played is found by its words after the pass`() = runTest {
        val songs = listOf(unplayed)
        assertEquals(0, LyricsIndex(store).apply { rebuild(songs) }.size)

        ServerLyricsIndexer.run(songs, store, pause = {}) { fromServer }

        val index = LyricsIndex(store).apply { rebuild(songs) }
        assertEquals(1, index.size)
        val hit = index.search(songs, "neon geometry").single()
        assertEquals("never-played", hit.track.id)
        assertEquals("Neon geometry folding across the glass horizon", hit.line)
        // Timestamps are not words: the search must not match them.
        assertTrue(index.search(songs, "4000").isEmpty())
    }

    @Test fun `an open search picks the new lyrics up without being retyped`() = runTest {
        val songs = listOf(unplayed)
        val query = MutableStateFlow("harbour light")
        val seen = mutableListOf<List<String>>()
        val watcher = launch {
            lyricSearchResults(
                tracks = MutableStateFlow(songs),
                query = query,
                store = store,
                dispatcher = kotlinx.coroutines.Dispatchers.Unconfined
            ).collect { hits -> seen += hits.map { it.line } }
        }
        advanceUntilIdle()
        // Nothing is saved yet, so the search has settled on no results.
        assertTrue(seen.isNotEmpty() && seen.all { it.isEmpty() })
        val settled = seen.size

        ServerLyricsIndexer.run(songs, store, pause = {}) { fromServer }
        advanceUntilIdle()

        assertEquals(listOf("We carry on past the harbour light"), seen.last())
        // Exactly one further emission: saved lyrics must not blank an open search on the way.
        assertEquals(settled + 1, seen.size)
        watcher.cancel()
    }
}
