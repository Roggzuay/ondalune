package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.ui.components.LibrarySourceFilterPills
import io.github.roggzuay.ondalune.ui.viewmodel.LibraryFilters
import io.github.roggzuay.ondalune.ui.viewmodel.LibrarySourceChoice
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SourceFilterPillsTest {
    @get:Rule val compose = createComposeRule()
    private val sources = listOf(
        LibrarySourceChoice(1, "Rogg's", SourceType.SUBSONIC, 200),
        LibrarySourceChoice(7, "YouTube Music", SourceType.YOUTUBE_MUSIC, 100)
    )

    private fun show(initial: LibraryFilters = LibraryFilters(), choices: List<LibrarySourceChoice> = sources): () -> LibraryFilters {
        var filters by mutableStateOf(initial)
        compose.setContent {
            MaterialTheme {
                Box(Modifier.width(320.dp)) { LibrarySourceFilterPills(choices, filters, { filters = it }) }
            }
        }
        return { filters }
    }

    @Test fun `all source choices are visible on a narrow screen`() {
        show()
        compose.onNodeWithText("All sources").assertIsDisplayed()
        compose.onNodeWithText("Server only").assertIsDisplayed()
        compose.onNodeWithText("YT Music only").assertIsDisplayed()
        compose.onNodeWithTag("collection_source_all").assertIsSelected()
    }

    @Test fun `YouTube server and all choices update the same filter`() {
        val filters = show()
        compose.onNodeWithTag("collection_source_7").performClick().assertIsSelected()
        assertEquals(7L, filters().onlySourceId)
        compose.onNodeWithTag("collection_source_1").performClick().assertIsSelected()
        assertEquals(1L, filters().onlySourceId)
        compose.onNodeWithTag("collection_source_all").performClick().assertIsSelected()
        assertNull(filters().onlySourceId)
    }

    @Test fun `changing source preserves the other library filters`() {
        val initial = LibraryFilters(downloadedOnly = true, hideShortTracks = true, losslessOnly = true)
        val filters = show(initial)
        compose.onNodeWithTag("collection_source_7").performClick()
        assertEquals(initial.copy(onlySourceId = 7), filters())
        compose.onNodeWithTag("collection_source_all").performClick()
        assertEquals(initial, filters())
    }

    @Test fun `selected source remains selected when tapped twice`() {
        val filters = show(LibraryFilters(onlySourceId = 7))
        compose.onNodeWithTag("collection_source_7").performClick().assertIsSelected()
        assertEquals(7L, filters().onlySourceId)
    }

    @Test fun `a removed source shows all sources selected`() {
        show(LibraryFilters(onlySourceId = 99))
        compose.onNodeWithTag("collection_source_all").assertIsSelected()
    }

    @Test fun `one source needs no extra pills`() {
        show(choices = sources.take(1))
        compose.onNodeWithTag("collection_source_filters").assertDoesNotExist()
    }

    @Test fun `local music is a separate source choice`() {
        show(choices = sources.take(1) + LibrarySourceChoice(3, "This phone", SourceType.LOCAL, 30))
        compose.onNodeWithText("This phone").assertIsDisplayed()
        compose.onNodeWithTag("collection_source_7").assertDoesNotExist()
    }
}
