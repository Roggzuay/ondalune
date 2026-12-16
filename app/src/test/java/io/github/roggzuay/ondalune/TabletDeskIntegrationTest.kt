package io.github.roggzuay.ondalune

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.deviceWord
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.AlbumHeader
import io.github.roggzuay.ondalune.data.model.DockStyle
import io.github.roggzuay.ondalune.data.model.PlayerBeside
import io.github.roggzuay.ondalune.data.model.SidePanel
import io.github.roggzuay.ondalune.data.model.SidebarList
import io.github.roggzuay.ondalune.data.model.SidebarStyle
import io.github.roggzuay.ondalune.data.model.SubsonicPlaylist
import io.github.roggzuay.ondalune.data.model.TabletDesk
import io.github.roggzuay.ondalune.data.model.TabletNavPlace
import io.github.roggzuay.ondalune.data.model.TabletOptions
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import io.github.roggzuay.ondalune.ui.viewmodel.PrimaryDestination
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The whole app on a tablet, arranged every way the Tablet layout group offers. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w1280dp-h800dp-land-night-160dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabletDeskIntegrationTest : WholeAppFixture() {
    private fun arrange(options: TabletOptions) { player { settings.setPages { it.copy(tablet = options) } }; pass(1200) }
    private fun play() { player { playback.playTrack(songs[0], songs) }; pass(1500) }
    private fun desk() = player { settings.customization.value.pages.tablet }
    

    @Test fun untouchedATabletLooksAsItDid() {
        play()
        assertEquals(232f, bounds("tablet_sidebar").width + dp(24), dp(2))
        for (gone in listOf("tablet_panel", "album_side", "player_queue_beside", "nav_tab_home")) assertFalse(gone, shown(gone))
        assertTrue(shown("floating_mini_player"))
        picture("desk-classic")
    }

    @Test fun theBarCanStandAtTheBottomAndSettingsStaysInReach() {
        play(); arrange(TabletOptions(navPlace = TabletNavPlace.BOTTOM))
        assertFalse(shown("tablet_sidebar")); assertFalse(shown("navigation_rail"))
        assertTrue(shown("floating_mini_player"))
        picture("desk-bottom")
        tap("top_bar_settings_button")
        assertEquals(PrimaryDestination.SETTINGS, player { currentDestination.value })
    }

    @Test fun theBallRollsOnATabletToo() {
        play(); player { settings.setDockStyle(DockStyle.BALL) }; arrange(TabletOptions(navPlace = TabletNavPlace.BOTTOM))
        picture("desk-ball")
        tap("navigation_ball"); pass(1500)
        picture("desk-ball-open")
        tap("nav_tab_library")
        assertEquals(PrimaryDestination.LIBRARY, player { currentDestination.value })
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-port-night-160dpi") fun aTabletUprightFollowsTheBarsPlaceAndKeepsNoPanel() {
        play(); arrange(TabletOptions(panel = SidePanel.QUEUE))
        assertTrue(shown("navigation_rail")); assertFalse(shown("tablet_panel")); assertTrue(shown("floating_mini_player"))
        arrange(TabletOptions(navPlace = TabletNavPlace.BOTTOM))
        assertFalse(shown("navigation_rail"))
        picture("desk-upright-bottom")
    }

    @Test @Config(qualifiers = "w900dp-h412dp-land-night-160dpi") fun aPhoneHeldSidewaysFollowsNoneOfIt() {
        // As a tablet's backup would leave it.
        play(); arrange(TabletDesk.GALLERY.options.copy(panel = SidePanel.QUEUE, sidebarList = SidebarList.ALBUMS, sidebarOpen = false))
        assertTrue(shown("tablet_sidebar")); assertFalse(shown("tablet_panel"))
        assertEquals("open, as it always starts", 232f, bounds("tablet_sidebar").width + dp(24), dp(2))
        assertFalse("no list in it", compose.onAllNodes(SemanticsMatcher("sidebar link") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("sidebar_link_") == true }, true).fetchSemanticsNodes(false).isNotEmpty())
        tap("sidebar_toggle")
        assertFalse("folding it is for now only", desk().sidebarOpen)
        player { settings.setPages { it.copy(tablet = it.tablet.copy(sidebarOpen = true)) } }; pass(500)
        assertEquals(88f, bounds("tablet_sidebar").width + dp(24), dp(2))
    }

    @Test fun aFoldedSidebarStaysFoldedTheNextTime() {
        tap("sidebar_toggle")
        assertFalse(desk().sidebarOpen)
        assertFalse(SettingsStore(prefs).customization.value.pages.tablet.sidebarOpen)
        arrange(desk().copy(sidebarStyle = SidebarStyle.GLASS))
        picture("desk-folded-glass")
    }

    @Test fun theSidebarListsPlaylistsAndOpensThem() {
        runBlocking {
            val dao = OndaluneDatabase.getInstance(context).dao()
            for (n in 1..14) dao.insertPlaylist(SubsonicPlaylist(id = "list-$n", serverId = 5, name = "Playlist $n", comment = "", trackIdsCsv = "song-1,song-2"))
        }
        arrange(TabletOptions(sidebarStyle = SidebarStyle.GLASS, sidebarList = SidebarList.PLAYLISTS, sidebarWidth = 300))
        await("sidebar_link_list-1")
        picture("desk-playlists")
        compose.onNodeWithTag("sidebar_link_list-14").performScrollTo(); pass(400)
        val settings = bounds("sidebar_settings")
        assertTrue("Settings stays at the foot", settings.bottom <= dp(800) && settings.height > 0f)
        compose.onNodeWithTag("sidebar_link_list-14").performSemanticsAction(SemanticsActions.OnClick); pass(1200)
        compose.onNodeWithTag("sidebar_link_list-14").assertIsSelected()
        assertEquals(PrimaryDestination.PLAYLISTS, player { currentDestination.value })
    }

    @Test fun theSidebarListsRecentAlbums() {
        arrange(TabletOptions(sidebarList = SidebarList.ALBUMS))
        await("sidebar_link_album-2"); tap("sidebar_link_album-2"); await("album_detail_subscreen")
        compose.onNodeWithTag("sidebar_link_album-2").assertIsSelected()
    }

    @Test fun theNowPlayingPanelTakesTheMiniPlayersPlace() {
        arrange(TabletOptions(panel = SidePanel.PLAYER))
        assertFalse("nothing plays yet", shown("tablet_panel"))
        play()
        assertTrue(shown("tablet_panel")); assertFalse(shown("floating_mini_player"))
        covers(); picture("desk-panel-player")
        val playing = player { playback.currentTrack.value!!.id }
        tap("panel_next")
        assertFalse(playing == player { playback.currentTrack.value!!.id })
        val was = player { isPlaying.value }
        tap("panel_play"); assertEquals(!was, player { isPlaying.value })
        tap("panel_open_player"); assertTrue(player { isPlayerExpanded.value })
    }

    @Test fun theQueuePanelPlaysWhatIsTappedAndItsIconsSwitchIt() {
        play(); arrange(TabletOptions(panel = SidePanel.QUEUE, sidebarStyle = SidebarStyle.GLASS))
        assertTrue(shown("panel_queue_list")); assertTrue("the mini player has the controls", shown("floating_mini_player"))
        covers(); picture("desk-panel-queue")
        compose.onNodeWithTag("queue_remove_song-3", useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick); pass(800)
        assertFalse(player { playback.playbackQueue.value.any { it.id == "song-3" } })
        tap("panel_lyrics")
        assertEquals(SidePanel.LYRICS, desk().panel); assertTrue(shown("panel_lyrics_body"))
        picture("desk-panel-lyrics")
    }

    @Test fun thePanelStandsOppositeASidebarOnTheRightAndLeavesSettingsAlone() {
        play(); player { settings.setPages { it.copy(nav = it.nav.copy(railOnRight = true)) } }; arrange(TabletOptions(panel = SidePanel.PLAYER))
        assertTrue(bounds("tablet_panel").right < bounds("tablet_sidebar").left)
        tap("sidebar_settings")
        assertFalse(shown("tablet_panel")); assertTrue(shown("floating_mini_player"))
    }

    @Test @Config(qualifiers = "w960dp-h600dp-land-night-160dpi") fun onAShortTabletTheAlbumStaysWhileItsSongsScroll() {
        arrange(TabletOptions(albumSplit = true))
        for (header in AlbumHeader.entries) {
            player { settings.setPages { it.copy(album = it.album.with(header)) }; openAlbumDetail("album-1") }
            await("album_side"); covers()
            picture("desk-split-${header.key}")
            val side = bounds("album_side"); val songs = bounds("album_detail_subscreen")
            assertTrue("$header side by side", side.right <= songs.left + 1f)
            compose.onNodeWithTag("album_side").performTouchInput { swipeUp() }; pass(800)
            assertTrue("$header keeps a way back", shown("album_detail_back_button"))
            player { openAlbumDetail(null) }; pass(1200)
        }
    }

    @Test fun thePlayerKeepsTheQueueBesideTheCover() {
        play(); arrange(TabletOptions(playerBeside = PlayerBeside.QUEUE, playerCoverRight = true))
        player { setPlayerExpanded(true) }; await("player_queue_beside"); covers()
        picture("desk-player-queue")
        assertTrue(bounds("player_queue_beside").right <= bounds("tablet_cover_side").left + 1f)
        assertTrue("the panel-width list still has its arrows", shown("queue_move_up_song-3"))
    }

    @Test fun everyDeskOpensEveryPage() {
        play()
        for (desk in TabletDesk.entries) {
            arrange(desk.options)
            for (page in PrimaryDestination.entries) { player { selectDestination(page) }; pass(900) }
            player { selectDestination(PrimaryDestination.LIBRARY) }; pass(900); covers()
            picture("desk-${desk.name.lowercase()}-library")
        }
    }

    @Test fun anArtistPageAndAWideAlbumSitBesideThePanel() {
        play(); arrange(TabletDesk.STUDIO.options)
        player { openArtistByName("colours", "The Colours") }; await("artist_back"); covers()
        picture("desk-studio-artist")
        assertEquals("level with the sidebar", bounds("tablet_sidebar").top, bounds("tablet_panel").top, 1f)
        player { openArtistDetail(null); settings.setPages { it.copy(album = it.album.with(AlbumHeader.BANNER), tablet = it.tablet.copy(albumSplit = false)) }; openAlbumDetail("album-1") }
        await("album_banner_cover"); covers()
        picture("desk-studio-banner")
        assertTrue(bounds("album_detail_subscreen").right <= bounds("tablet_panel").left + 1f)
    }

    @Test fun onATabletTheGuideOpensWithItsLayouts() {
        player { updates.showWhatsNew() }
        await("release_intro_page_0"); pass(900)
        assertTrue(compose.onAllNodesWithText("Room to spread out", useUnmergedTree = true).fetchSemanticsNodes(false).isNotEmpty())
        picture("desk-guide")
        tap("release_intro_skip")
        assertFalse(shown("release_intro"))
    }

    /** A window made narrow, or nothing playing, gives the page its whole width back. */
    @Test @Config(qualifiers = "w700dp-h1280dp-port-night-160dpi") fun aNarrowWindowDropsThePanelAndKeepsTheMiniPlayer() {
        play(); arrange(TabletDesk.LISTENING.options)
        assertFalse(shown("tablet_panel"))
        assertTrue(shown("mini_player_play_button"))
    }

    @Test @Config(qualifiers = "ar-ldrtl-w1280dp-h800dp-land-night-160dpi") fun rightToLeftTheSidebarAndPanelSwapSides() {
        play(); arrange(TabletDesk.STUDIO.options)
        player { settings.setPages { it.copy(album = it.album.with(AlbumHeader.BANNER)) }; openAlbumDetail("album-1") }
        await("album_side"); covers()
        picture("desk-rtl")
        assertTrue(bounds("tablet_panel").right <= bounds("album_detail_subscreen").left + 1f)
        assertTrue("the header is on the side reading starts", bounds("album_side").left > bounds("tablet_panel").right)
    }

    /** The app calls the thing in your hands what it is, wherever it names it. */
    @Test fun aTabletIsCalledATablet() {
        assertEquals("tablet", deviceWord)
        assertEquals("This tablet", SourceType.LOCAL.label)
        assertFalse(textsOfEverySettingsPage().any { Regex("\\bphone\\b", RegexOption.IGNORE_CASE).containsMatchIn(it) && "a phone held sideways" !in it })
    }

    @Test @Config(qualifiers = "w412dp-h900dp-port-night-160dpi") fun aPhoneIsStillCalledAPhone() {
        assertEquals("phone", deviceWord)
        assertEquals("This phone", SourceType.LOCAL.label)
        player { selectDestination(PrimaryDestination.SETTINGS) }; pass(1000)
        assertTrue(texts().any { it == "Servers, music on this phone, library sync" })
        tap("settings_section_appearance")
        openLibraryGroup()
        assertTrue(texts().containsAll(listOf("Tiles, phone upright", "Tiles, phone sideways")))
        assertFalse(shown("group_tablet"))
    }

    /** Library page and Tablet layout show the same two numbers, and a phone's are left alone. */
    @Test fun libraryAndTabletLayoutShareTheirTiles() {
        player { settings.setPages { it.copy(library = it.library.copy(columnsPortrait = 5)) } }
        player { selectDestination(PrimaryDestination.SETTINGS) }; pass(1000)
        tap("settings_section_appearance")
        openLibraryGroup()
        assertTrue(texts().containsAll(listOf("Tiles, tablet upright", "Tiles, tablet sideways", "5 across")))
        slide("library_columns_portrait", 8)
        assertEquals(8, desk().columnsPortrait)
        assertEquals("the phone's own number", 5, pages().library.columnsPortrait)
        slide("library_columns_portrait", 0)
        assertEquals(TabletOptions.AutomaticTiles, desk().columnsPortrait)
        assertEquals("the phone's own number, still", 5, pages().library.columnsPortrait)
        assertTrue("and it doesn't show through", texts().none { it == "5 across" })
        slide("library_columns_landscape", 12)
        assertEquals(12, desk().columnsLandscape)
        reach("reset_library"); pass(300); tap("reset_library")
        assertEquals(0, desk().columnsLandscape)
    }

    private fun pages() = player { settings.customization.value.pages }
    private fun texts() = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
        .fetchSemanticsNodes(false).flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }
    private fun openLibraryGroup() { reach("group_library_page"); pass(400); tap("group_library_page"); pass(800); reach("library_columns_portrait"); pass(300) }
    private fun slide(tag: String, value: Int) {
        reach(tag); pass(300)
        val slider = SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)
        compose.onNode(slider and (hasTestTag(tag) or hasAnyAncestor(hasTestTag(tag))), useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(value.toFloat()) }
        pass(600)
    }

    /** What every category shows at its top; the list beside it is always there. */
    private fun textsOfEverySettingsPage(): List<String> {
        player { selectDestination(PrimaryDestination.SETTINGS) }; pass(1000)
        return texts() + settingsSections.flatMap { section -> reach(section); pass(300); tap(section); texts() }
    }

    @Test fun theTabletGroupChangesWhatItsMapShows() {
        player { selectDestination(PrimaryDestination.SETTINGS) }; pass(1000)
        tap("settings_section_appearance")
        reach("group_tablet"); pass(400); tap("group_tablet"); pass(800)
        reach("desk_map"); pass(400)
        picture("desk-settings")
        tap("map_panel")
        reach("tablet_panel_choice_queue"); pass(300)
        tap("tablet_panel_choice_queue")
        assertEquals(SidePanel.QUEUE, desk().panel)
        reach("desk_studio"); pass(300)
        tap("desk_studio")
        assertEquals(TabletDesk.STUDIO, TabletDesk.of(desk()))
        reach("reset_tablet"); pass(300)
        tap("reset_tablet")
        assertEquals(TabletOptions(), desk())
    }

    /** From the top down. App icon is open to begin with. */
    private val settingsSections = listOf(
        "settings_section_eq_bitrate", "settings_section_appearance", "settings_section_playback_dsp", "settings_section_lyrics",
        "settings_section_motion_artwork", "settings_section_widget_notification", "settings_section_sound_profiles",
        "settings_section_backup", "settings_section_server"
    )
}
