package io.github.roggzuay.ondalune

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.PingDiagnosticResult
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult
import io.github.roggzuay.ondalune.data.model.source
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.data.repository.OndaluneRepository
import io.github.roggzuay.ondalune.data.source.MusicSource
import io.github.roggzuay.ondalune.ui.viewmodel.HomeAlbumOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Home's "Recently added" after the server scans in new music: the server's newest-first order
 * names the new album, and the album's songs are brought in so the shelf can show it, without
 * waiting for a full library sync.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeAlbumOrderTest {
    private lateinit var db: OndaluneDatabase
    private lateinit var repo: OndaluneRepository
    private val server = FakeSource()
    private val music = FakeSource()
    private lateinit var navidrome: SubsonicServerConfig
    private lateinit var youTube: SubsonicServerConfig
    private lateinit var order: HomeAlbumOrder

    @Before
    fun setUp() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), OndaluneDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = OndaluneRepository(db.dao(), OpenSubsonicClient(), sourceFor = { if (it.source == SourceType.YOUTUBE_MUSIC) music else server })
        navidrome = saved(SubsonicServerConfig(name = "Navidrome", baseUrl = "https://music.example", username = "me", passwordOrToken = "x", isActive = true))
        youTube = saved(
            SubsonicServerConfig(
                name = "YouTube Music", baseUrl = "https://music.youtube.com", username = "y", passwordOrToken = "x",
                sourceType = SourceType.YOUTUBE_MUSIC.name
            )
        )
        db.dao().insertTracks(album("old", navidrome.id, songs = 3))
        order = HomeAlbumOrder(repo)
    }

    @After
    fun tearDown() = db.close()

    private suspend fun saved(config: SubsonicServerConfig): SubsonicServerConfig {
        val id = db.dao().insertServer(config)
        return db.dao().getAllServersOnce().first { it.id == id }
    }

    private fun album(id: String, serverId: Long, songs: Int = 2) = (1..songs).map { n ->
        SubsonicTrack(
            id = "$id-$n", serverId = serverId, title = "Song $n", artist = "Artist", artistId = "ar", album = "Album $id",
            albumId = id, durationSec = 200, bitRate = 0, suffix = "FLAC", trackNumber = n
        )
    }

    private fun albumIds() = runBlocking { db.dao().getTracksForServerOnce(navidrome.id).map { it.albumId }.toSet() }

    @Test
    fun aNewAlbumOnTheServerIsBroughtInAndLeadsRecentlyAdded() = runBlocking {
        server.newest = listOf("new", "old")
        server.albums = mapOf("new" to album("new", 0))

        order.refresh(navidrome, emptyList())

        assertEquals(listOf("new", "old"), order.order.value["newest"])
        assertEquals("the new album's songs are in the library", setOf("old", "new"), albumIds())
        assertEquals(listOf("new"), server.albumFetches)
    }

    @Test
    fun albumsTheLibraryHasAreNotFetchedAgain() = runBlocking {
        server.newest = listOf("old")

        order.refresh(navidrome, emptyList())

        assertEquals(emptyList<String>(), server.albumFetches)
    }

    @Test
    fun aLibraryNeverSyncedFetchesNoAlbums() = runBlocking {
        db.dao().deleteTracks(navidrome.id, listOf("old-1", "old-2", "old-3"))
        server.newest = listOf("a", "b", "c")

        order.refresh(navidrome, emptyList())

        assertEquals("the first full sync brings everything", emptyList<String>(), server.albumFetches)
        assertEquals(listOf("a", "b", "c"), order.order.value["newest"])
    }

    @Test
    fun onlyTheNewestFewMissingAlbumsAreFetched() = runBlocking {
        server.newest = (1..100).map { "new$it" } + "old"
        server.albums = (1..100).associate { "new$it" to album("new$it", 0) }

        order.refresh(navidrome, emptyList())

        assertEquals((1..OndaluneRepository.MissingAlbumLimit).map { "new$it" }, server.albumFetches.sortedBy { it.removePrefix("new").toInt() })
    }

    @Test
    fun anAlbumThatFailsToLoadDoesNotStopTheOthers() = runBlocking {
        server.newest = listOf("broken", "new", "old")
        server.albums = mapOf("new" to album("new", 0))
        server.failing = setOf("broken")

        order.refresh(navidrome, emptyList())

        assertTrue("new" in albumIds())
        assertEquals(listOf("broken", "new", "old"), order.order.value["newest"])
    }

    @Test
    fun aFailedFetchKeepsTheLastOrder() = runBlocking {
        server.newest = listOf("old")
        server.recent = listOf("old")
        order.refresh(navidrome, emptyList())

        server.newest = null // the server couldn't answer
        order.refresh(navidrome, emptyList())

        assertEquals("not the release-year fallback", listOf("old"), order.order.value["newest"])
        assertEquals(listOf("old"), order.order.value["recent"])
    }

    @Test
    fun aSlowEarlierRefreshDoesNotOverwriteALaterOne() = runBlocking {
        server.newest = listOf("old")
        val gate = CompletableDeferred<Unit>()
        server.gate = gate
        val first = async(Dispatchers.Default) { order.refresh(navidrome, emptyList()) }
        withTimeout(5_000) { while (server.orderCalls == 0) yield() }
        server.gate = null
        server.newest = listOf("new", "old")
        server.albums = mapOf("new" to album("new", 0))
        val second = async(Dispatchers.Default) { order.refresh(navidrome, emptyList()) }
        gate.complete(Unit) // the first refresh answers last
        first.await()
        second.await()

        assertEquals(listOf("new", "old"), order.order.value["newest"])
    }

    @Test
    fun theServerAndYouTubeMusicTakeTurns() = runBlocking {
        server.newest = listOf("old", "s2")
        music.newest = listOf("ytm:a", "ytm:b")

        order.refresh(navidrome, listOf(youTube))

        assertEquals(listOf("old", "ytm:a", "s2", "ytm:b"), order.order.value["newest"])
    }

    @Test
    fun comingBackToTheAppAsksOnlyTheServerOnceYouTubeMusicAnswered() = runBlocking {
        server.newest = listOf("old")
        music.newest = listOf("ytm:a")
        order.refresh(navidrome, listOf(youTube))
        val musicCalls = music.orderCalls

        server.newest = listOf("new", "old")
        server.albums = mapOf("new" to album("new", 0))
        order.refresh(navidrome, listOf(youTube), withCompanions = false)

        assertEquals("YouTube Music isn't asked again", musicCalls, music.orderCalls)
        assertEquals(listOf("new", "ytm:a", "old"), order.order.value["newest"])
    }

    @Test
    fun aCompanionNotAskedYetIsAskedEvenOnTheQuickRefresh() = runBlocking {
        server.newest = listOf("old")
        music.newest = listOf("ytm:a")

        order.refresh(navidrome, listOf(youTube), withCompanions = false)

        assertEquals(listOf("old", "ytm:a"), order.order.value["newest"])
    }

    @Test
    fun switchingServersDropsTheOldServersOrder() = runBlocking {
        server.newest = listOf("old")
        order.refresh(navidrome, emptyList())
        val other = saved(SubsonicServerConfig(name = "Other", baseUrl = "https://other.example", username = "me", passwordOrToken = "x"))
        server.newest = null

        order.refresh(other, emptyList())

        assertEquals(null, order.order.value["newest"])
    }

    private class FakeSource : MusicSource {
        @Volatile var newest: List<String>? = emptyList()
        @Volatile var recent: List<String>? = emptyList()
        @Volatile var albums: Map<String, List<SubsonicTrack>> = emptyMap()
        @Volatile var failing: Set<String> = emptySet()
        @Volatile var gate: CompletableDeferred<Unit>? = null
        @Volatile var orderCalls = 0
        val albumFetches: MutableList<String> = java.util.Collections.synchronizedList(mutableListOf())

        override suspend fun albumOrder(server: SubsonicServerConfig, type: String): List<String>? {
            orderCalls++
            val answer = when (type) {
                "newest" -> newest
                "recent" -> recent
                else -> null
            }
            gate?.await()
            return answer
        }

        override suspend fun albumSongs(server: SubsonicServerConfig, albumId: String): List<SubsonicTrack>? {
            albumFetches += albumId
            if (albumId in failing) error("server error")
            return albums[albumId]
        }

        override suspend fun ping(server: SubsonicServerConfig) = PingDiagnosticResult(success = true, statusMessage = "ok")
        override suspend fun fetchLibrary(server: SubsonicServerConfig, onProgress: (Int) -> Unit) = null
        override suspend fun playablePath(server: SubsonicServerConfig, track: SubsonicTrack) = null
        override suspend fun lyrics(server: SubsonicServerConfig, track: SubsonicTrack) = TrackLyricsResult()
    }
}
