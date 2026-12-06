package io.github.roggzuay.ondalune

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.chrisbanes.haze.HazeState
import io.github.roggzuay.ondalune.ui.components.LocalPageBackdrop
import io.github.roggzuay.ondalune.ui.components.PageBackdrop
import io.github.roggzuay.ondalune.ui.components.ShellAlbumBackdrop
import org.junit.Assert.assertNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.roggzuay.ondalune.data.model.SubsonicAlbum
import io.github.roggzuay.ondalune.ui.screens.AlbumDetailSubScreen
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The album page sits on its blurred cover, with the header card frosted over it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlbumPageBackdropTest {
    @get:Rule val compose = createComposeRule()

    private fun album(cover: String) = SubsonicAlbum(
        "al-1", 1, "Master of Puppets", "Metallica", "ar-1", 8, 3280, 1986, "Thrash Metal", false, cover
    )

    private class Taps { var play = 0; var shuffle = 0; var back = 0 }

    private fun show(cover: String): Taps {
        val taps = Taps()
        compose.setContent {
            MaterialTheme {
                AlbumDetailSubScreen(
                    album = album(cover),
                    tracks = emptyList(),
                    currentTrackId = null,
                    isPlaying = false,
                    onBack = { taps.back++ },
                    onPlayAll = { taps.play++ },
                    onShuffleAll = { taps.shuffle++ },
                    onPlayTrack = {},
                    onToggleStar = {}
                )
            }
        }
        return taps
    }

    @Test fun `with a cover the page sits on it and the card is glass`() {
        show("https://example.invalid/cover.jpg")
        compose.onNodeWithTag("album_page_backdrop", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("album_hero_glass").assertIsDisplayed()
        compose.onNodeWithTag("album_hero_card").assertDoesNotExist()
    }

    @Test fun `without a cover there is no backdrop and the card stays solid`() {
        show("")
        compose.onNodeWithTag("album_page_backdrop", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("album_hero_card").assertIsDisplayed()
        compose.onNodeWithTag("album_hero_glass").assertDoesNotExist()
    }

    @Test fun `the glass card still shows the album and its buttons work`() {
        val taps = show("https://example.invalid/cover.jpg")
        compose.onNodeWithText("Master of Puppets").assertIsDisplayed()
        compose.onNodeWithText("Metallica").assertIsDisplayed()
        compose.onNodeWithTag("hero_play_album_button").performClick()
        compose.onNodeWithContentDescription("Shuffle Album").performClick()
        compose.onNodeWithTag("album_detail_back_button").performClick()
        assertEquals(1, taps.play)
        assertEquals(1, taps.shuffle)
        assertEquals(1, taps.back)
    }

    // Inside the app the shell draws the cover, so it also runs up behind the top bar.

    @androidx.compose.runtime.Composable
    private fun page(album: SubsonicAlbum, onBack: () -> Unit = {}) {
        AlbumDetailSubScreen(
            album = album,
            tracks = emptyList(),
            currentTrackId = null,
            isPlaying = false,
            onBack = onBack,
            onPlayAll = {},
            onShuffleAll = {},
            onPlayTrack = {},
            onToggleStar = {}
        )
    }

    @Test fun `inside the shell the page hands its cover up instead of drawing its own`() {
        val shell = PageBackdrop()
        var open by mutableStateOf(true)
        var taps = 0
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalPageBackdrop provides shell) {
                    if (open) page(album("https://example.invalid/cover.jpg")) { taps++ }
                }
            }
        }
        compose.onNodeWithTag("album_page_backdrop", useUnmergedTree = true).assertDoesNotExist()
        assertEquals("al-1", shell.albumFor("al-1")?.id)
        compose.onNodeWithTag("album_hero_glass").assertIsDisplayed()
        // The glass buttons still work.
        compose.onNodeWithTag("album_detail_back_button").performClick()
        assertEquals(1, taps)
        open = false
        compose.waitForIdle()
        assertNull(shell.albumFor("al-1"))
        assertEquals(0, shell.pages.size)
    }

    private val second = album("https://example.invalid/b.jpg").copy(id = "al-2")

    @Test fun `a page that leaves does not take the next album's cover with it`() {
        // As in the page transition: album 2 slides in while album 1 is still sliding out.
        val shell = PageBackdrop()
        var showFirst by mutableStateOf(true)
        var showSecond by mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalPageBackdrop provides shell) {
                    if (showFirst) page(album("https://example.invalid/a.jpg"))
                    if (showSecond) page(second)
                }
            }
        }
        showSecond = true
        compose.waitForIdle()
        assertEquals("al-2", shell.albumFor("al-2")?.id)
        showFirst = false
        compose.waitForIdle()
        assertEquals("al-2", shell.albumFor("al-2")?.id)
        assertNull(shell.albumFor("al-1"))
    }

    @Test fun `going back mid-slide keeps the cover of the page that stays`() {
        // Back before album 2 finished sliding in: album 1 never left, album 2 does.
        val shell = PageBackdrop()
        var showSecond by mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalPageBackdrop provides shell) {
                    page(album("https://example.invalid/a.jpg"))
                    if (showSecond) page(second)
                }
            }
        }
        showSecond = true
        compose.waitForIdle()
        showSecond = false
        compose.waitForIdle()
        assertEquals("al-1", shell.albumFor("al-1")?.id)
        assertNull(shell.albumFor("al-2"))
    }

    @Test fun `an outgoing page that changes keeps to its own entry`() {
        // Album 1 is starred (or synced) while album 2 is already the page on screen.
        val shell = PageBackdrop()
        var first by mutableStateOf(album("https://example.invalid/a.jpg"))
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalPageBackdrop provides shell) {
                    page(first)
                    page(second)
                }
            }
        }
        first = first.copy(name = "Renamed")
        compose.waitForIdle()
        assertEquals("al-2", shell.albumFor("al-2")?.id)
        assertEquals("Renamed", shell.albumFor("al-1")?.name)
        assertEquals(2, shell.pages.size)
    }

    @Test fun `the shell shows the cover only while that album is the page on screen`() {
        val shell = PageBackdrop()
        var shown by mutableStateOf<String?>("al-1")
        compose.setContent {
            MaterialTheme { ShellAlbumBackdrop(shell, shown, HazeState()) }
        }
        shell.pages["page"] = album("https://example.invalid/cover.jpg")
        compose.waitForIdle()
        compose.onNodeWithTag("shell_album_backdrop", useUnmergedTree = true).assertExists()
        shown = null
        compose.waitForIdle()
        compose.onNodeWithTag("shell_album_backdrop", useUnmergedTree = true).assertDoesNotExist()
        shown = "al-1"
        shell.pages["page"] = album("")
        compose.waitForIdle()
        compose.onNodeWithTag("shell_album_backdrop", useUnmergedTree = true).assertDoesNotExist()
    }

    @Config(sdk = [30])
    @Test fun `before Android 12 the page keeps its solid look, with or without the shell`() {
        val shell = PageBackdrop()
        compose.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalPageBackdrop provides shell) {
                    page(album("https://example.invalid/cover.jpg"))
                    ShellAlbumBackdrop(shell, "al-1", HazeState())
                }
            }
        }
        compose.onNodeWithTag("album_hero_card").assertIsDisplayed()
        compose.onNodeWithTag("album_hero_glass").assertDoesNotExist()
        compose.onNodeWithTag("shell_album_backdrop", useUnmergedTree = true).assertDoesNotExist()
    }
}
