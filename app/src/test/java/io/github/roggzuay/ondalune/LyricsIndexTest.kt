package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.lyrics.*
import io.github.roggzuay.ondalune.data.model.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(ExperimentalCoroutinesApi::class)
class LyricsIndexTest {
    private fun song(id: String, raw: String = "", server: Long = 7) = SubsonicTrack(
        id = id, serverId = server, title = "Song $id", artist = "Artist", artistId = "a",
        album = "Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC",
        syncedLyricsRaw = raw
    )

    @Test fun `embedded lyrics exclude timing and return the original line`() {
        val songs = listOf(song("one", "[00:12.34]Don't stop at the café"), song("empty"))
        val index = LyricsIndex(null)
        index.rebuild(songs)
        assertEquals(1, index.size)
        assertEquals("Don't stop at the café", index.search(songs, "dont stop").single().line)
        assertTrue(index.search(songs, "12.34").isEmpty())
        assertTrue(index.search(songs, "absent").isEmpty())
        assertTrue(index.search(songs, "ab").isEmpty())
        assertTrue(io.github.roggzuay.ondalune.ui.viewmodel.LibraryQueries.searchTracks(songs, "12.34").isEmpty())
        assertTrue(io.github.roggzuay.ondalune.ui.viewmodel.LibraryQueries.searchTracks(songs, "dont stop").isEmpty())
    }

    @Test fun `server scoped identities keep lyrics separate`() {
        val songs = listOf(song("one", "morning sunshine", 1), song("one", "evening moonlight", 2))
        val index = LyricsIndex(null)
        index.rebuild(songs)
        assertEquals(2, index.size)
        assertEquals(1L, index.search(songs, "sunshine").single().track.serverId)
        assertEquals(2L, index.search(songs, "moonlight").single().track.serverId)
    }

    @Test fun `rebuilding replaces old lyrics and removes deleted songs`() {
        val index = LyricsIndex(null)
        index.rebuild(listOf(song("one", "old words")))
        val changed = listOf(song("two", "new words"))
        index.rebuild(changed)
        assertTrue(index.search(changed, "old").isEmpty())
        assertEquals("two", index.search(changed, "new").single().track.id)
        index.rebuild(emptyList())
        assertEquals(0, index.size)
    }

    @Test fun `ranking considers matches beyond the first candidate batch`() {
        val songs = (1..8).map { song("$it", "long introduction then sunshine") } + song("best", "sunshine")
        val index = LyricsIndex(null)
        index.rebuild(songs)
        assertEquals("best", index.search(songs, "sunshine", limit = 1).single().track.id)
        assertTrue(index.search(songs, "sunshine", limit = 0).isEmpty())
        assertTrue(index.search(songs, "sunshine", limit = -1).isEmpty())
    }

    @Test fun `cached synced lyrics without plain text are searched`() {
        val store = LyricsStore(ApplicationProvider.getApplicationContext<Application>())
        val track = song("cached")
        store.saveServerCopy(lyricsKey(track.serverId, track.id), TrackLyricsResult(
            availability = LyricsAvailability.SYNCED, syncedLines = listOf(LyricLine(1000, "harbour light"))
        ))
        val index = LyricsIndex(store)
        index.rebuild(listOf(track))
        assertEquals("harbour light", index.search(listOf(track), "harbour").single().line)
    }

    @Test fun `punctuation only lyrics do not count as indexed`() {
        val index = LyricsIndex(null)
        index.rebuild(listOf(song("empty", "!!!")))
        assertEquals(0, index.size)
    }

    @Test fun `chosen lyrics override server lyrics and dismissed overlays do not`() {
        val store = LyricsStore(ApplicationProvider.getApplicationContext<Application>())
        val track = song("chosen", "embedded verse")
        val key = lyricsKey(track.serverId, track.id)
        store.saveServerCopy(key, TrackLyricsResult(plainLyrics = "server verse"))
        val overlay = LyricsOverlay(LyricsOverlay.State.CHOSEN, 1L, LyricsCandidate(
            id = 1, title = "Song", artist = "Artist", album = "Album", durationSec = 200.0,
            instrumental = false, plain = "chosen verse", synced = "", lyricsfile = "", hasWordSync = false
        ))
        store.saveOverlay(key, overlay)
        val index = LyricsIndex(store)
        index.rebuild(listOf(track))
        assertEquals("chosen verse", index.search(listOf(track), "chosen").single().line)
        assertTrue(index.search(listOf(track), "server").isEmpty())
        store.saveOverlay(key, overlay.copy(state = LyricsOverlay.State.DISMISSED))
        index.rebuild(listOf(track))
        assertEquals("server verse", index.search(listOf(track), "server").single().line)
        assertTrue(index.search(listOf(track), "chosen").isEmpty())
    }

    @Test fun `saving identical lyrics for another song refreshes active search`() = runTest {
        val store = LyricsStore(ApplicationProvider.getApplicationContext<Application>())
        val first = song("first-cached")
        val second = song("second-cached")
        val result = TrackLyricsResult(plainLyrics = "harbour light")
        store.saveServerCopy(lyricsKey(first.serverId, first.id), result)
        var ids = emptyList<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            lyricSearchResults(MutableStateFlow(listOf(first, second)), MutableStateFlow("harbour"),
                store, StandardTestDispatcher(testScheduler))
                .collect { ids = it.map { hit -> hit.track.id } }
        }
        advanceTimeBy(221); runCurrent()
        assertEquals(listOf(first.id), ids)
        // A separate store instance is used by the playback controller.
        LyricsStore(ApplicationProvider.getApplicationContext<Application>())
            .saveServerCopy(lyricsKey(second.serverId, second.id), result)
        advanceTimeBy(221); runCurrent()
        assertEquals(listOf(first.id, second.id), ids)
    }

    @Test fun `failed cache writes do not publish a revision`() {
        val store = LyricsStore(ApplicationProvider.getApplicationContext<Application>())
        val revision = store.changes.value
        assertThrows(java.io.IOException::class.java) {
            store.saveServerCopy("missing-parent/lyrics", TrackLyricsResult(plainLyrics = "harbour light"))
        }
        assertEquals(revision, store.changes.value)
    }
}
