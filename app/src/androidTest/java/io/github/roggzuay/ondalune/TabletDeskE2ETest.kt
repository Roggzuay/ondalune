package io.github.roggzuay.ondalune

import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.junit.Assert.assertTrue
import android.os.ParcelFileDescriptor
import io.github.roggzuay.ondalune.ui.viewmodel.PrimaryDestination
import io.github.roggzuay.ondalune.data.model.SidePanel
import io.github.roggzuay.ondalune.data.model.TabletDesk
import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import io.github.roggzuay.ondalune.ui.viewmodel.PlayerLease
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * The tablet layouts in the running app, on a screen made the size of a 10 inch tablet's: chosen in
 * Settings, there on every page, and still there after a restart of the screen.
 */
@RunWith(AndroidJUnit4::class)
class TabletDeskE2ETest {
    @get:Rule val compose = createEmptyComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
    private val dao = OndaluneDatabase.getInstance(context).dao()
    private var previousPrefs: Map<String, *> = emptyMap<String, Any>()
    private var previousServer: SubsonicServerConfig? = null
    private lateinit var scenario: ActivityScenario<MainActivity>
    private val server = SubsonicServerConfig(id = -992, name = "Tablet E2E", baseUrl = "https://example.invalid", username = "", passwordOrToken = "", isDemoServer = true, isActive = true)

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command)).bufferedReader().use { it.readText() }

    @Before fun setup() = runBlocking {
        shell("wm size 2560x1600"); shell("wm density 320")
        previousPrefs = prefs.all.toMap(); previousServer = dao.getActiveServer()
        dao.insertServer(server); dao.setActiveServer(server.id)
        prefs.edit().clear().putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion).putBoolean("intro_home_learns_seen", true)
            .putBoolean("intro_lyric_search_seen", true).putBoolean("cfg_initialized", true).putBoolean("cfg_seen_dock_intro", true).commit()
        OndaluneLaunchIntroTracker.markCompleted()
        if (android.os.Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        scenario = ActivityScenario.launch(MainActivity::class.java)
        withPlayer { audioEngine.pausePlayback(); settings.reload() }
        await("tablet_sidebar")
    }

    @After fun restore() = runBlocking<Unit> {
        if (::scenario.isInitialized) scenario.close()
        shell("wm size reset"); shell("wm density reset")
        // An empty demo server is filled with the demo songs when the app opens. They go with the server.
        dao.deleteTracks(server.id, dao.getTrackIdsForServer(server.id))
        dao.getPlaylistsForServerOnce(server.id).forEach { dao.deletePlaylist(it.id) }
        dao.updateServer(server.copy(isDemoServer = false, isActive = false)); dao.deleteServer(server.id)
        previousServer?.let { dao.setActiveServer(it.id) }
        prefs.edit().clear().apply {
            previousPrefs.forEach { (key, value) -> when (value) {
                is Boolean -> putBoolean(key, value); is String -> putString(key, value); is Int -> putInt(key, value)
                is Long -> putLong(key, value); is Float -> putFloat(key, value)
                is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
            } }
        }.commit()
    }

    private fun <T> withPlayer(use: OndaluneViewModel.() -> T): T {
        var result: Result<T>? = null
        scenario.onActivity { result = runCatching { ViewModelProvider(it)[PlayerLease::class.java].player.use() } }
        return result!!.getOrThrow()
    }
    private fun saved(): PlayerCustomizationSettings = SettingsStore(prefs).customization.value
    private fun shown(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes(false).isNotEmpty()
    private fun await(tag: String) = compose.waitUntil(30_000) { shown(tag) }
    private fun tap(tag: String) {
        await(tag)
        compose.onNodeWithTag(tag).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }
    private fun capture(name: String) {
        Thread.sleep(900) // covers and the sheet's slide settle before the picture
        instrumentation.uiAutomation.takeScreenshot()?.let { bitmap ->
            File(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File) ?: context.cacheDir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }

    @Test fun aChosenLayoutStandsOnEveryPageAndOutlivesARestart() {
        compose.waitUntil(60_000) { withPlayer { tracks.value.size > 2 } }
        withPlayer { playback.playTrack(tracks.value[0], tracks.value.take(3)); selectDestination(PrimaryDestination.SETTINGS) }
        await("settings_section_appearance")
        if (!shown("group_tablet")) tap("settings_section_appearance")
        tap("group_tablet_header")
        capture("tablet-layouts.png")
        tap("desk_studio")
        assertEquals(TabletDesk.STUDIO, TabletDesk.of(saved().pages.tablet))

        withPlayer { selectDestination(PrimaryDestination.HOME) }
        await("tablet_panel"); await("mini_player_play_button")
        capture("tablet-studio.png")
        // Android's own bar, with its buttons or a taskbar, keeps its place under the mini player.
        var free = 0
        scenario.onActivity { activity ->
            val root = activity.window.decorView
            free = root.height - ViewCompat.getRootWindowInsets(root)!!.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
        }
        val button = compose.onNodeWithTag("mini_player_play_button").fetchSemanticsNode().let { it.positionInWindow.y + it.size.height }
        assertTrue("play button ends at $button, Android's bar starts at $free", button <= free)
        scenario.recreate()
        await("tablet_panel")
        assertEquals(TabletDesk.STUDIO, TabletDesk.of(saved().pages.tablet))

        withPlayer { openAlbumDetail(albums.value.first().id) }
        await("album_side")
        capture("tablet-studio-album.png")

        // A choice made on the panel itself is kept too.
        // A playing song moves the player's clock 20 times a second, and the emulator never catches up
        // to rest. So it opens while the song plays, and is looked at once the song is paused.
        await("panel_player")
        compose.onNodeWithTag("panel_player").performClick()
        withPlayer { audioEngine.pausePlayback() }
        compose.waitUntil(30_000) { shown("panel_play") && !shown("mini_player_play_button") }
        assertEquals(SidePanel.PLAYER, saved().pages.tablet.panel)
    }
}
