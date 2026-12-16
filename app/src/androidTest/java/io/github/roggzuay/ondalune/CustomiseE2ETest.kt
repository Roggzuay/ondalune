package io.github.roggzuay.ondalune

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.viewmodel.PlayerLease
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Makes the app look different from the real Appearance screen, then checks it all survives a restart. */
@RunWith(AndroidJUnit4::class)
class CustomiseE2ETest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun myColourPaletteShapeMotionPersist() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        val keys = listOf(
            "onboarding_completed", "intro_home_learns_seen", "intro_lyric_search_seen", "cfg_color_seed",
            "cfg_app_color_source", "cfg_palette_style", "cfg_art_shape", "cfg_motion_style", "cfg_bg_style_v2", "cfg_seen_dock_intro", "cfg_initialized"
        )
        val previous = keys.associateWith { prefs.all[it] }
        val dao = OndaluneDatabase.getInstance(context).dao()
        val previousServer = dao.getActiveServer()
        val server = SubsonicServerConfig(
            id = -996, name = "Look E2E", baseUrl = "https://example.invalid", username = "",
            passwordOrToken = "", isDemoServer = true, isActive = true
        )
        dao.insertServer(server)
        dao.setActiveServer(server.id)
        prefs.edit().putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion)
            .putBoolean("intro_home_learns_seen", true).putBoolean("intro_lyric_search_seen", true)
            .apply { keys.filter { it.startsWith("cfg_") }.forEach(::remove) }
            // The first-run tip about the bar sits over the last group. Settings are only read once initialized.
            .putBoolean("cfg_initialized", true).putBoolean("cfg_seen_dock_intro", true).commit()
        OndaluneLaunchIntroTracker.markCompleted()
        var scenario: ActivityScenario<MainActivity>? = null

        fun tap(tag: String) {
            // Scrolling stops as soon as a row is on the page, which can be behind the bar or the mini player.
            compose.onNodeWithTag(tag).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
            compose.waitForIdle()
        }
        fun openAppearance() {
            compose.waitUntil(60_000) {
                compose.onAllNodesWithTag("top_bar_settings_button").fetchSemanticsNodes(false).isNotEmpty()
            }
            compose.onNodeWithTag("top_bar_settings_button").performClick()
            compose.waitForIdle()
            // Coming back after a restart, the section is still open.
            if (compose.onAllNodesWithTag("group_theme_header").fetchSemanticsNodes(false).isEmpty()) {
                tap("settings_section_appearance")
            }
        }
        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            scenario.onActivity {
                // An earlier test's player can outlive it, with its song and its settings.
                val player = ViewModelProvider(it)[PlayerLease::class.java].player
                player.audioEngine.pausePlayback()
                player.settings.reload()
            }
            openAppearance()
            tap("group_theme_header")
            tap("color_source_custom")
            tap("swatch_#2BB3A3")
            tap("seed_use_button")
            compose.waitUntil(10_000) { prefs.getString("cfg_color_seed", null) == "#2BB3A3" }
            tap("palette_EXPRESSIVE")
            tap("group_theme_header")
            tap("group_artwork_header")
            tap("art_COOKIE")
            tap("group_artwork_header")
            tap("group_feel_header")
            tap("motion_CALM")
            compose.waitUntil(10_000) { prefs.getString("cfg_motion_style", null) == "CALM" }
            tap("group_feel_header")
            tap("group_player_background_header")
            for (style in io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle.entries) {
                tap("player_background_${style.name}")
                compose.waitUntil(10_000) { prefs.getString("cfg_bg_style_v2", null) == style.name }
                compose.onNodeWithTag("player_background_${style.name}").assertIsSelected()
            }

            scenario.recreate()
            openAppearance()
            assertEquals("#2BB3A3", prefs.getString("cfg_color_seed", null))
            assertEquals("CUSTOM", prefs.getString("cfg_app_color_source", null))
            assertEquals("EXPRESSIVE", prefs.getString("cfg_palette_style", null))
            assertEquals("COOKIE", prefs.getString("cfg_art_shape", null))
            assertEquals("CALM", prefs.getString("cfg_motion_style", null))
            assertEquals("STARDUST", prefs.getString("cfg_bg_style_v2", null))
            tap("group_player_background_header")
            compose.onNodeWithTag("player_background_STARDUST").performScrollTo().assertIsSelected()
            tap("group_player_background_header")
            tap("group_artwork_header")
            compose.onNodeWithTag("art_COOKIE").performScrollTo().assertIsSelected()
        } finally {
            scenario?.close()
            dao.updateServer(server.copy(isDemoServer = false, isActive = false))
            dao.deleteServer(server.id)
            previousServer?.let { dao.setActiveServer(it.id) }
            prefs.edit().apply {
                keys.forEach { key ->
                    when (val value = previous[key]) {
                        null -> remove(key)
                        is Boolean -> putBoolean(key, value)
                        is String -> putString(key, value)
                    }
                }
            }.commit()
        }
    }
}
