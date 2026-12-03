package io.github.roggzuay.ondalune

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.roggzuay.ondalune.data.model.OfflineSummary
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.ui.screens.LibraryFilterSheet
import io.github.roggzuay.ondalune.ui.viewmodel.LibraryFilters
import io.github.roggzuay.ondalune.ui.viewmodel.LibrarySourceChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The filter sheet's "Show music from": everything, or just the server, or just YouTube Music. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SourcePickerSheetTest {
    @get:Rule val compose = createComposeRule()

    private val server = LibrarySourceChoice(1, "Rogg's", SourceType.SUBSONIC, 2400)
    private val ytm = LibrarySourceChoice(7, "YouTube Music", SourceType.YOUTUBE_MUSIC, 310)

    private fun show(
        sources: List<LibrarySourceChoice>,
        initial: LibraryFilters = LibraryFilters(),
        onSwitchServer: () -> Unit = {},
        onOpenDownloads: () -> Unit = {}
    ): () -> LibraryFilters {
        var filters by mutableStateOf(initial)
        compose.setContent {
            MaterialTheme {
                LibraryFilterSheet(
                    filters = filters, sources = sources, offline = OfflineSummary(), serverName = "Rogg's",
                    trackCount = 2710, isSyncing = false, onChange = { filters = it }, onSync = {},
                    onSwitchServer = onSwitchServer, onOpenDownloads = onOpenDownloads, onDismiss = {}
                )
            }
        }
        return { filters }
    }

    private fun openChoices() = compose.onNodeWithTag("filter_source_picker").performClick()

    @Test
    fun `filter sheet has no duplicate settings shortcut`() {
        show(listOf(server, ytm))
        compose.onNodeWithText("Settings").assertDoesNotExist()
    }

    @Test
    fun `remaining filter shortcuts open their own destinations`() {
        var serverOpens = 0
        var downloadOpens = 0
        show(listOf(server), onSwitchServer = { serverOpens++ }, onOpenDownloads = { downloadOpens++ })
        compose.onNodeWithText("Switch server").performScrollTo().performClick()
        assertEquals(1, serverOpens)
        assertEquals(0, downloadOpens)
        compose.onNodeWithText("Downloads").performScrollTo().performClick()
        assertEquals(1, serverOpens)
        assertEquals(1, downloadOpens)
    }

    @Test
    fun `only the selected source is shown until the dropdown opens`() {
        show(listOf(server, ytm))
        compose.onNodeWithTag("filter_source_picker").assertTextContains("Everything · 2710 songs")
        compose.onNodeWithTag("filter_source_all").assertDoesNotExist()
        compose.onNodeWithTag("filter_source_7").assertDoesNotExist()
        openChoices()
        compose.onNodeWithTag("filter_source_all").assertIsSelected()
        compose.onNodeWithTag("filter_source_7").assertExists()
    }

    @Test
    fun `everything is picked until one source is chosen`() {
        val filters = show(listOf(server, ytm))
        openChoices()
        compose.onNodeWithTag("filter_source_all").assertIsSelected()
        compose.onNodeWithText("Home, Library and Playlists mix every source.").assertExists()

        compose.onNodeWithTag("filter_source_7").performClick()
        assertEquals(7L, filters().onlySourceId)
        compose.onNodeWithTag("filter_source_7").assertDoesNotExist()
        compose.onNodeWithTag("filter_source_picker").assertTextContains("YouTube Music · 310 songs")
        openChoices()
        compose.onNodeWithTag("filter_source_7").assertIsSelected()
        compose.onNodeWithText("Home, Library and Playlists show only YouTube Music.").assertExists()
    }

    @Test
    fun `switching straight from one source to the other, and back to everything`() {
        val filters = show(listOf(server, ytm), LibraryFilters(onlySourceId = 7))
        openChoices()
        compose.onNodeWithTag("filter_source_1").performClick()
        assertEquals(1L, filters().onlySourceId)
        openChoices()
        compose.onNodeWithTag("filter_source_all").performClick()
        assertNull(filters().onlySourceId)
    }

    @Test
    fun `choosing the current source keeps it selected and closes the menu`() {
        val filters = show(listOf(server, ytm), LibraryFilters(onlySourceId = 1))
        openChoices()
        compose.onNodeWithTag("filter_source_1").performClick()
        assertEquals(1L, filters().onlySourceId)
        compose.onNodeWithTag("filter_source_1").assertDoesNotExist()
    }

    @Test
    fun `each source shows its song count, everything the total`() {
        show(listOf(server, ytm))
        openChoices()
        compose.onNodeWithText("2400 songs", substring = true).assertExists()
        compose.onNodeWithText("310 songs", substring = true).assertExists()
        compose.onNodeWithTag("filter_source_all").assertTextContains("2710 songs")
    }

    @Test
    fun `with one source there is nothing to pick`() {
        show(listOf(server))
        compose.onNodeWithTag("filter_source_picker").assertDoesNotExist()
    }

    @Test
    fun `a source that left the library leaves everything picked`() {
        show(listOf(server, ytm), LibraryFilters(onlySourceId = 99))
        openChoices()
        compose.onNodeWithTag("filter_source_all").assertIsSelected()
    }

    @Test
    fun `source control matches the width of the switches below it`() {
        show(listOf(server, ytm))
        val source = compose.onNodeWithTag("filter_source_picker").fetchSemanticsNode().boundsInRoot
        val switches = compose.onNodeWithTag("filter_switches").fetchSemanticsNode().boundsInRoot
        assertEquals(switches.left, source.left, 0.5f)
        assertEquals(switches.right, source.right, 0.5f)
    }

    @Test
    fun `filter actions remain reachable with many connected sources`() {
        show((1L..10L).map { LibrarySourceChoice(it, "Music source $it", SourceType.SUBSONIC, 100) })
        compose.onNodeWithTag("filter_sheet_downloads").performScrollTo().assertIsDisplayed()
    }
}
