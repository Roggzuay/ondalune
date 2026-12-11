package io.github.roggzuay.ondalune

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.PlayHistoryEntry
import io.github.roggzuay.ondalune.data.model.SoundSnapshot
import io.github.roggzuay.ondalune.data.model.SpeedPitchState
import io.github.roggzuay.ondalune.data.model.SubsonicPlaylist
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.viewmodel.LibraryFilters
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import io.github.roggzuay.ondalune.ytm.YouTubeMusic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import io.github.roggzuay.ondalune.data.recipe.RecipeCodec
import io.github.roggzuay.ondalune.data.recipe.toRecipe
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The server in use with YouTube Music next to it: one library, and the filter that narrows it to
 * either. Real view model and database; YouTube Music's songs are put in as a sync would.
 *
 * GitHub build only: the F-Droid and Play builds keep a YouTube Music row out of the library, which
 * [LeftoverYouTubeMusicRowTest] checks.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SourceFilterTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val vm = OndaluneViewModel(app)
    private val dao = OndaluneDatabase.getInstance(app).dao()
    private val watchers = CoroutineScope(Dispatchers.Unconfined)
    private var ytmId = 0L
    private var serverId = 0L

    private fun waitFor(what: String, check: () -> Boolean) {
        repeat(400) {
            shadowOf(Looper.getMainLooper()).idle()
            if (check()) return
            Thread.sleep(25)
        }
        error("Never happened: $what; library has sources ${ids()}, server $serverId, ytm $ytmId, filter ${vm.libraryFilters.value}")
    }

    private fun ids() = vm.tracks.value.map { it.serverId }.toSet()

    @Before
    fun setUp() {
        assumeTrue("YouTube Music is only in the GitHub build", YouTubeMusic.AVAILABLE)
        watchers.launch { vm.tracks.collect {} }
        watchers.launch { vm.playlists.collect {} }
        watchers.launch { vm.librarySources.collect {} }
        watchers.launch { vm.homeShelves.collect {} }
        watchers.launch { vm.albums.collect {} }
        watchers.launch { vm.artists.collect {} }
        watchers.launch { vm.soundPlays.collect {} }
        watchers.launch { vm.soundPlaysAll.collect {} }
        waitFor("the demo library") { vm.tracks.value.isNotEmpty() }
        runBlocking {
            // The database outlives each test's app; start without another test's YouTube Music.
            dao.getAllServersOnce().filter { it.sourceType == SourceType.YOUTUBE_MUSIC.name }.forEach { dao.deleteServer(it.id) }
            serverId = dao.getAllServersOnce().single { it.isActive }.id
            ytmId = dao.insertServer(
                SubsonicServerConfig(
                    name = "YouTube Music", baseUrl = "https://music.youtube.com", username = "youtube",
                    passwordOrToken = "x", isActive = false, sourceType = SourceType.YOUTUBE_MUSIC.name
                )
            )
            dao.insertTracks(listOf("ytm:a", "ytm:b").map {
                SubsonicTrack(
                    id = it, serverId = ytmId, title = it, artist = "Artist", artistId = "ytm:ar", album = "Album",
                    albumId = "ytm:al", durationSec = 200, bitRate = 160, suffix = "OPUS"
                )
            })
            dao.insertPlaylist(SubsonicPlaylist(id = "ytm_pl", serverId = ytmId, name = "Liked mix", comment = "", trackIdsCsv = "ytm:a"))
        }
        waitFor("YouTube Music to join") { ytmId in ids() }
    }

    @After
    fun tearDown() {
        if (ytmId == 0L) return
        vm.setLibraryFilters(LibraryFilters())
        runBlocking { dao.deleteServer(ytmId) }
    }

    @Test
    fun `YouTube Music joins the server in use`() {
        assertEquals(setOf(serverId, ytmId), ids())
        assertEquals(listOf(serverId, ytmId), vm.librarySources.value.map { it.id })
        assertEquals(2, vm.librarySources.value.single { it.id == ytmId }.songCount)
        assertTrue(vm.playlists.value.any { it.id == "ytm_pl" })
    }

    @Test
    fun `YouTube Music only`() {
        vm.setLibraryFilters(LibraryFilters(onlySourceId = ytmId))
        waitFor("only YouTube Music") { ids() == setOf(ytmId) }
        assertEquals(listOf("ytm:a", "ytm:b"), vm.tracks.value.map { it.id }.sorted())
        waitFor("only its playlists") { vm.playlists.value.map { it.id } == listOf("ytm_pl") }
    }

    @Test
    fun `server only`() {
        vm.setLibraryFilters(LibraryFilters(onlySourceId = serverId))
        waitFor("only the server") { ids() == setOf(serverId) }
        waitFor("no YouTube Music playlists") { vm.playlists.value.none { it.serverId == ytmId } }
    }

    @Test
    fun `the source filter adds to the other filters`() {
        vm.setLibraryFilters(LibraryFilters(onlySourceId = ytmId, losslessOnly = true))
        waitFor("nothing lossless on YouTube Music") { vm.tracks.value.isEmpty() }
    }

    @Test
    fun `a source no longer in the library narrows nothing`() {
        vm.setLibraryFilters(LibraryFilters(onlySourceId = 9_999))
        waitFor("everything") { ids() == setOf(serverId, ytmId) }
    }

    @Test
    fun `the choice is kept for the next launch`() {
        vm.setLibraryFilters(LibraryFilters(onlySourceId = ytmId))
        val next = OndaluneViewModel(app)
        assertEquals(ytmId, next.libraryFilters.value.onlySourceId)
    }
    @Test
    fun `Your Mix follows YouTube only server only and all source filters`() {
        vm.setLibraryFilters(LibraryFilters(onlySourceId = ytmId))
        waitFor("YouTube mix") { vm.yourMixTracks.value.isNotEmpty() && vm.yourMixTracks.value.all { it.serverId == ytmId } && vm.homeShelves.value.yourMix.all { it.serverId == ytmId } }
        vm.setLibraryFilters(LibraryFilters(onlySourceId = serverId))
        waitFor("server mix") { vm.yourMixTracks.value.isNotEmpty() && vm.yourMixTracks.value.all { it.serverId == serverId } && vm.homeShelves.value.yourMix.all { it.serverId == serverId } }
        vm.setLibraryFilters(LibraryFilters())
        waitFor("both libraries") { ids() == setOf(serverId, ytmId) }
        assertTrue(vm.yourMixTracks.value.all { it.serverId in setOf(serverId, ytmId) })
    }

    @Test
    fun `album and artist collections follow the source selection`() = runBlocking {
        val serverArtists = dao.getTracksForServerOnce(serverId).map { it.artistId }.toSet()
        vm.setLibraryFilters(LibraryFilters(onlySourceId = ytmId))
        waitFor("YouTube albums and artists") {
            vm.albums.value.isNotEmpty() && vm.albums.value.all { it.serverId == ytmId } &&
                vm.artists.value.isNotEmpty() && vm.artists.value.map { it.id }.toSet() == setOf("ytm:ar")
        }
        vm.setLibraryFilters(LibraryFilters(onlySourceId = serverId))
        waitFor("server albums and artists") {
            vm.albums.value.isNotEmpty() && vm.albums.value.all { it.serverId == serverId } &&
                vm.artists.value.isNotEmpty() && vm.artists.value.all { it.id in serverArtists }
        }
    }

    @Test
    fun `sound history follows both source choices and empty filtered libraries`() = runBlocking {
        val sound = SoundSnapshot(speedPitch = SpeedPitchState(speed = 0.8f)).stored()
        val serverSong = dao.getTracksForServerOnce(serverId).first()
        for (song in listOf(serverSong, dao.getTracksForServerOnce(ytmId).first())) {
            dao.recordPlay(PlayHistoryEntry(serverId = song.serverId, trackId = song.id, playedAt = System.currentTimeMillis(), recipe = RecipeCodec.encode(sound.toRecipe("test"))))
        }
        try {
            waitFor("both sound histories") { vm.soundPlays.value.map { it.track.serverId }.toSet() == setOf(serverId, ytmId) }
            for (id in listOf(ytmId, serverId)) {
                vm.setLibraryFilters(LibraryFilters(onlySourceId = id))
                waitFor("source sound history $id") {
                    vm.soundPlays.value.map { it.track.serverId }.toSet() == setOf(id) &&
                        vm.soundPlaysAll.value.map { it.track.serverId }.toSet() == setOf(id)
                }
            }
            vm.setLibraryFilters(LibraryFilters(onlySourceId = ytmId, losslessOnly = true))
            waitFor("empty sound collections") { vm.soundPlays.value.isEmpty() && vm.soundPlaysAll.value.isEmpty() }
            vm.setLibraryFilters(LibraryFilters())
            waitFor("restored sound histories") { vm.soundPlays.value.map { it.track.serverId }.toSet() == setOf(serverId, ytmId) }
        } finally {
            dao.deletePlayHistoryForServer(serverId)
            dao.deletePlayHistoryForServer(ytmId)
        }
    }

    @Test
    fun `changing source cancels a mix waiting for its launch animation`() {
        vm.setLibraryFilters(LibraryFilters(onlySourceId = ytmId))
        waitFor("YouTube library") { ids() == setOf(ytmId) }
        val gate = kotlinx.coroutines.Job()
        val before = vm.playback.currentTrack.value
        val pending = requireNotNull(vm.playYourMix(startAfter = gate))
        try {
            shadowOf(Looper.getMainLooper()).idle()
            vm.setLibraryFilters(LibraryFilters(onlySourceId = serverId))
            waitFor("pending mix cancellation") { pending.isCancelled }
            gate.complete()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(before, vm.playback.currentTrack.value)
        } finally {
            pending.cancel()
            gate.cancel()
        }
    }

    @Test
    fun `selecting the same source leaves a waiting mix alone`() {
        val selected = LibraryFilters(onlySourceId = ytmId)
        vm.setLibraryFilters(selected)
        waitFor("YouTube library") { ids() == setOf(ytmId) }
        val gate = kotlinx.coroutines.Job()
        val pending = requireNotNull(vm.playYourMix(startAfter = gate))
        try {
            vm.setLibraryFilters(selected)
            assertTrue(pending.isActive)
        } finally {
            pending.cancel()
            gate.cancel()
        }
    }

}
