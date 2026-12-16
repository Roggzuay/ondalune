package io.github.roggzuay.ondalune

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import io.github.roggzuay.ondalune.data.source.OpenedFile
import io.github.roggzuay.ondalune.ui.viewmodel.PlayerLease
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Restyles the Your Mix hero from a long press on Home, then plays it, with real songs and settings. */
@RunWith(AndroidJUnit4::class)
class HeroStyleE2ETest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun longPressOrbitPetalsPersistsAndTapPlays() = runBlocking<Unit> {
        // A playing song's playhead never stops moving, so nothing here may wait for stillness.
        compose.mainClock.autoAdvance = false
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation
                .grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        val previous = prefs.all.toMap()
        val dao = OndaluneDatabase.getInstance(context).dao()
        val previousServer = dao.getActiveServer()
        val wav = File(context.cacheDir, "hero-style-e2e.wav").also(::writeSilence)
        val server = SubsonicServerConfig(
            id = -994, name = "Hero E2E", baseUrl = "https://example.invalid", username = "",
            passwordOrToken = "", isDemoServer = true, isActive = true
        )
        val track = SubsonicTrack(
            id = OpenedFile.PREFIX + Uri.fromFile(wav), serverId = server.id,
            title = "Hero fixture", artist = "E2E", artistId = "hero-e2e", album = "Hero fixture", albumId = "hero-e2e",
            durationSec = 60, bitRate = 1536, suffix = "WAV", samplingRate = 48_000, bitDepth = 16
        )
        var scenario: ActivityScenario<MainActivity>? = null
        var player: OndaluneViewModel? = null

        fun shown(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes(false).isNotEmpty()
        fun settle() = compose.mainClock.advanceTimeBy(2000)
        fun await(tag: String, timeoutMs: Long = 60_000) = compose.waitUntil(timeoutMs) {
            compose.mainClock.advanceTimeBy(100)
            shown(tag)
        }
        fun tapInSheet(tag: String) {
            compose.onNodeWithTag(tag).performScrollTo().performClick()
            settle()
        }
        try {
            dao.insertServer(server)
            dao.insertTracks(listOf(track))
            dao.setActiveServer(server.id)
            prefs.edit().clear()
                .putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion).putBoolean("intro_home_learns_seen", true)
                .putBoolean("intro_lyric_search_seen", true).putBoolean("cfg_initialized", true).putBoolean("cfg_seen_dock_intro", true).commit()
            OndaluneLaunchIntroTracker.markCompleted()
            scenario = ActivityScenario.launch(MainActivity::class.java)
            scenario.onActivity {
                // An earlier test's player can outlive it, with its song and its settings.
                val leased = ViewModelProvider(it)[PlayerLease::class.java].player
                leased.audioEngine.pausePlayback()
                leased.settings.reload()
                player = leased
            }

            await("home_your_mix_play")
            settle()
            assertTrue(!shown("hero_piece_5"))
            compose.onNodeWithTag("home_your_mix_play").performTouchInput { longClick() }
            await("hero_style_sheet")
            settle()
            tapInSheet("hero_layout_ORBIT")
            tapInSheet("hero_shapes_PETALS")
            compose.waitUntil(10_000) { prefs.getString("cfg_hero_shapes", null) == "PETALS" }
            clearSystemDialogs()
            instrumentation.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
            compose.waitUntil(10_000) {
                compose.mainClock.advanceTimeBy(100)
                !shown("hero_style_sheet")
            }
            assertTrue(shown("hero_piece_5"))
            assertTrue("restyling must not play", player?.audioEngine?.isPlaying?.value == false)

            scenario.recreate()
            await("hero_piece_5")
            settle()
            assertEquals("ORBIT", prefs.getString("cfg_hero_layout", null))
            assertEquals("PETALS", prefs.getString("cfg_hero_shapes", null))

            val tapped = SystemClock.elapsedRealtime()
            compose.onNodeWithTag("home_your_mix_play").performClick()
            await("now_playing_play_button", 10_000)
            val opened = SystemClock.elapsedRealtime() - tapped
            assertTrue("player opened after $opened ms", opened < 3_000)
            compose.waitUntil(10_000) { player?.audioEngine?.isPlaying?.value == true }
        } finally {
            instrumentation.runOnMainSync { player?.audioEngine?.pausePlayback() }
            scenario?.close()
            dao.deletePlayHistoryForServer(server.id)
            dao.deleteSoundProfilesForServer(server.id)
            dao.deleteTracks(server.id, listOf(track.id))
            dao.updateServer(server.copy(isDemoServer = false, isActive = false))
            dao.deleteServer(server.id)
            previousServer?.let { dao.setActiveServer(it.id) }
            prefs.edit().clear().apply {
                previous.forEach { (key, value) ->
                    when (value) {
                        is Boolean -> putBoolean(key, value)
                        is Float -> putFloat(key, value)
                        is Int -> putInt(key, value)
                        is Long -> putLong(key, value)
                        is String -> putString(key, value)
                        is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
                    }
                }
            }.commit()
            wav.delete()
        }
    }

    /** A minute of silence the real decoder can play. */
    private fun writeSilence(file: File) {
        val bytes = 48_000 * 4 * 60
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            .put("RIFF".toByteArray()).putInt(36 + bytes).put("WAVEfmt ".toByteArray())
            .putInt(16).putShort(1).putShort(2).putInt(48_000).putInt(48_000 * 4)
            .putShort(4).putShort(16).put("data".toByteArray()).putInt(bytes)
        file.outputStream().use { it.write(header.array()); it.write(ByteArray(bytes)) }
    }
}
