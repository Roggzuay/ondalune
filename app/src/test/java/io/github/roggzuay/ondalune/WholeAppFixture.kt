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

/** The app itself, opened on a small library whose covers are plain colours, for the tests of the whole of it. */
abstract class WholeAppFixture {
    @get:Rule val compose = createEmptyComposeRule()
    protected val context = ApplicationProvider.getApplicationContext<Context>()
    protected val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
    protected lateinit var scenario: ActivityScenario<MainActivity>

    protected fun song(n: Int, album: Int, cover: String) = SubsonicTrack(
        id = "song-$n", serverId = 5, title = "Song $n", artist = "The Colours", artistId = "colours",
        album = "Album $album", albumId = "album-$album", durationSec = 200, bitRate = 900, suffix = "FLAC", trackNumber = n,
        coverArtUrl = TestCovers.url(cover), artistImageUrl = TestCovers.url("2F6BB0")
    )
    protected val songs = listOf(song(1, 1, "B03A2E"), song(2, 2, "1E8449"), song(3, 3, "B7950B"), song(4, 4, "6C3483"), song(5, 1, "B03A2E"))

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

    protected fun launch() {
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
    protected fun pass(ms: Long) {
        var left = ms
        while (left > 0) {
            compose.mainClock.advanceTimeBy(50)
            Thread.sleep(4)
            ShadowLooper.idleMainLooper(50, java.util.concurrent.TimeUnit.MILLISECONDS)
            left -= 50
        }
    }
    /** Time for the covers on screen to load and fade in. A fade starts when it is first drawn, so it is drawn. */
    protected fun covers() = repeat(4) { pass(500); compose.onRoot().captureToImage() }
    protected fun shown(tag: String) = compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes(false).isNotEmpty()
    /** What a finger or TalkBack can get to: leaves out what is only kept ready, like a closed Ball's tabs. */
    protected fun reachable(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes(false).isNotEmpty()
    protected fun await(tag: String) {
        repeat(150) { if (shown(tag)) return; pass(100) }
        throw AssertionError("$tag never came")
    }
    protected fun <T> player(use: OndaluneViewModel.() -> T): T {
        var result: Result<T>? = null
        scenario.onActivity { result = runCatching { ViewModelProvider(it)[PlayerLease::class.java].player.use() } }
        return result!!.getOrThrow()
    }
    protected fun bounds(tag: String): Rect = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    protected fun tap(tag: String) { compose.onNodeWithTag(tag, useUnmergedTree = true).performClick(); pass(1200) }
    protected fun picture(name: String): Bitmap = compose.onRoot().captureToImage().asAndroidBitmap().also { bitmap ->
        System.getenv("ONDALUNE_SHOTS")?.let { folder ->
            File(folder, "$name.png").apply { parentFile!!.mkdirs() }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    protected fun dp(value: Int) = value * context.resources.displayMetrics.density

    /** Scrolls [tag] into the middle of the screen by hand: performScrollTo never ends on a clock moved by hand. */
    protected fun reach(tag: String) {
        val screen = compose.onRoot().fetchSemanticsNode().boundsInRoot
        repeat(40) {
            val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
            val off = node.positionInRoot.y + node.size.height / 2f - screen.height * 0.5f
            if (abs(off) < screen.height * 0.22f) return
            val list = generateSequence(node) { it.parent }.filter { SemanticsActions.ScrollBy in it.config && androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange in it.config }.first()
            compose.runOnUiThread { list.config[SemanticsActions.ScrollBy].action!!.invoke(0f, off.coerceIn(-400f, 400f)) }
            pass(400)
        }
    }
}
