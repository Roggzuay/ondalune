package io.github.roggzuay.ondalune

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.PingDiagnosticResult
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient.LibrarySnapshot
import io.github.roggzuay.ondalune.data.repository.OndaluneRepository
import io.github.roggzuay.ondalune.data.source.MusicSource
import io.github.roggzuay.ondalune.ytm.YouTubeMusic
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Adding a server: refused sign-ins aren't kept, signing in again doesn't add a copy, YouTube Music joins. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ServerSaveTest {
    private lateinit var db: OndaluneDatabase
    private lateinit var repo: OndaluneRepository
    private val fake = FakeSource()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), OndaluneDatabase::class.java)
            .allowMainThreadQueries().build()
        repo = OndaluneRepository(db.dao(), OpenSubsonicClient(), sourceFor = { fake })
    }

    @After
    fun tearDown() = db.close()

    private fun navidrome(user: String = "rogg", url: String = "https://music.example") =
        SubsonicServerConfig(name = "Rogg's", baseUrl = url, username = user, passwordOrToken = "pw", isActive = true)

    private val ytm = SubsonicServerConfig(
        name = "YouTube Music", baseUrl = "https://music.youtube.com", username = "youtube",
        passwordOrToken = "SAPISID=x", isActive = true, sourceType = SourceType.YOUTUBE_MUSIC.name
    )

    private fun rows() = runBlocking { db.dao().getAllServersOnce() }

    @Test
    fun `a server that refuses the sign-in is not kept`() = runBlocking {
        fake.accept = false
        val (saved, diag) = repo.saveAndActivateServer(navidrome())
        assertFalse(diag.success)
        assertEquals(0L, saved.id)
        assertTrue(rows().isEmpty())
    }

    @Test
    fun `a refused sign-in leaves the saved server as it was`() = runBlocking {
        val (first, _) = repo.saveAndActivateServer(navidrome())
        fake.accept = false
        repo.saveAndActivateServer(first.copy(username = "wrong"))
        assertEquals(listOf("rogg"), rows().map { it.username })
    }

    @Test
    fun `signing in again to the same server updates it instead of adding a copy`() = runBlocking {
        repo.saveAndActivateServer(navidrome())
        repo.saveAndActivateServer(navidrome(user = "Rogg", url = "https://MUSIC.example/"))
        assertEquals(1, rows().size)
        assertEquals("Rogg", rows().single().username)
    }

    @Test
    fun `another user on the same address is another server`() = runBlocking {
        repo.saveAndActivateServer(navidrome())
        repo.saveAndActivateServer(navidrome(user = "alex"))
        assertEquals(2, rows().size)
    }

    @Test
    fun `YouTube Music joins the server in use instead of replacing it`() = runBlocking {
        assumeTrue("YouTube Music is only in the GitHub build", YouTubeMusic.AVAILABLE)
        val (server, _) = repo.saveAndActivateServer(navidrome())
        val (music, diag) = repo.saveAndActivateServer(ytm)
        assertTrue(diag.success)
        assertFalse(music.isActive)
        assertEquals(server.id, repo.activeServer()!!.id)
        assertEquals(listOf(music.id), repo.companionSources().map { it.id })
        assertEquals("its library still syncs", 1, db.dao().getTracksForServerOnce(music.id).size)
    }

    @Test
    fun `YouTube Music on its own is the source in use`() = runBlocking {
        val (music, _) = repo.saveAndActivateServer(ytm)
        assertTrue(music.isActive)
        assertEquals(music.id, repo.activeServer()!!.id)
        assertTrue(repo.companionSources().isEmpty())
    }

    @Test
    fun `switching to a server makes YouTube Music a companion again`() = runBlocking {
        assumeTrue("YouTube Music is only in the GitHub build", YouTubeMusic.AVAILABLE)
        val (music, _) = repo.saveAndActivateServer(ytm)
        val (server, _) = repo.saveAndActivateServer(navidrome())
        assertEquals(server.id, repo.activeServer()!!.id)
        assertEquals(listOf(music.id), repo.companionSources().map { it.id })
    }

    @Test
    fun `tapping YouTube Music in Settings keeps the server in use, and both in the library`() = runBlocking {
        assumeTrue("YouTube Music is only in the GitHub build", YouTubeMusic.AVAILABLE)
        val (server, _) = repo.saveAndActivateServer(navidrome())
        val (music, _) = repo.saveAndActivateServer(ytm)
        val diag = repo.switchActiveServer(music)
        assertTrue("it is still checked", diag.success)
        assertEquals(server.id, repo.activeServer()!!.id)
        assertEquals(listOf(music.id), repo.companionSources().map { it.id })
    }

    @Test
    fun `switching between two servers still switches`() = runBlocking {
        val (first, _) = repo.saveAndActivateServer(navidrome())
        val (second, _) = repo.saveAndActivateServer(navidrome(user = "guest"))
        repo.switchActiveServer(first)
        assertEquals(first.id, repo.activeServer()!!.id)
        repo.switchActiveServer(second)
        assertEquals(second.id, repo.activeServer()!!.id)
    }

    @Test
    fun `a library left with YouTube Music in place of the server gets the server back at launch`() = runBlocking {
        // What tapping YouTube Music in Settings did before: the server's songs left the library.
        val serverId = db.dao().insertServer(navidrome().copy(isActive = false))
        val musicId = db.dao().insertServer(ytm.copy(isActive = true))
        assertEquals(serverId, repo.ensureSeeded().id)
        assertEquals(serverId, repo.activeServer()!!.id)
        if (YouTubeMusic.AVAILABLE) assertEquals(listOf(musicId), repo.companionSources().map { it.id })
    }

    @Test
    fun `YouTube Music with no server of its own to join stays the one in use at launch`() = runBlocking {
        val musicId = db.dao().insertServer(ytm.copy(isActive = true))
        assertEquals(musicId, repo.ensureSeeded().id)
    }

    @Test
    fun `YouTube Music joins only a server of your own`() {
        val server = navidrome()
        val demo = server.copy(isDemoServer = true)
        val phone = server.copy(sourceType = SourceType.LOCAL.name)
        assertTrue(OndaluneRepository.joinsAServer(ytm, listOf(ytm, server)))
        assertFalse("the demo is not one to join", OndaluneRepository.joinsAServer(ytm, listOf(ytm, demo)))
        assertFalse("nor is this phone's music", OndaluneRepository.joinsAServer(ytm, listOf(ytm, phone)))
        assertFalse("a server never joins another", OndaluneRepository.joinsAServer(server, listOf(server, navidrome(user = "guest"))))
    }

    @Test
    fun `a build without YouTube Music keeps a YouTube Music row out of the companions`() = runBlocking {
        assumeFalse("the GitHub build uses the row as a companion", YouTubeMusic.AVAILABLE)
        // What the GitHub build leaves behind when the F-Droid build is installed over it.
        val musicId = db.dao().insertServer(ytm.copy(isActive = false))
        val (server, _) = repo.saveAndActivateServer(navidrome())
        assertEquals(server.id, repo.activeServer()!!.id)
        assertTrue(repo.companionSources().none { it.id == musicId })
    }

    @Test
    fun `same server compares kind, address and user`() {
        assertTrue(OndaluneRepository.sameServer(navidrome(), navidrome(user = " ROGG ", url = "https://music.example/")))
        assertFalse(OndaluneRepository.sameServer(navidrome(), navidrome(user = "alex")))
        assertFalse(OndaluneRepository.sameServer(navidrome(), navidrome(url = "https://other.example")))
        assertFalse(OndaluneRepository.sameServer(navidrome(), navidrome().copy(sourceType = SourceType.JELLYFIN.name)))
        assertFalse(OndaluneRepository.sameServer(navidrome().copy(isDemoServer = true), navidrome()))
    }

    private class FakeSource : MusicSource {
        var accept = true
        override suspend fun ping(server: SubsonicServerConfig) =
            PingDiagnosticResult(success = accept, statusMessage = if (accept) "ok" else "Wrong username or password")
        override suspend fun fetchLibrary(server: SubsonicServerConfig, onProgress: (Int) -> Unit) = LibrarySnapshot(
            tracks = listOf(
                SubsonicTrack(
                    id = "s${server.sourceType}", serverId = server.id, title = "Song", artist = "Artist", artistId = "ar",
                    album = "Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC"
                )
            ),
            complete = true
        )
        override suspend fun playablePath(server: SubsonicServerConfig, track: SubsonicTrack) = null
        override suspend fun lyrics(server: SubsonicServerConfig, track: SubsonicTrack) = TrackLyricsResult()
    }

    @Test
    fun `hearting a song from beyond the library adds it, hearted`() = runBlocking {
        val (music, _) = repo.saveAndActivateServer(ytm)
        val found = SubsonicTrack(
            id = "ytm:new", serverId = music.id, title = "Found", artist = "A", artistId = "a",
            album = "Al", albumId = "al", durationSec = 200, bitRate = 160, suffix = "OPUS"
        )
        repo.toggleStarTrack(music, found)
        val added = db.dao().getTracksForServerOnce(music.id).single { it.id == "ytm:new" }
        assertTrue(added.starred)
        assertTrue(added.starredAtMs > 0)
    }

    @Test
    fun `un-hearting a song not in the library adds nothing`() = runBlocking {
        val (music, _) = repo.saveAndActivateServer(ytm)
        val before = db.dao().getTracksForServerOnce(music.id).size
        val found = SubsonicTrack(
            id = "ytm:gone", serverId = music.id, title = "Gone", artist = "A", artistId = "a",
            album = "Al", albumId = "al", durationSec = 200, bitRate = 160, suffix = "OPUS", starred = true
        )
        repo.toggleStarTrack(music, found)
        assertEquals(before, db.dao().getTracksForServerOnce(music.id).size)
    }
}
