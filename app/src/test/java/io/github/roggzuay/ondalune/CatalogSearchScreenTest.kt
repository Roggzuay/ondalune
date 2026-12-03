package io.github.roggzuay.ondalune

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.screens.SmartDynamicSearchScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Search's "From YouTube Music" section: songs beyond the library, played as their own queue. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CatalogSearchScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun song(id: String, title: String) = SubsonicTrack(
        id = id, serverId = 7, title = title, artist = "John Lennon", artistId = "a",
        album = "Imagine", albumId = "al", durationSec = 188, bitRate = 160, suffix = "OPUS"
    )
    private val imagine = song("ytm:rAn-AWXtHv0", "Imagine")
    private val jealous = song("ytm:jg", "Jealous Guy")

    private fun show(catalog: List<SubsonicTrack>, onPlay: (SubsonicTrack, List<SubsonicTrack>) -> Unit = { _, _ -> }) {
        compose.setContent {
            MaterialTheme {
                SmartDynamicSearchScreen(
                    searchQuery = "imagine", allTracks = emptyList(), allAlbums = emptyList(), allArtists = emptyList(),
                    matchedTracks = emptyList(), matchedAlbums = emptyList(), matchedArtists = emptyList(),
                    matchedPlaylists = emptyList(), matchedGenres = emptyList(), matchedFolders = emptyList(),
                    catalogTracks = catalog, currentTrackId = null, isPlaying = false,
                    selectedAlbumId = null, selectedArtistId = null, selectedGenreName = null, selectedFolderPath = null,
                    onUpdateQuery = {}, onClearSearch = {}, onCloseSearch = {}, onPlayTrack = onPlay,
                    onToggleStarTrack = {}, onOpenAlbum = {}, onPlayAlbum = { _, _ -> }, onOpenArtist = {},
                    onOpenGenre = {}, onOpenFolder = {}, onPlayPlaylist = {}
                )
            }
        }
    }

    @Test fun `catalogue songs show under their own header instead of the empty state`() {
        show(listOf(imagine, jealous))
        compose.onNodeWithTag("search_no_results_card").assertDoesNotExist()
        compose.onNodeWithTag("search_catalog_header").performScrollTo().assertExists()
        compose.onNodeWithTag("search_catalog_ytm:jg").performScrollTo().assertExists()
    }

    @Test fun `playing a catalogue song queues the catalogue results`() {
        var played: Pair<SubsonicTrack, List<SubsonicTrack>>? = null
        show(listOf(imagine, jealous)) { track, queue -> played = track to queue }
        compose.onNodeWithTag("search_catalog_ytm:rAn-AWXtHv0").performScrollTo().performClick()
        assertEquals(imagine to listOf(imagine, jealous), played)
    }

    @Test fun `no catalogue results, no section`() {
        show(emptyList())
        compose.onNodeWithTag("search_catalog_header").assertDoesNotExist()
        compose.onNodeWithTag("search_no_results_card").assertExists()
    }
}
