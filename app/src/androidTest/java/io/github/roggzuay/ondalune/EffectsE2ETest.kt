package io.github.roggzuay.ondalune

import android.content.Context
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.recipe.RecipeCodec
import io.github.roggzuay.ondalune.data.recipe.RecipeResult
import io.github.roggzuay.ondalune.data.recipe.RecipeSound
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises the real settings entry, effect edits, selective reset and durable live sound. */
@RunWith(AndroidJUnit4::class)
class EffectsE2ETest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun effectEditsAndSelectiveResetPersistAfterRecreation() = runBlocking<Unit> {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(
                context.packageName, android.Manifest.permission.POST_NOTIFICATIONS
            )
        }
        val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        val keys = listOf(
            "onboarding_completed", "intro_home_learns_seen", "intro_lyric_search_seen",
            "eq_bands", "eq_preset", "eq_bass", "eq_treble", "dsp_recipe", "sound_live"
        )
        val previous = keys.associateWith { prefs.all[it] }
        val dao = OndaluneDatabase.getInstance(context).dao()
        val previousServer = dao.getActiveServer()
        val server = SubsonicServerConfig(
            id = -996, name = "Effects E2E", baseUrl = "https://example.invalid", username = "",
            passwordOrToken = "", isDemoServer = true, isActive = true
        )
        dao.insertServer(server)
        dao.setActiveServer(server.id)
        prefs.edit().putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion)
            .putBoolean("intro_home_learns_seen", true).putBoolean("intro_lyric_search_seen", true)
            .putString("eq_bands", "0.0,0.0,0.0,0.0,0.0").putString("eq_preset", "FLAT_STUDIO")
            .putFloat("eq_bass", 0f).putFloat("eq_treble", 0f)
            .remove("dsp_recipe").remove("sound_live").commit()
        OndaluneLaunchIntroTracker.markCompleted()
        var scenario: ActivityScenario<MainActivity>? = null

        fun persisted(): RecipeSound? = prefs.getString("sound_live", null)?.let {
            (RecipeCodec.decode(it) as? RecipeResult.Ok)?.recipe?.sound
        }
        fun openLab() {
            compose.waitUntil(60_000) {
                compose.onAllNodesWithTag("top_bar_settings_button").fetchSemanticsNodes(false).isNotEmpty()
            }
            compose.onNodeWithTag("top_bar_settings_button").performClick()
            compose.onNodeWithTag("settings_section_eq_bitrate").performScrollTo().performClick()
            compose.onNodeWithTag("settings_open_sonic_lab_button").performScrollTo().performClick()
            compose.onNodeWithTag("sonic_lab_modal_sheet").assertExists()
            compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex) and
                SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and
                hasAnyAncestor(hasTestTag("sonic_lab_modal_sheet")))
                .performScrollToNode(hasTestTag("effect_filter_card"))
        }
        fun node(tag: String) = compose.onNodeWithTag(tag).performScrollTo()
        fun expand(effect: String) {
            val header = node("effect_${effect}_expand")
            if (header.fetchSemanticsNode().config[SemanticsProperties.StateDescription] != "Expanded") {
                header.performClick()
            }
        }

        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            openLab()
            expand("filter")
            node("effect_filter_enable").assertIsOff().performClick()
            node("effect_filter_cutoff").performSemanticsAction(SemanticsActions.SetProgress) { it(.5f) }
            compose.waitUntil(10_000) { persisted()?.filter?.cutoffHz?.let { kotlin.math.abs(it - 632.4555f) < .01f } == true }
            assertEquals(632.4555f, persisted()!!.filter!!.cutoffHz, .01f)

            expand("echo")
            node("effect_echo_enable").assertIsOff().performClick()
            compose.waitUntil(10_000) { persisted()?.echo != null }
            val echo = persisted()!!.echo!!
            node("effect_filter_reset").performClick()
            compose.waitUntil(10_000) { persisted()?.let { it.filter == null && it.echo == echo } == true }
            assertNull(persisted()!!.filter)
            assertEquals(echo, persisted()!!.echo)

            compose.onNodeWithTag("close_sonic_lab_button").performClick()
            scenario.recreate()
            openLab()
            expand("filter")
            node("effect_filter_enable").assertIsOff()
            expand("echo")
            node("effect_echo_enable").assertIsOn()
            node("effect_echo_feedback").assertRangeInfoEquals(ProgressBarRangeInfo(echo.feedback, 0f..0.9f))
            node("effect_echo_mix").assertRangeInfoEquals(ProgressBarRangeInfo(echo.mix, 0f..1f))
            val restored = persisted()!!
            assertNull(restored.filter)
            assertNotNull(restored.echo)
            assertEquals(echo, restored.echo)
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
                        is Float -> putFloat(key, value)
                        is String -> putString(key, value)
                    }
                }
            }.commit()
        }
    }
}
