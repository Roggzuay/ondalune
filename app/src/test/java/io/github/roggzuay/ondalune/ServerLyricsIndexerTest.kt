package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.lyrics.LyricsOverlay
import io.github.roggzuay.ondalune.data.lyrics.LyricsStore
import io.github.roggzuay.ondalune.data.lyrics.ServerLyricsIndexer
import io.github.roggzuay.ondalune.data.lyrics.lyricsKey
import io.github.roggzuay.ondalune.data.model.LyricLine
import io.github.roggzuay.ondalune.data.model.LyricsAvailability
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Collecting the server's lyrics for songs nobody has played: what it asks for, and what it skips. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(ExperimentalCoroutinesApi::class)
class ServerLyricsIndexerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var store: LyricsStore

    @Before fun emptyTheStore() {
        File(app.filesDir, "lyrics").deleteRecursively()
        store = LyricsStore(app)
    }

    private fun song(id: String, raw: String = "") = SubsonicTrack(
        id = id, serverId = 7, title = "Song $id", artist = "Artist", artistId = "a",
        album = "Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC",
        syncedLyricsRaw = raw
    )

    private fun lyrics(line: String) = TrackLyricsResult(
        availability = LyricsAvailability.SYNCED,
        syncedLines = listOf(LyricLine(0, line))
    )

    private val nothing = TrackLyricsResult(availability = LyricsAvailability.UNAVAILABLE)

    private suspend fun run(
        songs: List<SubsonicTrack>,
        budget: Int = ServerLyricsIndexer.Budget,
        now: Long = 1_000_000L,
        outOfTime: () -> Boolean = { false },
        fetch: suspend (SubsonicTrack) -> TrackLyricsResult
    ) = ServerLyricsIndexer.run(
        tracks = songs, store = store, budget = budget, now = { now },
        pause = {}, outOfTime = outOfTime, fetch = fetch
    )

    @Test fun `saves what the server has and marks what it hasn't`() = runTest {
        val songs = listOf(song("one"), song("two"))
        val result = run(songs) { if (it.id == "one") lyrics("Harbour light") else nothing }

        assertEquals(ServerLyricsIndexer.Run(asked = 2, saved = 1, remaining = 0), result)
        assertTrue(store.hasServerCopy(lyricsKey(7, "one")))
        assertEquals("Harbour light", store.serverCopy(lyricsKey(7, "one"))?.syncedLines?.single()?.text)
        assertFalse(store.hasServerCopy(lyricsKey(7, "two")))
        assertEquals(1_000_000L, store.serverMissAt(lyricsKey(7, "two")))
    }

    @Test fun `songs that already have words are never asked about`() = runTest {
        store.saveServerCopy(lyricsKey(7, "kept"), lyrics("Already here"))
        store.saveOverlay(lyricsKey(7, "chosen"), LyricsOverlay(LyricsOverlay.State.CHOSEN, at = 1L))
        val songs = listOf(song("kept"), song("chosen"), song("tagged", "[00:01.00]From its file"), song("fresh"))

        val asked = mutableListOf<String>()
        val result = run(songs) { asked += it.id; lyrics("Words") }

        assertEquals(listOf("fresh"), asked)
        assertEquals(1, result.saved)
    }

    @Test fun `a song the server had nothing for waits a month before being asked again`() = runTest {
        val songs = listOf(song("quiet"))
        run(songs, now = 0L) { nothing }

        assertEquals(emptyList<SubsonicTrack>(), ServerLyricsIndexer.pending(songs, store, now = 1L))
        assertEquals(
            emptyList<SubsonicTrack>(),
            ServerLyricsIndexer.pending(songs, store, now = ServerLyricsIndexer.RetryMissAfterMs - 1)
        )
        assertEquals(songs, ServerLyricsIndexer.pending(songs, store, now = ServerLyricsIndexer.RetryMissAfterMs))
    }

    @Test fun `a run takes only its budget and says how much is left`() = runTest {
        val songs = (1..10).map { song("s$it") }
        val result = run(songs, budget = 4) { lyrics("Words") }

        assertEquals(ServerLyricsIndexer.Run(asked = 4, saved = 4, remaining = 6), result)
        assertEquals(6, ServerLyricsIndexer.pending(songs, store).size)
    }

    @Test fun `running out of time leaves the rest for the next run`() = runTest {
        val songs = (1..10).map { song("s$it") }
        var asked = 0
        val result = run(songs, outOfTime = { asked >= 3 }) { asked++; lyrics("Words") }

        assertEquals(3, result.asked)
        assertEquals(7, result.remaining)
    }

    @Test fun `a server that stops answering ends the run without losing the queue`() = runTest {
        val songs = (1..5).map { song("s$it") }
        val result = run(songs) { if (it.id == "s3") error("offline") else lyrics("Words") }

        assertEquals(2, result.asked)
        assertEquals(3, result.remaining)
        assertNull(store.serverMissAt(lyricsKey(7, "s3")))
        assertEquals(3, ServerLyricsIndexer.pending(songs, store).size)
    }

    @Test fun `the search index is told once a run, not once a song`() = runTest {
        val before = store.changes.first()
        run((1..5).map { song("s$it") }) { lyrics("Words") }

        assertEquals(before + 1, store.changes.first())
    }

    @Test fun `a run with nothing to save leaves the search index alone`() = runTest {
        val before = store.changes.first()
        run(listOf(song("one"), song("two"))) { nothing }

        assertEquals(before, store.changes.first())
    }

    @Test fun `being cancelled keeps what it had already saved`() = runTest {
        val songs = (1..5).map { song("s$it") }
        val thrown = runCatching {
            run(songs) { if (it.id == "s3") throw CancellationException("stopped") else lyrics("Words") }
        }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
        assertTrue(store.hasServerCopy(lyricsKey(7, "s1")))
        assertNotNull(store.serverCopy(lyricsKey(7, "s2")))
        assertEquals(3, ServerLyricsIndexer.pending(songs, store).size)
    }
}
