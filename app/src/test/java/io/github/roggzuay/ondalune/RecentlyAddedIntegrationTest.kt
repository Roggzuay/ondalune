package io.github.roggzuay.ondalune

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.AlbumListType
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.data.repository.OndaluneRepository
import io.github.roggzuay.ondalune.ui.viewmodel.HomeAlbumOrder
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * A Navidrome-like server scans in a new album while the app's library is already synced: the
 * real client asks for the newest-first order, fetches the new album, and Home's "Recently added"
 * (the order matched against the library's albums, as the view model does) leads with it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RecentlyAddedIntegrationTest {
    private lateinit var db: OndaluneDatabase
    private lateinit var repo: OndaluneRepository
    private lateinit var web: MockWebServer
    private lateinit var server: SubsonicServerConfig
    @Volatile private var newest = listOf("al-old")
    @Volatile private var failing = false
    private val albumRequests = java.util.Collections.synchronizedList(mutableListOf<String>())

    private fun ok(body: String) = MockResponse().setBody("""{"subsonic-response":{"status":"ok","version":"1.16.1",$body}}""")

    @Before
    fun setUp() = runBlocking {
        web = MockWebServer()
        web.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = request.requestUrl!!
                if (failing) return MockResponse().setResponseCode(503)
                return when (url.pathSegments.last().removeSuffix(".view")) {
                    "getAlbumList2" -> {
                        val ids = if (url.queryParameter("type") == "newest") newest else emptyList()
                        ok(""""albumList2":{"album":[${ids.joinToString(",") { """{"id":"$it","name":"$it"}""" }}]}""")
                    }
                    "getAlbum" -> {
                        val id = url.queryParameter("id")!!
                        albumRequests += id
                        ok(
                            """"album":{"id":"$id","name":"Fresh Album","artist":"Band","artistId":"ar1","year":1999,"song":[
                              {"id":"$id-1","title":"One","album":"Fresh Album","albumId":"$id","artist":"Band","artistId":"ar1","duration":200,"suffix":"flac","year":1999},
                              {"id":"$id-2","title":"Two","album":"Fresh Album","albumId":"$id","artist":"Band","artistId":"ar1","duration":210,"suffix":"flac","year":1999}
                            ]}"""
                        )
                    }
                    else -> ok(""""ok":true""")
                }
            }
        }
        web.start()
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), OndaluneDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = OndaluneRepository(db.dao(), OpenSubsonicClient())
        val id = db.dao().insertServer(
            SubsonicServerConfig(name = "Navidrome", baseUrl = web.url("/").toString(), username = "me", passwordOrToken = "x", isActive = true)
        )
        server = db.dao().getAllServersOnce().first { it.id == id }
        // Already synced: an album from 2024, so the release-year fallback would put it first.
        db.dao().insertTracks(
            listOf(
                SubsonicTrack(
                    id = "old-1", serverId = id, title = "Old", artist = "Band", artistId = "ar1", album = "Old Album",
                    albumId = "al-old", durationSec = 200, bitRate = 0, suffix = "FLAC", year = 2024
                )
            )
        )
    }

    @After
    fun tearDown() {
        db.close()
        web.shutdown()
    }

    /** "Recently added" as Home builds it: the newest order against the library's albums, else by year. */
    private fun recentlyAdded(order: HomeAlbumOrder): List<String> = runBlocking {
        val albums = repo.deriveAlbums(db.dao().getTracksForServerOnce(server.id), AlbumListType.NEWEST)
        val byId = albums.associateBy { it.id }
        order.order.value["newest"].orEmpty().mapNotNull { byId[it] }.ifEmpty { albums }.map { it.name }
    }

    @Test
    fun aScannedInAlbumLeadsRecentlyAddedWithoutAFullSync() = runBlocking {
        val order = HomeAlbumOrder(repo)
        order.refresh(server, emptyList())
        assertEquals(listOf("Old Album"), recentlyAdded(order))

        newest = listOf("al-new", "al-old") // the server scanned
        order.refresh(server, emptyList(), withCompanions = false)

        assertEquals(listOf("Fresh Album", "Old Album"), recentlyAdded(order))
        assertEquals(listOf("al-new"), albumRequests)
        assertEquals(3, db.dao().getTracksForServerOnce(server.id).size)
    }

    @Test
    fun aServerThatStopsAnsweringKeepsTheShelfInItsOrder() = runBlocking {
        newest = listOf("al-new", "al-old")
        val order = HomeAlbumOrder(repo)
        order.refresh(server, emptyList())

        failing = true
        order.refresh(server, emptyList(), withCompanions = false)

        assertEquals("not by release year (1999 vs 2024)", listOf("Fresh Album", "Old Album"), recentlyAdded(order))
    }
}
