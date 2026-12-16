package io.github.roggzuay.ondalune

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The lyric-search intro in the real app: it appears once there is a library, its switch writes
 * the setting, and it does not come back after it has been seen.
 */
@RunWith(AndroidJUnit4::class)
class LyricIntroE2ETest {
    /**
     * How long the app is given to finish starting. Generous on purpose: a CI emulator takes
     * seconds to clear the splash screen where a desktop one takes a moment, and waiting for a
     * slow machine is not the same as asking less of the app. Everything this test asserts once
     * the app is up is unchanged.
     */
    private val AppStartMs = 60_000L

    @get:Rule val compose = createEmptyComposeRule()

    @Test fun theIntroSwitchTurnsOnCollectingAndTheIntroDoesNotReturn() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        val onboarding = prefs.getBoolean("onboarding_completed", false)
        val collecting = prefs.getBoolean("cfg_index_server_lyrics", false)
        val dao = OndaluneDatabase.getInstance(context).dao()
        val previousServer = dao.getActiveServer()
        val server = SubsonicServerConfig(
            id = -998, name = "Lyric intro E2E", baseUrl = "https://example.invalid", username = "",
            passwordOrToken = "", isDemoServer = true, isActive = true
        )
        val song = SubsonicTrack(
            id = "lyric-intro-song", serverId = server.id, title = "Test Song", artist = "Test Artist",
            artistId = "a", album = "Test Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC"
        )
        dao.insertServer(server)
        dao.insertTracks(listOf(song))
        dao.setActiveServer(server.id)
        prefs.edit()
            .putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion)
            .putBoolean("intro_home_learns_seen", true)
            .putBoolean("intro_lyric_search_seen", false)
            .putBoolean("cfg_index_server_lyrics", false)
            .commit()
        OndaluneLaunchIntroTracker.markCompleted()
        var scenario: ActivityScenario<MainActivity>? = null
        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            compose.waitUntil(AppStartMs) {
                compose.onAllNodesWithTag("lyric_intro").fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
            }
            compose.onNodeWithTag("lyric_intro_continue").performClick()
            compose.onNodeWithTag("lyric_intro_continue").performClick()
            // The page slides in. Until it has arrived the switch is composed but still moving,
            // and a tap goes to where it no longer is -- which is exactly what CI kept hitting:
            // the switch there, reading Off, and the handler never run. assertIsDisplayed is the
            // question "is it really on screen yet", so wait for that to hold before tapping.
            try {
                compose.waitUntil(AppStartMs) {
                    runCatching {
                        compose.onNodeWithTag("lyric_intro_switch").performScrollTo().assertIsDisplayed()
                    }.isSuccess
                }
            } catch (timeout: ComposeTimeoutException) {
                // Never displayed. Say where it is and how big the window is, and report what
                // scrolling to it and asserting it actually complained about -- the loop above
                // throws those away, which is why the last run said nothing.
                val node = compose.onAllNodesWithTag("lyric_intro_switch")
                    .fetchSemanticsNodes(atLeastOneRootRequired = false).firstOrNull()
                val root = runCatching { compose.onRoot().fetchSemanticsNode().size }.getOrNull()
                val scroll = runCatching { compose.onNodeWithTag("lyric_intro_switch").performScrollTo() }
                    .exceptionOrNull()?.message?.lineSequence()?.firstOrNull()
                val displayed = runCatching { compose.onNodeWithTag("lyric_intro_switch").assertIsDisplayed() }
                    .exceptionOrNull()?.message?.lineSequence()?.take(3)?.joinToString(" | ")
                throw AssertionError(
                    "The intro's switch never came on screen. " +
                        "inRoot=${node?.boundsInRoot} inWindow=${node?.boundsInWindow} " +
                        "size=${node?.size} window=$root scrollTo=$scroll displayed=$displayed",
                    timeout
                )
            }
            compose.onNodeWithTag("lyric_intro_switch").assertIsOff().performClick()
            try {
                compose.waitUntil(10_000) { prefs.getBoolean("cfg_index_server_lyrics", false) }
            } catch (timeout: ComposeTimeoutException) {
                // A bare "condition not satisfied" says nothing about why. Report what the app
                // was actually showing and holding, so a failure on a machine we cannot reach is
                // read rather than guessed at.
                val kept = prefs.all.filterKeys { it.startsWith("cfg_index") || it.startsWith("intro_") }
                val introNodes = compose.onAllNodesWithTag("lyric_intro")
                    .fetchSemanticsNodes(atLeastOneRootRequired = false).size
                val switchNodes = compose.onAllNodesWithTag("lyric_intro_switch")
                    .fetchSemanticsNodes(atLeastOneRootRequired = false).size
                val continueNodes = compose.onAllNodesWithTag("lyric_intro_continue")
                    .fetchSemanticsNodes(atLeastOneRootRequired = false).size
                // The one thing that splits what is left: what the switch itself now reads.
                // On means the tap ran the handler and the app's own state moved, so the write
                // is the problem. Off means the tap never reached the handler at all.
                val shown = compose.onAllNodesWithTag("lyric_intro_switch")
                    .fetchSemanticsNodes(atLeastOneRootRequired = false)
                    .firstOrNull()?.config?.getOrNull(SemanticsProperties.ToggleableState)
                val banner = compose.onAllNodesWithText("Collecting your server's lyrics", substring = true)
                    .fetchSemanticsNodes(atLeastOneRootRequired = false).size
                // Where the tap went, and where the window ends: a centre outside the window is a
                // tap delivered to nothing.
                val node = compose.onAllNodesWithTag("lyric_intro_switch")
                    .fetchSemanticsNodes(atLeastOneRootRequired = false).firstOrNull()
                val where = node?.boundsInRoot?.let { "(${it.left},${it.top})-(${it.right},${it.bottom})" }
                val root = runCatching { compose.onRoot().fetchSemanticsNode().size }
                    .getOrNull()?.let { "${it.width}x${it.height}" }
                throw AssertionError(
                    "Tapping the switch did not write cfg_index_server_lyrics. " +
                        "prefs=$kept intro=$introNodes switch=$switchNodes continue=$continueNodes " +
                        "switchReads=$shown banner=$banner at=$where window=$root",
                    timeout
                )
            }
            compose.onNodeWithTag("lyric_intro_switch").assertIsOn()

            compose.onNodeWithTag("lyric_intro_continue").performClick()
            compose.waitUntil(10_000) {
                compose.onAllNodesWithTag("lyric_intro").fetchSemanticsNodes(atLeastOneRootRequired = false).isEmpty()
            }
            assertTrue(prefs.getBoolean("intro_lyric_search_seen", false))
            assertTrue(prefs.getBoolean("cfg_index_server_lyrics", false))

            // Opening the app again must not show it a second time.
            scenario.close()
            scenario = ActivityScenario.launch(MainActivity::class.java)
            compose.waitUntil(AppStartMs) {
                compose.onAllNodesWithTag("top_bar_search_button").fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
            }
            compose.onNodeWithTag("lyric_intro").assertDoesNotExist()
        } finally {
            scenario?.close()
            dao.deleteTracks(server.id, listOf(song.id))
            dao.updateServer(server.copy(isDemoServer = false, isActive = false))
            dao.deleteServer(server.id)
            if (previousServer != null) dao.setActiveServer(previousServer.id)
            prefs.edit().putBoolean("onboarding_completed", onboarding)
                .putBoolean("cfg_index_server_lyrics", collecting)
                .putBoolean("intro_lyric_search_seen", true)
                .commit()
        }
    }
}
