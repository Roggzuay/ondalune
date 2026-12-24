package io.github.roggzuay.ondalune

import android.content.Context
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The server scanned in a new album after the app's library was synced, and the app is opened
 * without syncing again: Home's "Recently added" leads with the new album. A local stand-in for
 * the server; never contacts a real one.
 */
@RunWith(AndroidJUnit4::class)
class RecentlyAddedE2ETest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun ok(body: String) = MockResponse().setBody("""{"subsonic-response":{"status":"ok","version":"1.16.1",$body}}""")

    @Test fun anAlbumTheServerAddedLeadsRecentlyAddedWithoutASync() = runBlocking {
        val web = MockWebServer()
        web.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = request.requestUrl!!
                return when (url.pathSegments.last().removeSuffix(".view")) {
                    "getAlbumList2" -> {
                        val ids = if (url.queryParameter("type") == "newest") listOf("e2e-new", "e2e-old") else emptyList()
                        ok(""""albumList2":{"album":[${ids.joinToString(",") { """{"id":"$it","name":"$it"}""" }}]}""")
                    }
                    "getAlbum" -> ok(
                        """"album":{"id":"e2e-new","name":"Scanned In","artist":"E2E Band","song":[
                          {"id":"e2e-new-1","title":"Fresh One","album":"Scanned In","albumId":"e2e-new","artist":"E2E Band","artistId":"e2e-ar","duration":200,"suffix":"flac","year":1999}
                        ]}"""
                    )
                    else -> ok(""""ok":true""")
                }
            }
        }
        web.start()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        val dao = OndaluneDatabase.getInstance(context).dao()
        val previousServer = dao.getActiveServer()
        val server = SubsonicServerConfig(
            id = 9_999_991, name = "Recently added test", baseUrl = web.url("/").toString(), username = "me", passwordOrToken = "x",
            isActive = true
        )
        val keys = listOf("onboarding_completed", "intro_lyric_search_seen", "full_library_sync_at_${server.id}")
        val previous = keys.associateWith { prefs.all[it] }
        dao.insertServer(server)
        dao.insertTracks(
            listOf(
                SubsonicTrack(
                    id = "e2e-old-1", serverId = server.id, title = "Old One", artist = "E2E Band", artistId = "e2e-ar",
                    album = "Synced Before", albumId = "e2e-old", durationSec = 200, bitRate = 0, suffix = "FLAC", year = 2024
                )
            )
        )
        dao.setActiveServer(server.id)
        prefs.edit().putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion)
            .putBoolean("intro_lyric_search_seen", true)
            .putLong("full_library_sync_at_${server.id}", System.currentTimeMillis()) // no sync on launch
            .commit()
        OndaluneLaunchIntroTracker.markCompleted()
        var scenario: ActivityScenario<MainActivity>? = null
        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            compose.waitUntil(30_000) {
                runCatching {
                    compose.onNodeWithTag("listen_now_home_list").performScrollToNode(hasTestTag("shelf_more_recently_added"))
                }.isSuccess
            }
            compose.onNodeWithTag("shelf_more_recently_added").performClick()
            compose.waitUntil(30_000) { tagShown("album_card_e2e-new") && tagShown("album_card_e2e-old") }
            val fresh = compose.onNodeWithTag("album_card_e2e-new", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val old = compose.onNodeWithTag("album_card_e2e-old", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue(
                "the new album comes first: new $fresh, old $old",
                fresh.top < old.top || (fresh.top == old.top && fresh.left < old.left)
            )
        } finally {
            scenario?.close()
            dao.deleteTracks(server.id, listOf("e2e-old-1", "e2e-new-1"))
            dao.deleteServer(server.id)
            previousServer?.let { dao.setActiveServer(it.id) }
            prefs.edit().apply {
                previous.forEach { (key, value) ->
                    when (value) {
                        null -> remove(key)
                        is Boolean -> putBoolean(key, value)
                        is Long -> putLong(key, value)
                        else -> putString(key, value.toString())
                    }
                }
            }.commit()
            web.shutdown()
        }
    }

    private fun tagShown(tag: String) =
        compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
}
