package io.github.roggzuay.ondalune.ytm

import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Collections

/**
 * Sign-in cookies → InnerTube requests → pages followed → Ondalune tracks, against a local server
 * that answers with recorded YouTube Music responses. Real parser, client and source; no mocks.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YouTubeMusicSourceIntegrationTest {

    private lateinit var server: MockWebServer
    private val requests = Collections.synchronizedList(mutableListOf<Pair<RecordedRequest, JSONObject?>>())
    private var answerStatus = 200
    private val cookies = "SID=s; SAPISID=abcXYZ; HSID=h"

    private fun fixture(name: String) = javaClass.classLoader!!.getResource("ytm/$name")!!.readText()

    @Before
    fun start() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.method == "GET") {
                    requests += request to null
                    return MockResponse().setBody("""<script>ytcfg.set({"INNERTUBE_CLIENT_VERSION":"1.20270101.01.00"})</script>""")
                }
                val body = JSONObject(request.body.readUtf8())
                requests += request to body
                if (answerStatus != 200) return MockResponse().setResponseCode(answerStatus)
                val answer = when {
                    request.path!!.startsWith("/youtubei/v1/search") -> fixture("search_songs.json")
                    body.has("continuation") -> fixture("playlist_page2.json")
                    body.optString("browseId") == InnerTube.LIBRARY_SONGS -> fixture("playlist_page1.json")
                    body.optString("browseId") == InnerTube.LIKED_SONGS -> fixture("playlist_page2.json")
                    body.optString("browseId") == InnerTube.LIBRARY_PLAYLISTS -> fixture("home_carousels.json")
                    body.optString("browseId") == InnerTube.HISTORY -> fixture("history.json")
                    body.optString("browseId").startsWith("VL") -> fixture("playlist_page1.json")
                    else -> "{}"
                }
                return MockResponse().setBody(answer)
            }
        }
        server.start()
    }

    @After
    fun stop() = server.shutdown()

    private fun innerTube() = InnerTube(OkHttpClient(), server.url("").toString().trimEnd('/')) { 1_700_000_000L }
    private fun source(it: InnerTube = innerTube()) = YouTubeMusicSource(it) { error("no streams in this test") }
    private val config = SubsonicServerConfig(
        id = 7, name = "YouTube Music", baseUrl = YouTubeMusic.BASE_URL, username = "youtube",
        passwordOrToken = cookies, sourceType = SourceType.YOUTUBE_MUSIC.name
    )

    @Test
    fun `every request is signed with the cookies and SAPISIDHASH`() = runTest {
        innerTube().browse(cookies, InnerTube.LIBRARY_SONGS)
        val (req, body) = requests.single()
        assertEquals("/youtubei/v1/browse?prettyPrint=false", req.path)
        assertEquals(cookies, req.getHeader("Cookie"))
        assertEquals("SAPISIDHASH 1700000000_34d552b6c0166a4e29b6407ec5acba6dd69c1d09", req.getHeader("Authorization"))
        assertEquals("https://music.youtube.com", req.getHeader("X-Origin"))
        assertEquals("WEB_REMIX", body!!.getJSONObject("context").getJSONObject("client").getString("clientName"))
    }

    @Test
    fun `all songs follows the continuation to the last page`() = runTest {
        val progress = mutableListOf<Int>()
        val songs = innerTube().allSongs(cookies, InnerTube.LIBRARY_SONGS) { progress += it }
        assertEquals(5, songs.size)
        assertEquals(listOf(3, 5), progress)
        val token = requests.mapNotNull { it.second }.single { it.has("continuation") }.getString("continuation")
        assertEquals(InnerTubeParser.songPage(JSONObject(fixture("playlist_page1.json"))).continuation, token)
    }

    @Test
    fun `all songs stops at the limit`() = runTest {
        val songs = innerTube().allSongs(cookies, InnerTube.LIBRARY_SONGS, limit = 2)
        assertEquals(3, songs.size)
        assertEquals(1, requests.size)
    }

    @Test
    fun `library merges library and liked songs, hearting the liked ones`() = runTest {
        val snapshot = source().fetchLibrary(config) {}!!
        assertTrue(snapshot.complete)
        assertEquals(5, snapshot.tracks.size)
        assertEquals(setOf("ytm:r5NzAksjfDI", "ytm:vBtvhPM2GHc"), snapshot.tracks.filter { it.starred }.map { it.id }.toSet())
        val imagine = snapshot.tracks.single { it.title == "Imagine" }
        assertEquals(7L, imagine.serverId)
        assertEquals("John Lennon", imagine.artist)
        assertTrue(imagine.albumId.startsWith("ytm:MPREb_"))
        assertEquals("OPUS", imagine.suffix)
        assertEquals(188, imagine.durationSec)
    }

    @Test
    fun `library is null when YouTube refuses everything`() = runTest {
        answerStatus = 500
        assertNull(source().fetchLibrary(config) {})
    }

    @Test
    fun `ping succeeds signed in and picks up the current client version`() = runTest {
        val tube = innerTube()
        val diag = source(tube).ping(config)
        assertTrue(diag.statusMessage, diag.success)
        assertEquals("YouTube Music", diag.serverType)
        assertEquals("1.20270101.01.00", tube.clientVersion)
    }

    @Test
    fun `ping fails when YouTube answers signed out`() = runTest {
        answerStatus = 401
        val diag = source().ping(config)
        assertFalse(diag.success)
        assertEquals("YouTube Music signed you out. Sign in again.", diag.statusMessage)
    }

    @Test
    fun `no request goes out without a SAPISID`() = runTest {
        try {
            innerTube().browse("SID=only", InnerTube.LIBRARY_SONGS)
            fail("expected signed-out")
        } catch (_: YtmSignedOutException) {
        }
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `playlists come back without the VL prefix and their songs load`() = runTest {
        val lists = source().playlists(config)!!
        assertEquals(5, lists.size)
        val songs = source().playlistSongs(config, lists.first().id)!!
        assertEquals(5, songs.size)
        assertEquals("VL" + lists.first().id, requests.mapNotNull { it.second }.last { it.has("browseId") }.getString("browseId"))
    }

    @Test
    fun `liking sends the video id without Ondalune's prefix`() = runTest {
        source().setFavourite(config, "ytm:IwOfCgkyEj0", favourite = true)
        source().setFavourite(config, "ytm:IwOfCgkyEj0", favourite = false)
        source().setFavourite(config, "ytm:UCartist", favourite = true, isArtist = true)
        val paths = requests.map { it.first.path }
        assertEquals(listOf("/youtubei/v1/like/like?prettyPrint=false", "/youtubei/v1/like/removelike?prettyPrint=false"), paths)
        assertEquals("IwOfCgkyEj0", requests[0].second!!.getJSONObject("target").getString("videoId"))
    }

    @Test
    fun `tracks from other sources have no video id`() {
        assertEquals("abc", YouTubeMusicSource.videoId("ytm:abc"))
        assertNull(YouTubeMusicSource.videoId("local:abc"))
        assertNull(YouTubeMusicSource.videoId("abc"))
    }

    @Test
    fun `newest albums follow the library's first page, most recently added first`() = runTest {
        assertEquals(listOf("ytm:MPREb_Qwq4LVKn4lC", "ytm:MPREb_gDaohH1B2Wz"), source().albumOrder(config, "newest"))
        assertEquals(1, requests.size)
    }

    @Test
    fun `recently played albums come from history across its dated shelves`() = runTest {
        assertEquals(
            listOf("ytm:MPREb_d8kLLgkuT5I", "ytm:MPREb_XF4QSpP9p1l", "ytm:MPREb_Qwq4LVKn4lC", "ytm:MPREb_gDaohH1B2Wz"),
            source().albumOrder(config, "recent")
        )
        assertEquals(InnerTube.HISTORY, requests.single().second!!.getString("browseId"))
    }

    @Test
    fun `YouTube Music keeps no play counts, and a refusal gives no order`() = runTest {
        assertNull(source().albumOrder(config, "frequent"))
        assertTrue(requests.isEmpty())
        answerStatus = 401
        assertNull(source().albumOrder(config, "recent"))
    }

    @Test
    fun `catalogue search asks for songs only and gives playable Ondalune tracks`() = runTest {
        val found = source().searchCatalog(config, "imagine john lennon")!!
        val (req, body) = requests.single()
        assertEquals("/youtubei/v1/search?prettyPrint=false", req.path)
        assertEquals("imagine john lennon", body!!.getString("query"))
        assertEquals(InnerTube.SONGS_ONLY, body.getString("params"))
        assertEquals(5, found.size)
        val imagine = found.first()
        assertEquals("ytm:rAn-AWXtHv0", imagine.id)
        assertEquals(7L, imagine.serverId)
        assertFalse(imagine.starred)
        assertEquals("ytm:MPREb_gDaohH1B2Wz", imagine.albumId)
    }

    @Test
    fun `a refused search gives no results rather than an error`() = runTest {
        answerStatus = 401
        assertNull(source().searchCatalog(config, "imagine"))
    }
}
