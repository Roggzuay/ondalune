package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.lyrics.LyricsIndex
import io.github.roggzuay.ondalune.data.lyrics.LyricsStore
import io.github.roggzuay.ondalune.data.lyrics.lyricsKey
import io.github.roggzuay.ondalune.data.model.LyricLine
import io.github.roggzuay.ondalune.data.model.LyricsAvailability
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult
import kotlin.system.measureNanoTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Rebuilding the index once the server's lyrics are collected: this reads a file per song, so it
 * is the cost the warm-search test does not see. It happens off the main thread, after the library
 * or the saved lyrics change, so the budget is generous but finite.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LyricsIndexRebuildPerformanceTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Before fun emptyTheStore() {
        File(app.filesDir, "lyrics").deleteRecursively()
    }

    @Test fun `rebuilding from three thousand saved lyrics stays within four seconds`() {
        val store = LyricsStore(app)
        val songs = (0 until 3_000).map { id ->
            SubsonicTrack(
                id = "$id", serverId = 7, title = "Song $id", artist = "Artist", artistId = "a",
                album = "Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC"
            )
        }
        val lyrics = TrackLyricsResult(
            availability = LyricsAvailability.SYNCED,
            syncedLines = (0 until 24).map { LyricLine(it * 4_000L, "We carry on past the harbour light") } +
                LyricLine(120_000, "Last verse at the café")
        )
        songs.forEach { store.saveServerCopy(lyricsKey(it.serverId, it.id), lyrics, notify = false) }

        val index = LyricsIndex(store)
        val elapsedMs = measureNanoTime { index.rebuild(songs) } / 1_000_000.0
        println("Lyric index rebuild: songs=3000 fromServerCopies=3000 elapsedMs=$elapsedMs budgetMs=4000")
        assertEquals(3_000, index.size)
        assertEquals(3_000, index.search(songs, "harbour light", limit = 5_000).size)
        assertTrue("rebuild took $elapsedMs ms (budget 4000 ms)", elapsedMs <= 4_000.0)
    }
}
