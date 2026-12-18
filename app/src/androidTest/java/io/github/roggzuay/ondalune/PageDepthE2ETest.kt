package io.github.roggzuay.ondalune

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.click
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.AlbumHeader
import io.github.roggzuay.ondalune.data.model.ArtistPart
import io.github.roggzuay.ondalune.data.model.LibraryShortcut
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.viewmodel.LibraryFilterTab
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import io.github.roggzuay.ondalune.ui.viewmodel.PlayerLease
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Each page customized from the page itself, in the running app, and still so after a restart of the screen. */
@RunWith(AndroidJUnit4::class)
class PageDepthE2ETest {
    @get:Rule val compose = createEmptyComposeRule()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
    private val dao = OndaluneDatabase.getInstance(context).dao()
    private var previousPrefs: Map<String, *> = emptyMap<String, Any>()
    private var previousServer: SubsonicServerConfig? = null
    private lateinit var scenario: ActivityScenario<MainActivity>
    private val server = SubsonicServerConfig(id = -993, name = "Pages E2E", baseUrl = "https://example.invalid", username = "", passwordOrToken = "", isDemoServer = true, isActive = true)

    @Before fun setup() = runBlocking {
        previousPrefs = prefs.all.toMap(); previousServer = dao.getActiveServer()
        dao.insertServer(server); dao.setActiveServer(server.id)
        prefs.edit().clear().putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion).putBoolean("intro_home_learns_seen", true)
            .putBoolean("intro_lyric_search_seen", true).putBoolean("cfg_initialized", true).putBoolean("cfg_seen_dock_intro", true).commit()
        OndaluneLaunchIntroTracker.markCompleted()
        if (android.os.Build.VERSION.SDK_INT >= 33) instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
        scenario = ActivityScenario.launch(MainActivity::class.java)
        withPlayer { audioEngine.pausePlayback(); settings.reload() }
        compose.waitUntil(60_000) { compose.onAllNodesWithTag("top_bar_settings_button").fetchSemanticsNodes(false).isNotEmpty() }
    }

    @After fun restore() = runBlocking<Unit> {
        scenario.close()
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
    private fun gone(tag: String) = compose.waitUntil(10_000) { !shown(tag) }
    private fun tap(tag: String) {
        await(tag)
        compose.onNodeWithTag(tag).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
    }
    private fun press(tag: String) { await(tag); compose.onNodeWithTag(tag).performClick(); compose.waitForIdle() }
    private fun slide(tag: String, to: Int) {
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress).let { it.and(hasTestTag(tag).or(hasAnyAncestor(hasTestTag(tag)))) }, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(to.toFloat()) }
        compose.waitForIdle()
    }
    private fun back() { clearSystemDialogs(); instrumentation.uiAutomation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK); compose.waitForIdle() }
    private fun capture(name: String) {
        Thread.sleep(900) // covers and the sheet's slide settle before the picture
        instrumentation.uiAutomation.takeScreenshot()?.let { bitmap ->
            File(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")?.let(::File) ?: context.cacheDir, name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
        }
    }

    @Test fun albumPageChangesUnderItsOwnSheetAndStaysChanged() {
        compose.waitUntil(60_000) { withPlayer { albums.value.isNotEmpty() } }
        withPlayer { openAlbumDetail(albums.value.first().id) }
        await("album_customize_button")
        capture("album-card.png")
        press("album_customize_button")
        tap("album_header_tile_poster")
        await("album_header_poster")
        assertEquals(AlbumHeader.POSTER, saved().pages.album.header)
        capture("album-poster-sheet.png")
        tap("toggle_album_favourite")
        back(); gone("customize_album_sheet")
        await("album_favourite_button")
        capture("album-poster.png")
        press("album_customize_button")
        tap("album_header_tile_banner")
        tap("album_backdrop_sharp")
        back(); gone("customize_album_sheet")
        capture("album-banner-sharp.png")
        scenario.recreate()
        await("album_header_banner")
        assertEquals(AlbumHeader.BANNER, saved().pages.album.header)
    }

    /** A finger on the tile, not a click sent to it: after a pull up, every tap once moved the sheet and pressed nothing. */
    private fun finger(tag: String) { await(tag); compose.onNodeWithTag(tag).performTouchInput { click() }; compose.waitForIdle() }

    @Test fun albumSheetTakesTapsAfterAFingerPullsItUp() {
        compose.waitUntil(60_000) { withPlayer { albums.value.isNotEmpty() } }
        withPlayer { openAlbumDetail(albums.value.first().id) }
        press("album_customize_button")
        await("customize_album_sheet")
        val sheet = compose.onNodeWithTag("customize_album_sheet")
        sheet.performTouchInput { swipeUp(startY = 600f, endY = -500f, durationMillis = 300) }
        compose.waitForIdle()
        finger("album_header_tile_banner")
        compose.waitUntil(5_000) { saved().pages.album.header == AlbumHeader.BANNER }
        finger("toggle_album_bold")
        compose.waitUntil(5_000) { saved().pages.album.boldTitle }
        // Down a little, then a quick flick back up.
        sheet.performTouchInput { swipeDown(startY = 200f, endY = 700f, durationMillis = 250) }
        compose.waitForIdle()
        sheet.performTouchInput { swipeUp(startY = 900f, endY = -600f, durationMillis = 80) }
        compose.waitForIdle()
        finger("album_header_tile_poster")
        compose.waitUntil(5_000) { saved().pages.album.header == AlbumHeader.POSTER }
        capture("album-sheet-pulled-up.png")
    }

    @Test fun artistPageTakesItsOrderAndHeight() {
        compose.waitUntil(60_000) { withPlayer { artists.value.isNotEmpty() } }
        withPlayer { artists.value.first().let { openArtistByName(it.id, it.name) } }
        await("artist_customize_button")
        capture("artist-usual.png")
        press("artist_customize_button")
        tap("artist_parts_albums_up")
        tap("artist_parts_albums_up")
        slide("artist_height", 65)
        tap("artist_title_centre")
        back(); gone("customize_artist_sheet")
        capture("artist-changed.png")
        scenario.recreate()
        await("artist_customize_button")
        assertEquals(ArtistPart.ALBUMS, saved().pages.artist.parts.first())
        assertEquals(65, saved().pages.artist.headerHeight)
    }

    @Test fun libraryTabsAndColumnsChangeFromItsViewMenu() {
        press("nav_tab_library")
        await("library_tab_albums")
        // Standing on the very tab about to be taken away.
        press("library_tab_folders")
        press("library_view_mode_menu_button")
        press("library_customize_button")
        tap("library_tabs_folders_switch")
        compose.waitUntil(10_000) { withPlayer { libraryFilterTab.value == LibraryFilterTab.ALBUMS } }
        slide("library_columns_portrait", 4)
        capture("library-sheet.png")
        back(); gone("customize_library_sheet")
        gone("library_tab_folders")
        capture("library-changed.png")
        scenario.recreate()
        press("nav_tab_library")
        await("library_tab_albums")
        assertEquals(false, shown("library_tab_folders"))
        assertEquals(listOf(LibraryShortcut.ALBUMS, LibraryShortcut.GENRES, LibraryShortcut.SONGS), saved().pages.library.tabs)
        assertEquals(4, saved().pages.library.columnsPortrait)
    }

    @Test fun remixLocksAReelDressesTheAppAndUndoes() {
        val before = saved()
        press("top_bar_settings_button")
        if (!shown("themes_panel")) tap("settings_section_appearance")
        tap("theme_remix")
        tap("remix_lock_hero")
        tap("remix_spin"); tap("remix_spin")
        assertEquals("a spin only changes the sheet", before, saved())
        capture("remix.png")
        tap("remix_use")
        gone("remix_sheet")
        val after = saved()
        assertNotEquals(before.headerFont, after.headerFont)
        assertNotEquals(before.colorSeedHex, after.colorSeedHex)
        assertEquals("the locked reel", before.heroLayout, after.heroLayout)
        capture("remix-used.png")
        scenario.recreate(); compose.waitForIdle()
        assertEquals(after, saved())
        withPlayer { themeController.undo() }
        assertEquals(before, saved())
    }
}
