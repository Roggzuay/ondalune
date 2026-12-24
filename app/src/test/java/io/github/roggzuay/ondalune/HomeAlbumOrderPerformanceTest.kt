package io.github.roggzuay.ondalune

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.PingDiagnosticResult
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.data.repository.OndaluneRepository
import io.github.roggzuay.ondalune.data.source.MusicSource
import io.github.roggzuay.ondalune.ui.viewmodel.HomeAlbumOrder
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Coming back to the app refreshes Home's order every time, so its own work (the library's album
 * ids, bringing in new albums) must stay small on a large library. 20,000 songs, 2,000 albums, the
 * server's 500 newest with 24 new albums; the server itself answers at once. Budget: 1.5 s.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeAlbumOrderPerformanceTest {
    private lateinit var db: OndaluneDatabase
    private lateinit var server: SubsonicServerConfig
    private val source = InstantServer()

    private fun songs(album: String, serverId: Long, count: Int) = (1..count).map { n ->
        SubsonicTrack(
            id = "$album-$n", serverId = serverId, title = "Song $n", artist = "Artist", artistId = "ar", album = album,
            albumId = album, durationSec = 200, bitRate = 0, suffix = "FLAC", trackNumber = n
        )
    }

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), OndaluneDatabase::class.java)
            .allowMainThreadQueries().build()
        val id = db.dao().insertServer(SubsonicServerConfig(name = "Navidrome", baseUrl = "https://music.example", username = "me", passwordOrToken = "x"))
        server = db.dao().getAllServersOnce().first { it.id == id }
        (1..2_000).flatMap { songs("album$it", id, 10) }.chunked(500).forEach { db.dao().insertTracks(it) }
        source.newest = (1..24).map { "fresh$it" } + (1..476).map { "album$it" }
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun comingBackWithNewAlbumsStaysWithinBudget() = runBlocking {
        val order = HomeAlbumOrder(OndaluneRepository(db.dao(), OpenSubsonicClient(), sourceFor = { source }))
        order.refresh(server, emptyList()) // warm Room and the class loader
        db.dao().deleteTracks(server.id, (1..24).flatMap { n -> (1..10).map { "fresh$n-$it" } })

        val start = System.nanoTime()
        order.refresh(server, emptyList(), withCompanions = false)
        val ms = (System.nanoTime() - start) / 1_000_000
        val quietStart = System.nanoTime()
        order.refresh(server, emptyList(), withCompanions = false) // nothing new: the usual case
        val quietMs = (System.nanoTime() - quietStart) / 1_000_000

        println("foreground refresh, 24 new albums: $ms ms; nothing new: $quietMs ms")
        assertEquals(500, order.order.value["newest"]?.size)
        assertEquals(20_240, db.dao().getTracksForServerOnce(server.id).size)
        assertTrue("took $ms ms (budget 1500)", ms < 1_500L)
        assertTrue("took $quietMs ms with nothing new (budget 1500)", quietMs < 1_500L)
    }

    private inner class InstantServer : MusicSource {
        var newest: List<String> = emptyList()
        override suspend fun albumOrder(server: SubsonicServerConfig, type: String) = if (type == "newest") newest else emptyList()
        override suspend fun albumSongs(server: SubsonicServerConfig, albumId: String) = songs(albumId, server.id, 10)
        override suspend fun ping(server: SubsonicServerConfig) = PingDiagnosticResult(success = true, statusMessage = "ok")
        override suspend fun fetchLibrary(server: SubsonicServerConfig, onProgress: (Int) -> Unit) = null
        override suspend fun playablePath(server: SubsonicServerConfig, track: SubsonicTrack) = null
        override suspend fun lyrics(server: SubsonicServerConfig, track: SubsonicTrack) = TrackLyricsResult()
    }
}
