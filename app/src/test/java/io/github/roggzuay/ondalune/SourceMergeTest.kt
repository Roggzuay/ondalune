package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.viewmodel.interleave
import io.github.roggzuay.ondalune.ui.viewmodel.mostPlayedAcross
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Home's shelves with a server and YouTube Music: the sources take turns. */
class SourceMergeTest {

    @Test
    fun `sources take turns, first source first`() {
        assertEquals(listOf("s1", "y1", "s2", "y2", "s3"), interleave(listOf(listOf("s1", "s2", "s3"), listOf("y1", "y2"))))
    }

    @Test
    fun `an item in two sources shows once, where it first comes`() {
        assertEquals(listOf("a", "b", "c"), interleave(listOf(listOf("a", "c"), listOf("b", "a"))))
    }

    @Test
    fun `no sources or empty sources give nothing, one source is unchanged`() {
        assertTrue(interleave(emptyList<List<String>>()).isEmpty())
        assertTrue(interleave(listOf(emptyList<String>(), emptyList())).isEmpty())
        assertEquals(listOf("a", "b"), interleave(listOf(emptyList(), listOf("a", "b"))))
    }

    private fun song(id: String, server: Long, plays: Int = 0) = SubsonicTrack(
        id = id, serverId = server, title = id, artist = "A", artistId = "a", album = "Al", albumId = "al",
        durationSec = 200, bitRate = 0, suffix = "FLAC", playCount = plays
    )

    @Test
    fun `most played ranks the server by its counts and YouTube Music by Ondalune's plays, taking turns`() {
        val tracks = listOf(song("s1", 1, plays = 5), song("s2", 1, plays = 40), song("s3", 1), song("ytm:a", 2), song("ytm:b", 2))
        val plays = mapOf((2L to "ytm:a") to 1, (2L to "ytm:b") to 3, (1L to "s3") to 2)
        assertEquals(listOf("s2", "ytm:b", "s1", "ytm:a", "s3"), mostPlayedAcross(tracks, plays).map { it.id })
    }

    @Test
    fun `songs never played are left out and the list is capped`() {
        val tracks = (1..10).map { song("s$it", 1, plays = it) } + song("never", 1)
        val top = mostPlayedAcross(tracks, emptyMap(), limit = 3)
        assertEquals(listOf("s10", "s9", "s8"), top.map { it.id })
        assertTrue(mostPlayedAcross(listOf(song("never", 1)), emptyMap()).isEmpty())
    }

    private fun server(id: Long, type: io.github.roggzuay.ondalune.data.model.SourceType) =
        io.github.roggzuay.ondalune.data.model.SubsonicServerConfig(
            id = id, name = type.label, baseUrl = "https://x", username = "u", passwordOrToken = "p", sourceType = type.name
        )

    @Test
    fun `search asks YouTube Music only while it is in the library and not filtered out`() {
        val nav = server(1, io.github.roggzuay.ondalune.data.model.SourceType.SUBSONIC)
        val ytm = server(7, io.github.roggzuay.ondalune.data.model.SourceType.YOUTUBE_MUSIC)
        val gone = server(9, io.github.roggzuay.ondalune.data.model.SourceType.YOUTUBE_MUSIC)
        assertEquals(ytm, io.github.roggzuay.ondalune.ui.viewmodel.catalogSearchSource(listOf(nav, gone, ytm), listOf(1, 7), null, youTube = true))
        assertEquals(ytm, io.github.roggzuay.ondalune.ui.viewmodel.catalogSearchSource(listOf(nav, ytm), listOf(1, 7), 7, youTube = true))
        assertEquals(null, io.github.roggzuay.ondalune.ui.viewmodel.catalogSearchSource(listOf(nav, ytm), listOf(1, 7), 1, youTube = true))
        assertEquals(null, io.github.roggzuay.ondalune.ui.viewmodel.catalogSearchSource(listOf(nav, gone), listOf(1), null, youTube = true))
        assertEquals(null, io.github.roggzuay.ondalune.ui.viewmodel.catalogSearchSource(listOf(nav), listOf(1), null, youTube = true))
    }

    @Test
    fun `a build without YouTube Music never uses a YouTube Music row left by the GitHub build`() {
        val nav = server(1, io.github.roggzuay.ondalune.data.model.SourceType.SUBSONIC)
        val ytm = server(7, io.github.roggzuay.ondalune.data.model.SourceType.YOUTUBE_MUSIC)
        assertEquals(null, io.github.roggzuay.ondalune.ui.viewmodel.catalogSearchSource(listOf(nav, ytm), listOf(1, 7), null, youTube = false))
        assertEquals(false, io.github.roggzuay.ondalune.data.repository.OndaluneRepository.isCompanion(ytm, youTube = false))
        assertEquals(true, io.github.roggzuay.ondalune.data.repository.OndaluneRepository.isCompanion(ytm, youTube = true))
        assertEquals(false, io.github.roggzuay.ondalune.data.repository.OndaluneRepository.isCompanion(nav, youTube = true))
    }

    @Test
    fun `catalogue results already in the library are left to the Songs section`() {
        val have = listOf(song("ytm:a", 7), song("ytm:b", 1))
        val found = listOf(song("ytm:a", 7), song("ytm:b", 7), song("ytm:c", 7))
        assertEquals(listOf("ytm:b", "ytm:c"), io.github.roggzuay.ondalune.ui.viewmodel.notInLibrary(found, have).map { it.id })
    }
}
