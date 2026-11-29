package io.github.roggzuay.ondalune

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.roggzuay.ondalune.data.lyrics.LyricHit
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.screens.SmartDynamicSearchScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LyricSearchScreenTest {
    @get:Rule val compose = createComposeRule()
    private val song = SubsonicTrack(
        id = "one", serverId = 7, title = "Song", artist = "Artist", artistId = "a",
        album = "Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC"
    )

    private fun show(hits: List<LyricHit>, onPlay: (SubsonicTrack, List<SubsonicTrack>) -> Unit = { _, _ -> }) {
        compose.setContent {
            MaterialTheme {
                SmartDynamicSearchScreen(
                    searchQuery = "harbour", allTracks = listOf(song), allAlbums = emptyList(), allArtists = emptyList(),
                    matchedTracks = emptyList(), matchedAlbums = emptyList(), matchedArtists = emptyList(),
                    matchedPlaylists = emptyList(), matchedGenres = emptyList(), matchedFolders = emptyList(),
                    lyricHits = hits, currentTrackId = null, isPlaying = false,
                    selectedAlbumId = null, selectedArtistId = null, selectedGenreName = null, selectedFolderPath = null,
                    onUpdateQuery = {}, onClearSearch = {}, onCloseSearch = {}, onPlayTrack = onPlay,
                    onToggleStarTrack = {}, onOpenAlbum = {}, onPlayAlbum = { _, _ -> }, onOpenArtist = {},
                    onOpenGenre = {}, onOpenFolder = {}, onPlayPlaylist = {}
                )
            }
        }
    }

    @Test fun `lyric only result is visible and plays its queue`() {
        var played: Pair<SubsonicTrack, List<SubsonicTrack>>? = null
        show(listOf(LyricHit(song, "harbour light"))) { track, queue -> played = track to queue }
        compose.onNodeWithTag("search_no_results_card").assertDoesNotExist()
        compose.onNodeWithText("Songs (1)").assertExists()
        compose.onNodeWithTag("search_lyric_7_one").performScrollTo().performClick()
        assertEquals(song to listOf(song), played)
    }

    @Test fun `no lyric or metadata matches shows empty state`() {
        show(emptyList())
        compose.onNodeWithTag("search_no_results_card").assertExists()
        compose.onNodeWithTag("search_lyric_7_one").assertDoesNotExist()
    }
}
