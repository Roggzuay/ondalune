package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.NavigationLayout
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.geometry.Offset
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.AlbumHeader
import io.github.roggzuay.ondalune.data.model.DockStyle
import io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.components.releaseIntroPages
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import io.github.roggzuay.ondalune.ui.viewmodel.PlayerLease
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import kotlin.math.abs

/**
 * The app itself, opened on a small library whose covers are plain colours: where its bars, its
 * covers and its pages stand against each other, which no single screen can show. With
 * ONDALUNE_SHOTS set, each test also leaves its pictures there.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-night-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WholeAppIntegrationTest {
    @get:Rule val compose = createEmptyComposeRule()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
    private lateinit var scenario: ActivityScenario<MainActivity>

    private fun song(n: Int, album: Int, cover: String) = SubsonicTrack(
        id = "song-$n", serverId = 5, title = "Song $n", artist = "The Colours", artistId = "colours",
        album = "Album $album", albumId = "album-$album", durationSec = 200, bitRate = 900, suffix = "FLAC", trackNumber = n,
        coverArtUrl = TestCovers.url(cover), artistImageUrl = TestCovers.url("2F6BB0")
    )
    private val songs = listOf(song(1, 1, "B03A2E"), song(2, 2, "1E8449"), song(3, 3, "B7950B"), song(4, 4, "6C3483"), song(5, 1, "B03A2E"))

    @Before fun open() {
        TestCovers.install(context)
        val dao = OndaluneDatabase.getInstance(context).dao()
        runBlocking {
            dao.insertServer(SubsonicServerConfig(id = 5, name = "Colours", baseUrl = "https://example.invalid", username = "", passwordOrToken = "", isDemoServer = true, isActive = true))
            dao.setActiveServer(5)
            dao.insertTracks(songs)
        }
        prefs.edit().clear().putBoolean("onboarding_completed", true).putBoolean("intro_home_learns_seen", true)
            .putBoolean("intro_lyric_search_seen", true).putBoolean("cfg_initialized", true).putBoolean("cfg_seen_dock_intro", true).commit()
        OndaluneLaunchIntroTracker.markCompleted()
        launch()
        await("top_bar_search_button")
        repeat(200) { if (player { tracks.value.size } != songs.size) pass(100) }
        assertEquals(songs.size, player { tracks.value.size })
    }

    private fun launch() {
        // The factory keeps the first Application it is given. Every test here is a new one.
        ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance").apply { isAccessible = true }.set(null, null)
        scenario = ActivityScenario.launch(MainActivity::class.java)
        compose.mainClock.autoAdvance = false
    }

    @After fun close() {
        player { audioEngine.pausePlayback() }
        scenario.close()
        TestCovers.uninstall()
    }

    /** Lets the app run for [ms] of its own time, and its background work catch up. */
    private fun pass(ms: Long) {
        var left = ms
        while (left > 0) {
            compose.mainClock.advanceTimeBy(50)
            Thread.sleep(4)
            ShadowLooper.idleMainLooper(50, java.util.concurrent.TimeUnit.MILLISECONDS)
            left -= 50
        }
    }
    /** Time for the covers on screen to load and fade in. A fade starts when it is first drawn, so it is drawn. */
    private fun covers() = repeat(4) { pass(500); compose.onRoot().captureToImage() }
    private fun shown(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes(false).isNotEmpty()
    private fun await(tag: String) {
        repeat(150) { if (shown(tag)) return; pass(100) }
        throw AssertionError("$tag never came")
    }
    private fun <T> player(use: OndaluneViewModel.() -> T): T {
        var result: Result<T>? = null
        scenario.onActivity { result = runCatching { ViewModelProvider(it)[PlayerLease::class.java].player.use() } }
        return result!!.getOrThrow()
    }
    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun tap(tag: String) { compose.onNodeWithTag(tag, useUnmergedTree = true).performClick(); pass(1200) }
    private fun picture(name: String): Bitmap = compose.onRoot().captureToImage().asAndroidBitmap().also { bitmap ->
        System.getenv("ONDALUNE_SHOTS")?.let { folder ->
            File(folder, "$name.png").apply { parentFile!!.mkdirs() }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    private fun dp(value: Int) = value * context.resources.displayMetrics.density

    @Test fun anAlbumBannerStandsUnderTheStatusBarWithTheButtonsOnIt() {
        player { settings.setPages { it.copy(album = it.album.with(AlbumHeader.BANNER)) }; openAlbumDetail("album-1") }
        await("album_banner_cover"); covers()
        val banner = bounds("album_banner_cover")
        assertEquals(0f, banner.top, 1f)
        assertEquals(0f, banner.left, 1f)
        for (button in listOf("album_detail_back_button", "album_customize_button")) {
            val at = bounds(button)
            assertTrue("$button on the cover", banner.contains(at.center))
        }
        picture("banner")
    }

    @Test fun everyOtherAlbumHeaderStaysBelowTheTopBar() {
        for (header in AlbumHeader.entries - AlbumHeader.BANNER) {
            player { settings.setPages { it.copy(album = it.album.with(header)) }; openAlbumDetail("album-2") }
            await("album_detail_back_button"); covers()
            assertTrue("$header", bounds("album_detail_back_button").top >= bounds("top_bar_settings_button").bottom - 1f)
            assertTrue(shown("shell_album_backdrop"))
            picture("album-$header")
        }
    }

    @Test fun anArtistsPageStandsOnTheirBlurredPortrait() {
        player { openArtistByName("colours", "The Colours") }
        await("artist_back"); covers()
        assertTrue(shown("shell_album_backdrop"))
        val seen = picture("artist")
        // Far below the portrait the page still carries its colour, where it used to be flat.
        val low = seen.getPixel(seen.width / 2, (seen.height * 0.8f).toInt())
        assertTrue("blue ${Integer.toHexString(low)}", android.graphics.Color.blue(low) > android.graphics.Color.red(low) + 12)
    }

    @Test fun theBallRollsOutAndBackInTheRunningApp() {
        player { settings.setDockStyle(DockStyle.BALL) }
        await("navigation_ball"); covers()
        assertFalse(shown("nav_library_tab"))
        picture("ball-closed")
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val ball = bounds("navigation_ball")
        assertTrue(ball.right > root.right - dp(28) && ball.width >= dp(48) - 1 && ball.height >= dp(48) - 1)
        compose.onNodeWithTag("navigation_ball").performClick()
        pass(150); picture("ball-opening")
        pass(1500); picture("ball-open")
        assertEquals(DockStyle.BALL, SettingsStore(prefs).customization.value.dockStyle)
    }

    /** "Tap anywhere else, and it rolls up again": the page, the top bar and the mini player. */
    @Test fun touchingAnythingElseRollsTheBallUp() {
        player { settings.setDockStyle(DockStyle.BALL); playback.playTrack(songs[0], songs) }
        await("mini_player_play_button"); covers()
        val mini = bounds("mini_player_play_button").center
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val places = mapOf("the page" to Offset(root.center.x, root.height * 0.45f), "the top bar" to Offset(dp(60), bounds("top_bar_search_button").center.y), "the mini player" to mini)
        for ((name, at) in places) {
            compose.onNodeWithTag("navigation_ball").performClick(); pass(1800)
            assertTrue("open before touching $name", shown("nav_tab_home"))
            compose.onRoot().performTouchInput { down(at); up() }; pass(1800)
            assertFalse("rolled up by $name", shown("nav_tab_home"))
            player { setPlayerExpanded(false); openAlbumDetail(null); openArtistDetail(null) }; pass(800)
        }
    }

    /** What a restore before 2.5 left behind: whole numbers where a Float or a Long is read. */
    @Test fun theAppStartsOnSettingsAnOlderRestoreBroke() {
        scenario.close()
        // The first start wrote a live recipe, which outranks these numbers; a 2.2 backup has none.
        prefs.edit().remove("sound_live").remove("dsp_recipe").putInt("dsp_speed", 1).putInt("eq_bass", 3).putInt("reverb_decay", 1).putInt("filter_only_source", -1).putInt("cfg_contrast", 1).commit()
        launch()
        await("top_bar_search_button")
        assertEquals(3f, player { sound.bassDb.value })
        assertEquals(1f, player { settings.customization.value.contrast })
    }

    @Test fun theGuideOpensFromSettingsWhenTheAppWasOpenedForSomethingElse() {
        OndaluneLaunchIntroTracker.straightToDestination.value = true
        try {
            player { updates.showWhatsNew() }
            await("release_intro_page_0")
            tap("release_intro_skip")
            assertFalse(shown("release_intro"))
        } finally { OndaluneLaunchIntroTracker.straightToDestination.value = false }
    }

    @Test fun theBallSharesItsCornerWithTheMiniPlayer() {
        player { settings.setDockStyle(DockStyle.BALL); playback.playTrack(songs[0], songs) }
        await("mini_player_play_button"); covers()
        assertTrue(bounds("mini_player_next_button").right <= bounds("navigation_ball").left)
        picture("ball-mini-closed")
        compose.onNodeWithTag("navigation_ball").performClick(); pass(1800)
        picture("ball-mini-open")
    }

    @Test fun orbitsShowsTheSongsThatComeNext() {
        player {
            settings.setPlayerBackgroundStyle(PlayerBackgroundAnimationStyle.ORBITS)
            playback.playTrack(songs[0], songs); setPlayerExpanded(true)
        }
        covers()
        val seen = picture("orbits-player")
        // Below the light at its top, on the picture itself.
        fun middle(of: Bitmap) = of.getPixel(of.width / 2, (of.height * 0.5f + of.width * 0.06f).toInt())
        assertEquals("green next: ${Integer.toHexString(middle(seen))}", "green", strongest(middle(seen)))
        // The third song's yellow ball moves in to the middle when the second one starts.
        player { playback.playTrack(songs[1], songs) }
        pass(300); picture("orbits-moving")
        covers()
        val later = middle(picture("orbits-after"))
        assertTrue("yellow next: ${Integer.toHexString(later)}", android.graphics.Color.red(later) > 90 && android.graphics.Color.blue(later) < 60)
    }
    private fun strongest(pixel: Int) = listOf("red" to android.graphics.Color.red(pixel), "green" to android.graphics.Color.green(pixel), "blue" to android.graphics.Color.blue(pixel)).maxBy { it.second }.first

    @Test fun theGuideOpensAgainFromSettingsAndEachPageHasItsSteps() {
        val pages = releaseIntroPages("2.5")!!
        player { updates.showWhatsNew() }
        await("release_intro")
        pages.forEachIndexed { i, page ->
            await("release_intro_page_$i"); pass(900)
            assertTrue(page.title, shown("release_intro_step_${page.steps.lastIndex}"))
            picture("guide-$i")
            tap("release_intro_continue")
        }
        assertFalse(shown("release_intro"))
        assertEquals("2.5", prefs.getString("whats_new_seen", null))
        player { updates.showWhatsNew() }
        await("release_intro_page_0")
        tap("release_intro_skip")
        assertFalse(shown("release_intro"))
    }

    /** Every place the guide sends people to is there, under that name. */
    @Test fun theGuidesPathsExist() {
        tap("top_bar_settings_button")
        await("settings_section_appearance")
        compose.onNodeWithTag("settings_section_appearance", useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
        await("group_navigation_bar_header"); pass(800)
        fun words(of: String) = compose.onAllNodesWithText(of, useUnmergedTree = true).fetchSemanticsNodes(false).size
        for (name in listOf("Themes", "Remix a new look", "Navigation bar", "Player background", "Lists", "Taps and swipes"))
            assertTrue(name, words(name) >= 1)
        // performScrollToNode never ends on a clock moved by hand, so the row is pushed along instead.
        repeat(20) { if (!shown("theme_save")) { compose.onNodeWithTag("theme_cards").performSemanticsAction(SemanticsActions.ScrollBy) { it(400f, 0f) }; pass(400) } }
        assertTrue(words("Save look") >= 1)
        fun opened(group: String) { compose.onNodeWithTag("${group}_header").performSemanticsAction(SemanticsActions.OnClick); pass(800) }
        opened("group_navigation_bar"); assertTrue(words("Ball") >= 1)
        opened("group_lists"); assertTrue(words("Song rows") >= 1)
        opened("group_player_background"); assertTrue(words("Orbits") >= 1)
    }

    @Test @Config(qualifiers = "w800dp-h1280dp-night-320dpi") fun theTabletRailIsClearAndStandsOnTheAlbumsCover() {
        player { openAlbumDetail("album-1") }
        await("navigation_rail"); await("shell_album_backdrop"); covers()
        val seen = picture("tablet-rail")
        val rail = bounds("navigation_rail")
        // Under the last item nothing but the ground shows: the same red as just beside the rail.
        val y = seen.height * 0.7f
        val on = seen.getPixel(rail.center.x.toInt(), y.toInt())
        val beside = seen.getPixel((rail.right + 6).toInt(), y.toInt())
        val gap = abs(android.graphics.Color.red(on) - android.graphics.Color.red(beside))
        assertTrue("rail ${Integer.toHexString(on)} page ${Integer.toHexString(beside)}", gap < 26 && android.graphics.Color.red(on) > android.graphics.Color.blue(on) + 12)
        assertEquals(dp(96), rail.width, dp(4))
    }

    @Test @Config(qualifiers = "w1280dp-h800dp-night-320dpi") fun theTabletSidebarStandsOnTheArtistsPortrait() {
        player { openArtistByName("colours", "The Colours") }
        await("artist_back"); covers()
        picture("tablet-artist")
        player { openArtistDetail(null); settings.setPages { it.copy(album = it.album.with(AlbumHeader.BANNER)) }; openAlbumDetail("album-1") }
        await("album_banner_cover"); covers()
        picture("tablet-banner")
    }

    private fun sixIconsOnTheRight() = player {
        settings.setNavigationLayout(NavigationLayout(listOf("home", "library", "favourites", "discover", NavigationLayout.Search, NavigationLayout.Settings)))
        settings.setPages { it.copy(nav = it.nav.copy(railOnRight = true)) }
    }

    @Test @Config(qualifiers = "w1280dp-h800dp-night-320dpi") fun theSidebarOnTheRightMarksSearchWhileItIsOpen() {
        sixIconsOnTheRight(); await("sidebar_${NavigationLayout.Search}"); pass(800)
        val root = compose.onRoot().fetchSemanticsNode().boundsInRoot
        assertEquals(root.right, bounds("tablet_sidebar").right, dp(16))
        tap("sidebar_${NavigationLayout.Search}")
        compose.onNodeWithTag("sidebar_${NavigationLayout.Search}").assertIsSelected()
        picture("tablet-right")
    }

    @Test @Config(qualifiers = "w700dp-h320dp-land-night-320dpi") fun everyIconOfASixIconRailCanBeReachedOnAPhoneHeldSideways() {
        sixIconsOnTheRight(); await("nav_rail_${NavigationLayout.Settings}"); pass(800)
        picture("rail-sideways")
        compose.onNodeWithTag("nav_rail_${NavigationLayout.Settings}").performSemanticsAction(SemanticsActions.OnClick); pass(1200)
        compose.onNodeWithTag("nav_rail_home").assert(SemanticsMatcher("sits in something that scrolls") { node ->
            generateSequence(node.parent) { it.parent }.any { SemanticsActions.ScrollBy in it.config }
        })
        assertTrue(shown("settings_section_appearance"))
    }
}
