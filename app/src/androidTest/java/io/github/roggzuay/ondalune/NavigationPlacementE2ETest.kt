package io.github.roggzuay.ondalune

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.viewmodel.PlayerLease
import io.github.roggzuay.ondalune.ui.viewmodel.PrimaryDestination
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class NavigationPlacementE2ETest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun homeInTheMiddleFavouritesLeftPlaylistsRightPersistsAndNavigates() = runBlocking<Unit> {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        val keys = listOf("onboarding_completed", "intro_home_learns_seen", "intro_lyric_search_seen",
            "cfg_initialized", "cfg_seen_dock_intro", "cfg_navigation_layout", "cfg_dock_style")
        val previous = keys.associateWith { prefs.all[it] }
        val dao = OndaluneDatabase.getInstance(context).dao()
        val previousServer = dao.getActiveServer()
        val server = SubsonicServerConfig(id = -997, name = "Navigation E2E", baseUrl = "https://example.invalid",
            username = "", passwordOrToken = "", isDemoServer = true, isActive = true)
        var scenario: ActivityScenario<MainActivity>? = null
        fun tap(tag: String) {
            compose.onNodeWithTag(tag).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
        }
        fun appearance() {
            compose.waitUntil(60_000) { compose.onAllNodesWithTag("top_bar_settings_button").fetchSemanticsNodes(false).isNotEmpty() }
            compose.onNodeWithTag("top_bar_settings_button").performClick()
            compose.waitForIdle()
            if (compose.onAllNodesWithTag("group_navigation_bar_header").fetchSemanticsNodes(false).isEmpty()) {
                tap("settings_section_appearance")
            }
            tap("group_navigation_bar_header")
        }
        fun capture(name: String) {
            instrumentation.uiAutomation.takeScreenshot()?.let { bitmap ->
                File(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File) ?: context.cacheDir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bitmap.recycle()
            }
        }
        try {
            dao.insertServer(server); dao.setActiveServer(server.id)
            prefs.edit().putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion).putBoolean("intro_home_learns_seen", true)
                .putBoolean("intro_lyric_search_seen", true).putBoolean("cfg_initialized", true)
                .putBoolean("cfg_seen_dock_intro", true).putString("cfg_navigation_layout", NavigationLayout.Default.encode())
                .putString("cfg_dock_style", "STATIC").commit()
            OndaluneLaunchIntroTracker.markCompleted()
            scenario = ActivityScenario.launch(MainActivity::class.java)
            scenario.onActivity {
                ViewModelProvider(it)[PlayerLease::class.java].player.apply { audioEngine.pausePlayback(); settings.reload() }
            }
            appearance()
            fun saved() = NavigationLayout.decode(prefs.getString("cfg_navigation_layout", null))
            fun bounds(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            fun drag(id: String, index: Int) {
                compose.onNodeWithTag("nav_positions_reset").performScrollTo()
                compose.waitForIdle()
                val preview = bounds("nav_layout_preview")
                val from = bounds("nav_position_$id").center - preview.topLeft
                compose.onNodeWithTag("nav_layout_preview").performTouchInput {
                    swipe(from, Offset((index + .5f) * preview.width / 5f, from.y), 800)
                }
                compose.waitUntil(10_000) { saved().ids[index] == id }
            }
            val wanted = listOf("favourites", "library", "home", "artists", "playlists")
            drag("home", 2)
            drag("favourites", 0)
            drag("playlists", 4)
            assertEquals(wanted, saved().ids)
            capture("navigation-editor.png")
            tap("dock_style_floating")
            assertEquals(wanted, saved().ids)
            fun checkBar() {
                compose.waitUntil(60_000) { compose.onAllNodesWithTag("nav_tab_home").fetchSemanticsNodes(false).isNotEmpty() }
                val slots = wanted.map { bounds("nav_tab_$it") }
                val screen = context.resources.displayMetrics.widthPixels
                assertEquals("Home is centred", screen / 2f, slots[2].center.x, 2f)
                slots.zipWithNext().forEach { (a, b) -> assertTrue("$slots", a.center.x < b.center.x) }
                slots.forEach { assertEquals("even slots", slots[0].width, it.width, 1.5f) }
                for (id in wanted) {
                    compose.onNodeWithTag("nav_tab_$id").performClick()
                    compose.waitForIdle()
                    scenario!!.onActivity { assertEquals(id, ViewModelProvider(it)[PlayerLease::class.java].player.currentDestination.value.route) }
                }
            }
            checkBar()
            scenario.recreate()
            checkBar()
            compose.onNodeWithTag("nav_tab_home").performClick()
            compose.waitForIdle()
            capture("navigation-home.png")

            // Search takes a place on the bar and Artists moves into Library.
            appearance()
            tap("nav_add_search")
            compose.onNodeWithTag("nav_position_artists").performScrollTo().performClick()
            tap("nav_remove")
            compose.waitUntil(10_000) { saved().ids == listOf("favourites", "library", "home", "playlists", "search") }
            compose.onNodeWithTag("nav_tab_search").performClick()
            compose.waitUntil(10_000) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes(false).isNotEmpty() }
            compose.onNodeWithTag("nav_tab_library").performClick()
            compose.waitForIdle()
            compose.onNodeWithTag("collection_source_controls").performScrollToNode(hasTestTag("library_page_artists"))
            compose.onNodeWithTag("library_page_artists").performClick()
            compose.waitForIdle()
            scenario.onActivity { assertEquals(PrimaryDestination.ARTISTS, ViewModelProvider(it)[PlayerLease::class.java].player.currentDestination.value) }
            compose.onNodeWithTag("nav_tab_library").assertIsSelected()
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            compose.waitForIdle()
            scenario.onActivity { assertEquals(PrimaryDestination.LIBRARY, ViewModelProvider(it)[PlayerLease::class.java].player.currentDestination.value) }

            appearance()
            tap("nav_positions_reset")
            compose.waitUntil(10_000) { saved() == NavigationLayout.Default }

            // The Ball bar: one ball until it is tapped, the whole bar then, and one ball again.
            tap("dock_style_ball")
            compose.waitUntil(10_000) { prefs.getString("cfg_dock_style", null) == "BALL" }
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("navigation_ball").fetchSemanticsNodes(false).isNotEmpty() }
            compose.onNodeWithTag("nav_tab_home").assertDoesNotExist()
            compose.onNodeWithTag("navigation_ball").performClick()
            compose.waitForIdle()
            capture("navigation-ball-open.png")
            compose.onNodeWithTag("nav_tab_favourites").performClick()
            compose.waitForIdle()
            scenario.onActivity { assertEquals(PrimaryDestination.FAVOURITES, ViewModelProvider(it)[PlayerLease::class.java].player.currentDestination.value) }
            compose.waitUntil(10_000) { compose.onAllNodesWithTag("nav_tab_home").fetchSemanticsNodes(false).isEmpty() }
            capture("navigation-ball.png")
            appearance()
            tap("dock_style_static")
            assertEquals("STATIC", prefs.getString("cfg_dock_style", null))
        } finally {
            scenario?.close()
            dao.updateServer(server.copy(isDemoServer = false, isActive = false)); dao.deleteServer(server.id)
            previousServer?.let { dao.setActiveServer(it.id) }
            prefs.edit().apply {
                keys.forEach { key -> when (val value = previous[key]) {
                    null -> remove(key)
                    is Boolean -> putBoolean(key, value)
                    is String -> putString(key, value)
                } }
            }.commit()
        }
    }
}
