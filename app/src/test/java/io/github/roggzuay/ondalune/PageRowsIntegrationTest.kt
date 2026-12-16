package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.ActionOptions
import io.github.roggzuay.ondalune.data.model.AlbumHeader
import io.github.roggzuay.ondalune.data.model.AlbumPageOptions
import io.github.roggzuay.ondalune.data.model.ArtistPageOptions
import io.github.roggzuay.ondalune.data.model.ArtistPart
import io.github.roggzuay.ondalune.data.model.DockStyle
import io.github.roggzuay.ondalune.data.model.HomeRow
import io.github.roggzuay.ondalune.data.model.ItemSize
import io.github.roggzuay.ondalune.data.model.ListOptions
import io.github.roggzuay.ondalune.data.model.LongPressAction
import io.github.roggzuay.ondalune.data.model.NavLabels
import io.github.roggzuay.ondalune.data.model.NavOptions
import io.github.roggzuay.ondalune.data.model.PageOptions
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.data.model.SubsonicAlbum
import io.github.roggzuay.ondalune.data.model.SubsonicArtist
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.SwipeAction
import io.github.roggzuay.ondalune.data.model.TapAction
import io.github.roggzuay.ondalune.ui.components.ExpressiveNavItem
import io.github.roggzuay.ondalune.ui.components.ExpressiveNavigationDock
import io.github.roggzuay.ondalune.ui.components.LocalTrackActions
import io.github.roggzuay.ondalune.ui.components.TrackActions
import io.github.roggzuay.ondalune.ui.screens.AlbumDetailSubScreen
import io.github.roggzuay.ondalune.ui.screens.ArtistDetailSubScreen
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelves
import io.github.roggzuay.ondalune.ui.screens.TopArtistsShelf
import io.github.roggzuay.ondalune.ui.screens.TrackExpressiveRow
import io.github.roggzuay.ondalune.ui.theme.OndaluneExpressiveTheme
import io.github.roggzuay.ondalune.ui.theme.styleSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy

