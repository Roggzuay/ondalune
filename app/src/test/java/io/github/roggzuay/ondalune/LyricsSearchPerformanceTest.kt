package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.lyrics.LyricsIndex
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import kotlin.system.measureNanoTime
import org.junit.Assert.*
import org.junit.Test

class LyricsSearchPerformanceTest {
    @Test fun `warm search of ten thousand songs stays within one hundred milliseconds`() {
        val songs = (0 until 10_000).map { id ->
            SubsonicTrack(
                id = "$id", serverId = 7, title = "Song $id", artist = "Artist", artistId = "a",
                album = "Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC",
                syncedLyricsRaw = ("[00:12.34]We carry on past the harbour light\n".repeat(20)) +
                    "[01:20.00]Last verse at the café"
            )
        }
        val index = LyricsIndex(null)
        index.rebuild(songs)
        assertEquals(10_000, index.size)
        val queries = listOf("harbour light", "last verse", "cafe", "absent phrase")
        repeat(5) { queries.forEach { index.search(songs, it) } }
        queries.forEach { query ->
            repeat(5) {
                val elapsedMs = measureNanoTime {
                    val hits = index.search(songs, query)
                    assertEquals(if (query == "absent phrase") 0 else 25, hits.size)
                } / 1_000_000.0
                println("Warm lyric search: query=$query songs=10000 elapsedMs=$elapsedMs budgetMs=100")
                assertTrue("'$query' took $elapsedMs ms (budget 100 ms)", elapsedMs <= 100.0)
            }
        }
    }
}
