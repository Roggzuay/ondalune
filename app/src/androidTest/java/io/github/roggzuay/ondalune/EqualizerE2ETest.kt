package io.github.roggzuay.ondalune

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Drives the real settings entry and sliders, then checks what survives an activity restart. */
@RunWith(AndroidJUnit4::class)
class EqualizerE2ETest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun twelveDbBoostsAndCutsPersistFromTheSoundLab() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // A song left playing by an earlier test makes the shell ask for notifications, and the
        // system dialog would cover the settings button. Grant it first, as the other E2E tests do.
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        val keys =listOf("onboarding_completed", "intro_home_learns_seen", "intro_lyric_search_seen", "eq_bands", "eq_preset")
        val previous = keys.associateWith { prefs.all[it] }
        val dao = OndaluneDatabase.getInstance(context).dao()
        val previousServer = dao.getActiveServer()
        val server = SubsonicServerConfig(
            id = -997, name = "EQ E2E", baseUrl = "https://example.invalid", username = "",
            passwordOrToken = "", isDemoServer = true, isActive = true
        )
        dao.insertServer(server)
        dao.setActiveServer(server.id)
        prefs.edit().putBoolean("onboarding_completed", true)
            .putBoolean("intro_home_learns_seen", true).putBoolean("intro_lyric_search_seen", true)
            .putString("eq_bands", "0.0,0.0,0.0,0.0,0.0").putString("eq_preset", "FLAT_STUDIO").commit()
        OndaluneLaunchIntroTracker.markCompleted()
        var scenario: ActivityScenario<MainActivity>? = null

        fun openLab() {
            compose.waitUntil(60_000) {
                compose.onAllNodesWithTag("top_bar_settings_button").fetchSemanticsNodes(false).isNotEmpty()
            }
            compose.onNodeWithTag("top_bar_settings_button").performClick()
            compose.onNodeWithTag("settings_section_eq_bitrate").performScrollTo().performClick()
            compose.onNodeWithTag("settings_open_sonic_lab_button").performScrollTo().performClick()
            compose.onNodeWithTag("sonic_lab_modal_sheet").assertExists()
        }
        fun slider(label: String): SemanticsNodeInteraction {
            compose.onNodeWithText(label).performScrollTo()
            val index = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz").indexOf(label)
            return compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
                .assertCountEquals(5)[index]
        }
        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            openLab()
            slider("230Hz").performSemanticsAction(SemanticsActions.SetProgress) { it(12f) }
            slider("3.6kHz").performSemanticsAction(SemanticsActions.SetProgress) { it(-12f) }
            compose.waitUntil(10_000) { prefs.getString("eq_bands", "") == "0.0,12.0,0.0,-12.0,0.0" }
            assertEquals("0.0,12.0,0.0,-12.0,0.0", prefs.getString("eq_bands", ""))
            compose.onNodeWithContentDescription("Close Equalizer").performClick()
            scenario.recreate()
            openLab()
            slider("230Hz").assertRangeInfoEquals(androidx.compose.ui.semantics.ProgressBarRangeInfo(12f, -12f..12f))
            slider("3.6kHz").assertRangeInfoEquals(androidx.compose.ui.semantics.ProgressBarRangeInfo(-12f, -12f..12f))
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
