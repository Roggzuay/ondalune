package io.github.roggzuay.ondalune

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ytm.YouTubeMusic
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Uses local library fixtures; never signs into Google or contacts a music service. In the GitHub
 * build YouTube Music sits beside the server; in F-Droid and Play its leftover row stays hidden.
 */
@RunWith(AndroidJUnit4::class)
class SourceFilterE2ETest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun sourceChoicesPersistAndKeepBothLibraries() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        val keys = listOf("onboarding_completed", "intro_lyric_search_seen", "filter_only_source")
        val previous = keys.associateWith { prefs.all[it] }
        val dao = OndaluneDatabase.getInstance(context).dao()
        val previousServer = dao.getActiveServer()
        val server = SubsonicServerConfig(
            id = 9_999_997, name = "Source test server", baseUrl = "https://example.invalid", username = "", passwordOrToken = "",
            isDemoServer = true, isActive = true
        )
        val music = server.copy(
            id = 9_999_996, name = "YouTube Music", baseUrl = "https://music.youtube.com", isActive = false,
            sourceType = SourceType.YOUTUBE_MUSIC.name
        )
        fun song(id: String, sourceId: Long) = SubsonicTrack(
            id = id, serverId = sourceId, title = id, artist = "Source artist", artistId = "source-artist",
            album = "Source album", albumId = "source-album-$sourceId", durationSec = 180, bitRate = 160, suffix = "OPUS", starred = true
        )
        dao.insertServer(server)
        dao.insertServer(music)
        dao.insertTracks(listOf(song("source-test-server", server.id), song("ytm:source-test", music.id)))
        dao.setActiveServer(server.id)
        prefs.edit().putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion).putBoolean("intro_lyric_search_seen", true)
            .remove("filter_only_source").commit()
        OndaluneLaunchIntroTracker.markCompleted()
        var scenario: ActivityScenario<MainActivity>? = null
        fun openFilters() {
            compose.waitUntil(20_000) {
                compose.onAllNodesWithTag("top_bar_filter_button").fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
            }
            compose.onNodeWithTag("top_bar_filter_button").performClick()
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag("filter_source_picker").fetchSemanticsNodes().isNotEmpty()
            }
            compose.onNodeWithText("Settings").assertDoesNotExist()
            compose.onNodeWithTag("filter_source_picker").performClick()
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag("filter_source_${music.id}").fetchSemanticsNodes().isNotEmpty()
            }
        }
        fun libraryShows(serverSong: Boolean, musicSong: Boolean) {
            // Dismiss the Compose sheet itself: Espresso's global Back waits on the
            // unfocused activity window while the sheet's dialog owns focus in CI.
            compose.onNodeWithContentDescription("Close sheet")
                .performSemanticsAction(SemanticsActions.OnClick) { it() }
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag("filter_source_picker").fetchSemanticsNodes().isEmpty()
            }
            compose.onNodeWithTag("filter_source_picker").assertDoesNotExist()
            compose.onNodeWithTag("nav_tab_library").performClick()
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag("library_collection_list").fetchSemanticsNodes().isNotEmpty()
            }
            // Songs may not be composed until its horizontal category list scrolls to it.
            compose.onNode(hasScrollToIndexAction() and hasAnyAncestor(hasTestTag("library_collection_list")))
                .performScrollToNode(hasTestTag("library_tab_songs"))
            compose.onNodeWithTag("library_tab_songs").performClick()
            compose.waitForIdle()
            val inLibrary = hasAnyAncestor(hasTestTag("library_collection_list"))
            val serverRow = compose.onNode(hasText("source-test-server") and inLibrary)
            val musicRow = compose.onNode(hasText("ytm:source-test") and inLibrary)
            if (serverSong) serverRow.assertExists() else serverRow.assertDoesNotExist()
            if (musicSong) musicRow.assertExists() else musicRow.assertDoesNotExist()
        }
        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            compose.waitUntil(20_000) {
                compose.onAllNodesWithTag("nav_tab_favourites").fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
            }
            compose.onNodeWithTag("collection_source_filters").assertDoesNotExist()
            compose.onNodeWithTag("nav_tab_favourites").performClick()
            if (!YouTubeMusic.AVAILABLE) {
                // The F-Droid build installed over the GitHub one: the row it left behind never shows.
                val inFavourites = hasAnyAncestor(hasTestTag("favourites_screen_list"))
                compose.onNodeWithTag("favourites_screen_list").performScrollToNode(hasText("source-test-server"))
                compose.onNodeWithTag("collection_source_${music.id}").assertDoesNotExist()
                compose.onNode(hasText("ytm:source-test") and inFavourites).assertDoesNotExist()
                return@runBlocking
            }
            compose.onNodeWithTag("collection_source_${music.id}").performScrollTo().performClick().assertIsSelected()
            compose.waitUntil(10_000) { prefs.getLong("filter_only_source", 0) == music.id }
            compose.onNodeWithTag("favourites_screen_list").performScrollToNode(hasText("ytm:source-test"))
            compose.onNode(hasText("ytm:source-test") and hasAnyAncestor(hasTestTag("favourites_screen_list"))).assertExists()
            compose.onNode(hasText("source-test-server") and hasAnyAncestor(hasTestTag("favourites_screen_list"))).assertDoesNotExist()

            // Source choices belong to each scrolling collection, beside its own controls.
            for (tab in listOf("library", "favourites", "playlists", "artists")) {
                compose.onNodeWithTag("nav_tab_$tab").performClick()
                val collection = when (tab) {
                    "favourites" -> "favourites_screen_list"
                    "playlists" -> "playlists_screen_list"
                    else -> "library_collection_list"
                }
                compose.onNodeWithTag("collection_source_controls").performScrollToNode(hasTestTag("collection_source_filters"))
                compose.onNode(hasTestTag("collection_source_filters") and hasAnyAncestor(hasTestTag(collection))
                    and hasAnyAncestor(hasTestTag("collection_source_controls"))).assertExists()
                compose.onNodeWithTag("collection_source_${music.id}").assertIsSelected()
                compose.onNodeWithTag("collection_source_${server.id}").performScrollTo().performClick().assertIsSelected()
                compose.waitUntil(10_000) { prefs.getLong("filter_only_source", 0) == server.id }
                compose.onNodeWithTag("collection_source_${music.id}").performScrollTo().performClick().assertIsSelected()
                compose.waitUntil(10_000) { prefs.getLong("filter_only_source", 0) == music.id }
            }
            compose.onNodeWithTag("top_bar_settings_button").performClick()
            compose.onNodeWithTag("top_bar_filter_button").assertDoesNotExist()
            compose.onNodeWithTag("collection_source_filters").assertDoesNotExist()
            compose.onNodeWithTag("nav_tab_favourites").performClick()
            compose.onNodeWithTag("top_bar_search_button").performClick()
            compose.onNodeWithTag("collection_source_filters").assertDoesNotExist()
            compose.onNodeWithContentDescription("Close search").performClick()
            compose.onNodeWithTag("collection_source_all").performScrollTo().performClick().assertIsSelected()
            compose.waitUntil(10_000) { prefs.getLong("filter_only_source", -1) == -1L }
            compose.onNodeWithTag("nav_tab_home").performClick()
            compose.onNodeWithTag("collection_source_filters").assertDoesNotExist()
            // The Library dropdown reflects the pills and continues to drive the same setting.
            openFilters()
            compose.onNodeWithTag("filter_source_all").assertIsSelected()
            compose.onNodeWithTag("filter_source_${music.id}").performClick()
            compose.waitUntil(10_000) { prefs.getLong("filter_only_source", 0) == music.id }
            libraryShows(serverSong = false, musicSong = true)
            scenario.recreate()
            openFilters()
            compose.onNodeWithTag("filter_source_${music.id}").assertIsSelected()
            compose.onNodeWithTag("filter_source_${server.id}").performClick()
            compose.waitUntil(10_000) { prefs.getLong("filter_only_source", 0) == server.id }
            libraryShows(serverSong = true, musicSong = false)
            openFilters()
            compose.onNodeWithTag("filter_source_all").performClick()
            compose.waitUntil(10_000) { prefs.getLong("filter_only_source", -1) == -1L }
            libraryShows(serverSong = true, musicSong = true)
            assertEquals(listOf("source-test-server"), dao.getTracksForServerOnce(server.id).map { it.id })
            assertEquals(listOf("ytm:source-test"), dao.getTracksForServerOnce(music.id).map { it.id })
        } finally {
            scenario?.close()
            for (source in listOf(server, music)) {
                dao.deleteTracks(source.id, dao.getTracksForServerOnce(source.id).map { it.id })
                dao.updateServer(source.copy(isDemoServer = false, isActive = false))
                dao.deleteServer(source.id)
            }
            previousServer?.let { dao.setActiveServer(it.id) }
            prefs.edit().apply {
                keys.forEach { key ->
                    when (val value = previous[key]) {
                        null -> remove(key)
                        is Boolean -> putBoolean(key, value)
                        is Long -> putLong(key, value)
                    }
                }
            }.commit()
        }
    }
}
