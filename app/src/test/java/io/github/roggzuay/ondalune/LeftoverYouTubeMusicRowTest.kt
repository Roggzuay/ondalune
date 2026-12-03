package io.github.roggzuay.ondalune

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicPlaylist
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import io.github.roggzuay.ondalune.ytm.YouTubeMusic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A YouTube Music row left behind when the GitHub build is replaced by the F-Droid build stays out of the
 * library: its songs, playlists and source choice never show. Real view model and database.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LeftoverYouTubeMusicRowTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val vm = OndaluneViewModel(app)
    private val dao = OndaluneDatabase.getInstance(app).dao()
    private val watchers = CoroutineScope(Dispatchers.Unconfined)
    private var ytmId = 0L

    private fun idle(times: Int = 1) = repeat(times) {
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(25)
    }

    private fun waitFor(what: String, check: () -> Boolean) {
        repeat(400) {
            idle()
            if (check()) return
        }
        error("Never happened: $what")
    }

    private fun ids() = vm.tracks.value.map { it.serverId }.toSet()

    @Before
    fun setUp() {
        assumeFalse("the GitHub build uses the row; SourceFilterTest covers it", YouTubeMusic.AVAILABLE)
        watchers.launch { vm.tracks.collect {} }
        watchers.launch { vm.playlists.collect {} }
        watchers.launch { vm.librarySources.collect {} }
        waitFor("the demo library") { vm.tracks.value.isNotEmpty() }
    }

    @After
    fun tearDown() {
        if (ytmId != 0L) runBlocking { dao.deleteServer(ytmId) }
    }

    @Test
    fun `a YouTube Music row left by the GitHub build never joins the library`() {
        val serverId = runBlocking {
            dao.getAllServersOnce().filter { it.sourceType == SourceType.YOUTUBE_MUSIC.name }.forEach { dao.deleteServer(it.id) }
            val active = dao.getAllServersOnce().single { it.isActive }.id
            ytmId = dao.insertServer(
                SubsonicServerConfig(
                    name = "YouTube Music", baseUrl = "https://music.youtube.com", username = "youtube",
                    passwordOrToken = "x", isActive = false, sourceType = SourceType.YOUTUBE_MUSIC.name
                )
            )
            dao.insertTracks(listOf("ytm:a", "ytm:b").map { track(it, ytmId) })
            dao.insertPlaylist(SubsonicPlaylist(id = "ytm_pl", serverId = ytmId, name = "Liked mix", comment = "", trackIdsCsv = "ytm:a"))
            // Written last: once it shows, the library has read everything above.
            dao.insertTracks(listOf(track("server:new", active)))
            active
        }
        waitFor("the server's new song") { vm.tracks.value.any { it.id == "server:new" } }
        idle(20)

        assertEquals(setOf(serverId), ids())
        assertEquals(listOf(serverId), vm.librarySources.value.map { it.id })
        assertFalse(vm.playlists.value.any { it.id == "ytm_pl" })
    }

    private fun track(id: String, serverId: Long) = SubsonicTrack(
        id = id, serverId = serverId, title = id, artist = "Artist", artistId = "ar", album = "Album",
        albumId = "al", durationSec = 200, bitRate = 160, suffix = "OPUS"
    )
}