/** What the pages do with their options: the bar, a song row, album headers, an artist's order and a Home row. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class PageRowsIntegrationTest {
    @get:Rule val compose = createComposeRule()
    private var pages by mutableStateOf(PageOptions())
    private val calls = mutableListOf<String>()
    private val actions = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(TrackActions::class.java)) { self, method, args ->
        when {
            method.name == "equals" -> self === args[0]
            method.name == "hashCode" -> 1
            method.returnType == List::class.java -> emptyList<Any>()
            else -> { calls += method.name; null }
        }
    } as TrackActions
    private val song = SubsonicTrack(
        id = "s1", serverId = 1, title = "Blue Monday", artist = "New Order", artistId = "a1", album = "Substance", albumId = "al1",
        durationSec = 449, bitRate = 1000, suffix = "FLAC", playCount = 9
    )

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) = compose.setContent {
        OndaluneExpressiveTheme(spec = PlayerCustomizationSettings(pages = pages).styleSpec()) {
            CompositionLocalProvider(LocalTrackActions provides actions, LocalDensity provides Density(LocalDensity.current.density, fontScale)) { content() }
        }
    }

    @Test fun barLabelsFollowTheirSettingAndStaySpoken() {
        val names = listOf("Home", "Library", "Favourites")
        show { ExpressiveNavigationDock(names.map { ExpressiveNavItem(it, it, Icons.Filled.Home, Icons.Filled.Home, "nav_$it") }, "Home", DockStyle.STATIC, onSelect = {}) }
        fun written() = names.filter { compose.onAllNodesWithText(it, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        for ((labels, seen) in listOf(NavLabels.ALWAYS to names, NavLabels.SELECTED to listOf("Home"), NavLabels.NEVER to emptyList())) {
            compose.runOnIdle { pages = pages.copy(nav = NavOptions(labels = labels)) }
            compose.waitForIdle()
            assertEquals("$labels", seen, written())
            for (name in names - seen.toSet()) assertTrue(name, compose.onAllNodesWithContentDescription(name).fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test fun eachGestureOnARowDoesOnlyWhatItWasGiven() {
        var played = 0; var hearts = 0
        show { Column { TrackExpressiveRow(song, isCurrent = false, isPlaying = false, onPlay = { played++ }, onToggleStar = { hearts++ }) } }
        fun gestures(options: ActionOptions) { compose.runOnIdle { pages = pages.copy(actions = options); calls.clear() }; compose.waitForIdle() }
        fun swipe(right: Boolean) { compose.onNodeWithTag("track_row_s1").performTouchInput { if (right) swipeRight() else swipeLeft() }; compose.waitForIdle() }

        compose.onNodeWithTag("track_row_s1").performClick(); swipe(right = true); swipe(right = false)
        assertEquals("as it always was", Triple(1, 1, listOf("playNext")), Triple(played, hearts, calls.toList()))

        gestures(ActionOptions(tap = TapAction.QUEUE, swipeRight = SwipeAction.PLAY_NEXT, swipeLeft = SwipeAction.QUEUE))
        compose.onNodeWithTag("track_row_s1").performClick(); swipe(right = true); swipe(right = false)
        assertEquals(Triple(1, 1, listOf("addToQueue", "playNext", "addToQueue")), Triple(played, hearts, calls.toList()))

        gestures(ActionOptions(swipeRight = SwipeAction.NONE, swipeLeft = SwipeAction.NONE))
        swipe(right = true); swipe(right = false)
        assertEquals("both off", Triple(1, 1, emptyList<String>()), Triple(played, hearts, calls.toList()))

        gestures(ActionOptions(longPress = LongPressAction.OPTIONS, tap = TapAction.OPTIONS))
        compose.onNodeWithTag("track_row_s1").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("option_play").performClick()
        compose.waitForIdle()
        assertEquals("Play is in the menu when a tap isn't it", 2, played)
    }

    @Test fun aSwipeActsOnceWhenTheFingerLiftsAndDraggingBackCallsItOff() {
        var hearts = 0
        show { Column { TrackExpressiveRow(song, isCurrent = false, isPlaying = false, onPlay = {}, onToggleStar = { hearts++ }) } }
        val row = compose.onNodeWithTag("track_row_s1")
        row.performTouchInput { down(centerLeft + Offset(20f, 0f)); repeat(20) { moveBy(Offset(12f, 0f)) } }
        compose.waitForIdle()
        assertEquals("not while it is still held", 0, hearts)
        row.performTouchInput { up() }
        compose.waitForIdle()
        assertEquals(1, hearts)
        row.performTouchInput { down(centerLeft + Offset(20f, 0f)); repeat(20) { moveBy(Offset(12f, 0f)) }; repeat(20) { moveBy(Offset(-12f, 0f)) }; advanceEventTime(300); up() }
        compose.waitForIdle()
        assertEquals("dragged back", 1, hearts)
        repeat(3) { row.performTouchInput { swipeRight() }; compose.waitForIdle() }
        assertEquals("each new swipe counts once", 4, hearts)
    }

    @Test fun theHeartAndLinesLeaveARowWhenAsked() {
        show { Column { TrackExpressiveRow(song, isCurrent = false, isPlaying = false, onPlay = {}, onToggleStar = {}) } }
        val heart = SemanticsMatcher("a heart") { node -> node.config.any { (_, value) -> value.toString().contains("avourite") } }
        assertEquals(1, compose.onAllNodes(heart, useUnmergedTree = true).fetchSemanticsNodes().size)
        val tall = compose.onNodeWithTag("track_row_s1").fetchSemanticsNode().size.height
        compose.runOnIdle { pages = pages.copy(lists = ListOptions(lines = 1, heart = false, coverSize = ItemSize.SMALL)) }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodes(heart, useUnmergedTree = true).fetchSemanticsNodes().size)
        assertTrue(compose.onNodeWithTag("track_row_s1").fetchSemanticsNode().size.height < tall)
    }

    @Test fun everyHeaderHoldsALongTitleInLargeTextAndStillPlays() {
        val album = SubsonicAlbum("al1", 1, "The Rise and Fall of a Very Long Album Title That Never Ends", "An Artist With Quite a Name", "a1", 1, 449, 1987, "Art rock", false, "https://example.invalid/c.jpg")
        var played = 0; var shuffled = 0; var back = 0
        show(fontScale = 1.6f) {
            Box(Modifier.width(360.dp)) {
                AlbumDetailSubScreen(album, listOf(song), null, false, onBack = { back++ }, onPlayAll = { played++ }, onShuffleAll = { shuffled++ }, onPlayTrack = {}, onToggleStar = {})
            }
        }
        for ((index, header) in AlbumHeader.entries.withIndex()) for (size in ItemSize.entries) {
            compose.runOnIdle { pages = pages.copy(album = AlbumPageOptions(header = header, coverSize = size)) }
            compose.waitForIdle()
            val title = compose.onNodeWithText(album.name, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue("$header $size $title", title.left >= 0f && title.right <= with(compose.density) { 360.dp.toPx() } && title.height > 0f)
            if (size == ItemSize.NORMAL) {
                compose.onNodeWithTag("album_detail_subscreen").performScrollToNode(hasTestTag("hero_play_album_button"))
                compose.onNodeWithTag("hero_play_album_button").assertIsDisplayed().performClick()
                compose.onNodeWithContentDescription("Shuffle Album").performClick()
                compose.onNodeWithTag("album_detail_subscreen").performScrollToNode(hasTestTag("album_detail_back_button"))
                compose.onNodeWithTag("album_detail_back_button").performClick()
                compose.runOnIdle { assertEquals("$header", Triple(index + 1, index + 1, index + 1), Triple(played, shuffled, back)) }
            }
        }
    }

    @Test fun artistPartsStandInTheChosenOrderAndHiddenOnesAreGone() {
        val artist = SubsonicArtist("a1", "New Order", 3, 1, "Synth-pop", "", paletteSeedHex = "#FF6B5B", accentHex = "#70F5FF", artStyleIndex = 0)
        val albums = (1..3).map { SubsonicAlbum("al$it", 1, "Record $it", "New Order", "a1", 9, 2400, 1980 + it, "Synth-pop", false, "") }
        show { ArtistDetailSubScreen(artist, listOf(song), albums, null, false, onBack = {}, onPlayTrack = {}, onShuffle = {}, onToggleStar = {}, onOpenAlbum = {}, onPlayAlbum = {}) }
        fun top(text: String) = compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.positionInRoot?.y
        compose.runOnIdle { pages = pages.copy(artist = ArtistPageOptions(headerHeight = 60, parts = listOf(ArtistPart.ALBUMS, ArtistPart.POPULAR))) }
        compose.waitForIdle()
        assertTrue("${top("Albums")} ${top("Popular")}", top("Albums")!! < top("Popular")!!)
        assertEquals(null, top("Latest release"))
        compose.runOnIdle { pages = pages.copy(artist = ArtistPageOptions(headerHeight = 60, parts = listOf(ArtistPart.POPULAR, ArtistPart.ALBUMS))) }
        compose.waitForIdle()
        assertTrue(top("Popular")!! < top("Albums")!!)
        compose.runOnIdle { pages = pages.copy(artist = ArtistPageOptions(parts = emptyList())) }
        compose.waitForIdle()
        assertEquals(null, top("Popular"))
    }

    @Test fun aHomeRowHoldsAsManyAsAskedAtTheSizeAsked() {
        val shelves = HomeShelves(mostPlayed = (1..9).map { song.copy(id = "s$it", artist = "Artist $it", artistId = "a$it", playCount = 50 - it) })
        var row by mutableStateOf(HomeRow(items = 4, size = ItemSize.SMALL))
        show { Box { TopArtistsShelf(shelves, row) {} } }
        fun shown() = (1..9).filter { compose.onAllNodes(hasTestTag("top_artist_Artist $it")).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(listOf(1, 2, 3, 4), shown())
        val small = compose.onNodeWithTag("top_artist_Artist 1").fetchSemanticsNode().size.width
        compose.runOnIdle { row = HomeRow(items = 9, size = ItemSize.LARGE) }
        compose.waitForIdle()
        assertTrue(compose.onNodeWithTag("top_artist_Artist 1").fetchSemanticsNode().size.width > small * 1.5f)
    }
}
