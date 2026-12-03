package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.components.LocalTrackSources
import io.github.roggzuay.ondalune.ui.components.MusicSourcePicker
import io.github.roggzuay.ondalune.ui.components.TrackSourceIndicator
import io.github.roggzuay.ondalune.ui.components.TrackSourceInfo
import io.github.roggzuay.ondalune.data.model.LibraryViewMode
import io.github.roggzuay.ondalune.ui.components.TrackSelection
import io.github.roggzuay.ondalune.ui.screens.TrackExpressiveRow
import io.github.roggzuay.ondalune.ui.screens.trackCollection
import io.github.roggzuay.ondalune.ui.screens.FloatingExpressiveMiniPlayer
import io.github.roggzuay.ondalune.ui.screens.PlayerSheetState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MusicSourceViewsTest {
    @get:Rule val compose = createComposeRule()

    private fun song(server: Long, id: String = "song") = SubsonicTrack(
        id = id, serverId = server, title = "Imagine", artist = "John Lennon", artistId = "a",
        album = "Imagine", albumId = "al", durationSec = 188, bitRate = 160, suffix = "OPUS"
    )

    @Test fun `dropdown chooses a source and closes`() {
        var picked by mutableStateOf(SourceType.SUBSONIC)
        compose.setContent {
            MaterialTheme {
                MusicSourcePicker(picked, listOf(SourceType.SUBSONIC, SourceType.JELLYFIN, SourceType.YOUTUBE_MUSIC)) { picked = it }
            }
        }
        compose.onNodeWithTag("server_type_picker").performClick()
        compose.onNodeWithTag("server_type_option_YOUTUBE_MUSIC").performClick()
        compose.waitForIdle()
        assertEquals(SourceType.YOUTUBE_MUSIC, picked)
        compose.onNodeWithTag("server_type_option_SUBSONIC").assertDoesNotExist()
        compose.onNodeWithTag("server_type_picker").assertTextContains("YouTube Music")
        compose.onNodeWithTag("server_type_picker").performClick()
        compose.onNodeWithTag("server_type_option_SUBSONIC").performClick()
        assertEquals(SourceType.SUBSONIC, picked)
    }

    @Test fun `ordinary builds offer only the supported sources`() {
        compose.setContent {
            MaterialTheme { MusicSourcePicker(SourceType.SUBSONIC, listOf(SourceType.SUBSONIC, SourceType.JELLYFIN)) {} }
        }
        compose.onNodeWithTag("server_type_picker").performClick()
        compose.onNodeWithTag("server_type_option_YOUTUBE_MUSIC").assertDoesNotExist()
        compose.onNodeWithTag("server_type_option_JELLYFIN").assertExists()
    }

    @Test fun `source dropdown matches the width of the server field below it`() {
        compose.setContent {
            MaterialTheme {
                Column(Modifier.width(300.dp)) {
                    MusicSourcePicker(SourceType.SUBSONIC, listOf(SourceType.SUBSONIC, SourceType.JELLYFIN)) {}
                    OutlinedTextField("", {}, modifier = Modifier.fillMaxWidth().testTag("source_address_field"))
                }
            }
        }
        val picker = compose.onNodeWithTag("server_type_picker").fetchSemanticsNode().boundsInRoot
        val address = compose.onNodeWithTag("source_address_field").fetchSemanticsNode().boundsInRoot
        assertEquals(address.left, picker.left, 0.5f)
        assertEquals(address.right, picker.right, 0.5f)
    }

    @Test fun `source badges resolve the tracks own server and expose a spoken label`() {
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalTrackSources provides mapOf(
                    1L to TrackSourceInfo("Home server", SourceType.JELLYFIN),
                    7L to TrackSourceInfo("YouTube Music", SourceType.YOUTUBE_MUSIC)
                )) {
                    Column {
                        TrackSourceIndicator(song(7))
                        TrackSourceIndicator(song(1), iconOnly = true)
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Source: YouTube Music (YouTube Music)").assertExists()
        compose.onNodeWithText("YT Music").assertExists()
        compose.onNodeWithContentDescription("Source: Home server (Jellyfin)").assertExists()
        compose.onNodeWithText("Home server").assertDoesNotExist()
    }

    @Test fun `local tracks retain their source even before the library loads`() {
        compose.setContent { MaterialTheme { TrackSourceIndicator(song(42, "local:42")) } }
        compose.onNodeWithText("This phone").assertExists()
    }

    @Test fun `an unknown source is not mislabeled as the active server`() {
        compose.setContent { MaterialTheme { TrackSourceIndicator(song(999)) } }
        compose.onAllNodesWithTag("track_source_indicator").assertCountEquals(0)
    }

    @Test fun `a song row shows its source on its artwork`() {
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalTrackSources provides mapOf(7L to TrackSourceInfo("YouTube Music", SourceType.YOUTUBE_MUSIC))) {
                    TrackExpressiveRow(song(7), isCurrent = false, isPlaying = false, onPlay = {}, onToggleStar = {})
                }
            }
        }
        compose.onNodeWithContentDescription("Source: YouTube Music (YouTube Music)", useUnmergedTree = true).assertExists()
    }

    @Test fun `a grid song shows the same source as a song row`() {
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalTrackSources provides mapOf(7L to TrackSourceInfo("YouTube Music", SourceType.YOUTUBE_MUSIC))) {
                    LazyColumn {
                        trackCollection(listOf(song(7)), LibraryViewMode.GRID, 2, null, false, {}, {}, {}, TrackSelection())
                    }
                }
            }
        }
        compose.onNodeWithContentDescription("Source: YouTube Music (YouTube Music)", useUnmergedTree = true).assertExists()
    }

    @Test fun `mini player keeps the playing source before the artist when another server is selected`() {
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalTrackSources provides mapOf(
                    1L to TrackSourceInfo("Home server", SourceType.SUBSONIC),
                    7L to TrackSourceInfo("YouTube Music", SourceType.YOUTUBE_MUSIC)
                )) {
                    FloatingExpressiveMiniPlayer(
                        track = song(7), isPlaying = false, isBuffering = false, positionMs = 0, durationMs = 188_000,
                        onTogglePlay = {}, onSkipNext = {}, onExpand = {}, sheet = PlayerSheetState()
                    )
                }
            }
        }
        val source = compose.onNodeWithContentDescription("Source: YouTube Music (YouTube Music)", useUnmergedTree = true)
        val artist = compose.onNodeWithText("John Lennon • Imagine", useUnmergedTree = true)
        source.assertExists()
        artist.assertExists()
        org.junit.Assert.assertTrue(source.fetchSemanticsNode().boundsInRoot.right <= artist.fetchSemanticsNode().boundsInRoot.left)
        compose.onNodeWithContentDescription("Source: Home server (OpenSubsonic)", useUnmergedTree = true).assertDoesNotExist()
    }
}
