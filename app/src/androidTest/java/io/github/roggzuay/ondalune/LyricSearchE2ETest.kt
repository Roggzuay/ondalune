package io.github.roggzuay.ondalune

import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.viewmodel.RecentSearches
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LyricSearchE2ETest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun searchFromAppBarFindsLyricsAndPersistsTheSelectedSearch() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
            automation.grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        val onboarding = prefs.getBoolean("onboarding_completed", false)
        val previousSearches = prefs.getString(RecentSearches.KEY, null)
        val dao = OndaluneDatabase.getInstance(context).dao()
        val previousServer = dao.getActiveServer()
        val server = SubsonicServerConfig(
            id = -999, name = "Lyrics E2E", baseUrl = "https://example.invalid", username = "", passwordOrToken = "",
            isDemoServer = true, isActive = true
        )
        val song = SubsonicTrack(
            id = "lyrics-e2e-song", serverId = server.id, title = "Test Song", artist = "Test Artist", artistId = "a",
            album = "Test Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC",
            syncedLyricsRaw = "[00:12.34]Under the harbour light"
        )
        dao.insertServer(server)
        dao.insertTracks(listOf(song))
        dao.setActiveServer(server.id)
        // The lyric-search intro would cover the app; this test is about search, not the intro.
        prefs.edit().putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion).putBoolean("intro_lyric_search_seen", true)
            .remove(RecentSearches.KEY).commit()
        OndaluneLaunchIntroTracker.markCompleted()
        var scenario: ActivityScenario<MainActivity>? = null
        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            compose.waitUntil(20_000) {
                compose.onAllNodesWithTag("top_bar_search_button")
                    .fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
            }
            compose.onNodeWithTag("top_bar_search_button").performClick()
            val input = compose.onNodeWithTag("opensubsonic_search_bar")
            input.performTextInput("harbour light")
            val tag = "search_lyric_${server.id}_${song.id}"
            compose.waitUntil(20_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag("search_no_results_card").assertDoesNotExist()

            // Exercise the negative and short-query paths through the same real app input.
            input.performTextReplacement("zzzxnomatch")
            compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty() }
            compose.onNodeWithTag("search_no_results_card").assertExists()
            input.performTextReplacement("ha")
            compose.onNodeWithTag(tag).assertDoesNotExist()
            input.performTextReplacement("harbour light")
            compose.waitUntil(10_000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithTag(tag).performScrollTo().performClick()
            compose.waitUntil(10_000) { prefs.getString(RecentSearches.KEY, "").orEmpty().contains("harbour light") }
            assertEquals(listOf("harbour light"), RecentSearches(prefs).items.value)
            assertEquals(song.syncedLyricsRaw, dao.getTracksForServerOnce(server.id).single().syncedLyricsRaw)
        } finally {
            scenario?.close()
            dao.deleteTracks(server.id, listOf(song.id))
            dao.updateServer(server.copy(isDemoServer = false, isActive = false))
            dao.deleteServer(server.id)
            if (previousServer != null) dao.setActiveServer(previousServer.id)
            prefs.edit().putBoolean("onboarding_completed", onboarding)
                .putString(RecentSearches.KEY, previousSearches).commit()
        }
    }
}
