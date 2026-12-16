package io.github.roggzuay.ondalune

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.model.ActionOptions
import io.github.roggzuay.ondalune.data.model.AlbumBackdrop
import io.github.roggzuay.ondalune.data.model.AlbumHeader
import io.github.roggzuay.ondalune.data.model.AlbumPageOptions
import io.github.roggzuay.ondalune.data.model.ArtistPart
import io.github.roggzuay.ondalune.data.model.HomeAction
import io.github.roggzuay.ondalune.data.model.HomeSection
import io.github.roggzuay.ondalune.data.model.ItemSize
import io.github.roggzuay.ondalune.data.model.LibraryShortcut
import io.github.roggzuay.ondalune.data.model.ListOptions
import io.github.roggzuay.ondalune.data.model.NavLabels
import io.github.roggzuay.ondalune.data.model.PageOptions
import io.github.roggzuay.ondalune.data.model.RowDetail
import io.github.roggzuay.ondalune.data.model.StartPage
import io.github.roggzuay.ondalune.data.model.SubsonicAlbum
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.SwipeAction
import io.github.roggzuay.ondalune.data.model.TapAction
import io.github.roggzuay.ondalune.data.model.TitlePlace
import io.github.roggzuay.ondalune.ui.components.LocalTrackActions
import io.github.roggzuay.ondalune.ui.components.TrackActions
import io.github.roggzuay.ondalune.ui.screens.AlbumDetailSubScreen
import io.github.roggzuay.ondalune.ui.screens.appearance.AlbumPageControls
import io.github.roggzuay.ondalune.ui.screens.appearance.ArtistPageControls
import io.github.roggzuay.ondalune.ui.screens.appearance.GestureControls
import io.github.roggzuay.ondalune.ui.screens.appearance.HomeRowControls
import io.github.roggzuay.ondalune.ui.screens.appearance.LibraryPageControls
import io.github.roggzuay.ondalune.ui.screens.appearance.LocalPageEditor
import io.github.roggzuay.ondalune.ui.screens.appearance.NavigationControls
import io.github.roggzuay.ondalune.ui.screens.appearance.PageEditor
import io.github.roggzuay.ondalune.ui.screens.appearance.SongRowControls
import io.github.roggzuay.ondalune.ui.theme.OndaluneExpressiveTheme
import io.github.roggzuay.ondalune.ui.theme.styleSpec
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy

/** Each control, through the real settings and the real style, to what a restart reads back and what the page shows. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class PageControlsIntegrationTest {
    @get:Rule val compose = createComposeRule()
    private val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences("page_controls", Context.MODE_PRIVATE)
    private lateinit var store: SettingsStore
    private val song = SubsonicTrack(
        id = "s1", serverId = 1, title = "Blue Monday", artist = "New Order", artistId = "a1", album = "Substance", albumId = "al1",
        durationSec = 449, bitRate = 1000, suffix = "FLAC", trackNumber = 4, year = 1983, genre = "Synth-pop", bpm = 130
    )
    private val album = SubsonicAlbum("al1", 1, "Substance", "New Order", "a1", 1, 449, 1987, "Synth-pop", false, "https://example.invalid/c.jpg")

    /** Writes down which songs were sent where. */
    private val calls = mutableListOf<String>()
    private val actions = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(TrackActions::class.java)) { self, method, args ->
        when {
            method.name == "equals" -> self === args[0]
            method.name == "hashCode" -> 1
            method.returnType == List::class.java -> emptyList<Any>()
            method.name == "setFavourite" -> { calls += "setFavourite ${(args[0] as List<*>).map { (it as SubsonicTrack).id }} ${args[1]}"; null }
            else -> null
        }
    } as TrackActions

    @Before fun setup() {
        prefs.edit().clear().putBoolean("cfg_initialized", true).commit()
        store = SettingsStore(prefs)
    }

    private fun show(content: @Composable (PageEditor) -> Unit) = compose.setContent {
        val settings by store.customization.collectAsState()
        val editor = PageEditor(settings.pages, settings.showCodecBadgesInLists, song, store::setPages, store::setCodecBadgesInLists)
        OndaluneExpressiveTheme(spec = settings.styleSpec()) { CompositionLocalProvider(LocalPageEditor provides editor) { content(editor) } }
    }

    private fun controls(content: @Composable (PageEditor) -> Unit) = show { Column(Modifier.verticalScroll(rememberScrollState())) { content(it) } }

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.waitForIdle()
    }

    private fun slide(tag: String, to: Int) {
        val slider = SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)
        compose.onNode(slider and (hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag))), useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(to.toFloat()) }
        compose.waitForIdle()
    }

    /** What a restart would read, after checking it's what is in use now. */
    private fun saved(): PageOptions {
        compose.waitForIdle()
        val reread = SettingsStore(prefs).customization.value
        assertEquals(store.customization.value, reread)
        return reread.pages
    }

    @Test fun navigationControlsAreSavedAndReset() {
        controls { NavigationControls(it) }
        tap("nav_labels_never")
        slide("nav_transparency", 80)
        tap("toggle_nav_search")
        tap("toggle_rail_right")
        saved().nav.let {
            assertEquals(NavLabels.NEVER, it.labels)
            assertEquals(80, it.transparency)
            assertTrue(it.railOnRight && !it.searchButton)
        }
        tap("reset_nav")
        assertEquals(PageOptions(), saved())
    }

    @Test fun libraryTabsMoveAndTheLastListStays() {
        controls { LibraryPageControls(it) }
        tap("library_tabs_songs_up")
        assertEquals(listOf(LibraryShortcut.ALBUMS, LibraryShortcut.GENRES, LibraryShortcut.SONGS, LibraryShortcut.FOLDERS), saved().library.tabs)
        tap("library_tabs_artists_switch")
        for (key in listOf("albums", "genres", "folders")) tap("library_tabs_${key}_switch")
        assertEquals(listOf(LibraryShortcut.SONGS, LibraryShortcut.ARTISTS), saved().library.tabs)
        compose.onNodeWithTag("library_tabs_songs_switch").performScrollTo().assertIsNotEnabled()
        slide("library_columns_portrait", 5)
        tap("library_spacing_airy")
        assertEquals(5, saved().library.columnsPortrait)
        assertEquals(5, saved().library.columns(411f, landscape = false))
        tap("reset_library")
        assertEquals(PageOptions(), saved())
    }

    @Test fun theSampleRowShowsTheDetailsChosen() {
        controls { SongRowControls(it) }
        compose.onNodeWithText("7:29", substring = true, useUnmergedTree = true).assertExists()
        tap("list_detail_bpm")
        tap("list_second_detail_year")
        compose.onNodeWithText("130 BPM • 1983", useUnmergedTree = true).assertExists()
        assertEquals(ListOptions(detail = RowDetail.BPM, secondDetail = RowDetail.YEAR), saved().lists)
        tap("toggle_codec_badges")
        assertTrue(!store.customization.value.showCodecBadgesInLists)
        slide("list_lines", 1)
        compose.onNodeWithText("New Order", substring = true, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("list_detail").assertDoesNotExist()
        tap("reset_lists")
        assertEquals(PageOptions(), saved())
        assertTrue(store.customization.value.showCodecBadgesInLists)
    }

    @Test fun albumControlsAreSavedAndReset() {
        controls { AlbumPageControls(it) }
        tap("album_header_tile_poster")
        tap("album_cover_large")
        assertEquals("a poster centres its title", TitlePlace.CENTRE, saved().album.titlePlace)
        tap("album_title_start")
        tap("album_header_tile_banner")
        tap("album_header_tile_poster")
        assertEquals("banner and back starts again from the usual", TitlePlace.CENTRE, saved().album.titlePlace)
        tap("toggle_album_bold")
        slide("album_dim", 20)
        tap("toggle_album_favourite")
        tap("toggle_album_numbers")
        tap("album_backdrop_plain")
        assertEquals(
            AlbumPageOptions(AlbumHeader.POSTER, ItemSize.LARGE, TitlePlace.CENTRE, true, AlbumBackdrop.PLAIN, 20, true, false),
            saved().album
        )
        compose.onNodeWithTag("album_dim").assertDoesNotExist()
        tap("reset_album")
        assertEquals(PageOptions(), saved())
    }

    @Test fun theAlbumPageTakesEachHeaderAndItsOtherOptions() {
        show {
            CompositionLocalProvider(LocalTrackActions provides actions) {
                AlbumDetailSubScreen(album, listOf(song), null, false, onBack = {}, onPlayAll = {}, onShuffleAll = {}, onPlayTrack = {}, onToggleStar = {})
            }
        }
        fun count(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().size
        assertEquals(listOf(1, 0, 0), listOf("album_hero_glass", "album_header_poster", "album_header_banner").map(::count))
        assertEquals(0, count("album_favourite_button"))
        for ((header, tag) in listOf(AlbumHeader.POSTER to "album_header_poster", AlbumHeader.BANNER to "album_header_banner")) {
            compose.runOnIdle { store.setPages { it.copy(album = it.album.copy(header = header, favouriteButton = true)) } }
            compose.waitForIdle()
            assertEquals("$header", 1, count(tag))
            assertEquals("$header", 0, count("album_hero_glass"))
            assertEquals("$header", 1, count("album_favourite_button"))
            assertEquals("$header", 1, count("album_customize_button"))
        }
        compose.onNodeWithTag("album_favourite_button", useUnmergedTree = true).performClick()
        compose.runOnIdle { assertEquals("every song on the album", listOf("setFavourite [s1] true"), calls) }
    }

    @Test fun artistPartsMoveHideAndCanAllGo() {
        controls { ArtistPageControls(it) }
        tap("artist_parts_popular_up")
        tap("artist_parts_about_switch")
        slide("artist_height", 70)
        assertEquals(listOf(ArtistPart.POPULAR, ArtistPart.LATEST, ArtistPart.ALBUMS, ArtistPart.SINGLES, ArtistPart.SIMILAR), saved().artist.parts)
        assertEquals(70, saved().artist.headerHeight)
        tap("reset_artist")
        assertEquals(PageOptions(), saved())
    }

    @Test fun gesturesAreSavedAndReset() {
        controls { GestureControls(it) }
        tap("action_tap_queue")
        tap("action_hold_select")
        tap("action_swipe_right_none")
        tap("action_swipe_left_download")
        tap("toggle_expand_player")
        tap("action_start_library")
        saved().actions.let {
            assertEquals(TapAction.QUEUE, it.tap)
            assertEquals(SwipeAction.NONE to SwipeAction.DOWNLOAD, it.swipeRight to it.swipeLeft)
            assertTrue(it.expandPlayer)
            assertEquals(StartPage.LIBRARY, it.startPage)
        }
        tap("reset_actions")
        assertEquals(ActionOptions(), saved().actions)
    }

    @Test fun quickActionsStopAtTheirLimit() {
        controls { HomeRowControls(HomeSection.QUICK_ACTIONS, it) }
        tap("quick_actions_rediscover_switch")
        assertEquals(6, saved().home.quickActions.size)
        compose.onNodeWithTag("quick_actions_favourites_switch").performScrollTo().assertIsNotEnabled()
        tap("quick_actions_history_switch")
        tap("quick_actions_favourites_switch")
        assertEquals(listOf(HomeAction.REDISCOVER, HomeAction.FAVOURITES), saved().home.quickActions.takeLast(2))
    }

    @Test fun oneHomeRowChangesWithoutTheOthers() {
        controls { HomeRowControls(HomeSection.TOP_ARTISTS, it) }
        slide("home_row_top_artists_items", 6)
        tap("home_row_top_artists_size_large")
        saved().home.let {
            assertEquals(setOf(HomeSection.TOP_ARTISTS), it.rows.keys)
            assertEquals(6 to ItemSize.LARGE, it.row(HomeSection.TOP_ARTISTS).let { row -> row.items to row.size })
        }
    }
}
