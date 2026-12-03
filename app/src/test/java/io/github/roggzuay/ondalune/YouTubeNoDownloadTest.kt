package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.audio.mayBeSavedAhead
import io.github.roggzuay.ondalune.data.local.OndaluneDownloadManager
import io.github.roggzuay.ondalune.data.local.STREAM_ONLY
import io.github.roggzuay.ondalune.data.model.OfflineDownloadState
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.canDownload
import io.github.roggzuay.ondalune.data.model.isFromYouTube
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** YouTube Music songs stream only: nothing from YouTube is ever saved to the phone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YouTubeNoDownloadTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun track(id: String, serverId: Long = 1L) = SubsonicTrack(
        id = id, serverId = serverId, title = "Song", artist = "Artist", artistId = "ar",
        album = "Album", albumId = "al", durationSec = 200, bitRate = 320, suffix = "mp3"
    )

    @Test
    fun `server songs can be downloaded, YouTube and phone songs cannot`() {
        assertTrue(track("tr-1").canDownload)
        assertFalse(track("ytm:dQw4w9WgXcQ").canDownload)
        assertTrue(track("ytm:dQw4w9WgXcQ").isFromYouTube)
        assertFalse(track("local:42").canDownload)
        assertFalse(track("local:42").isFromYouTube)
    }

    @Test
    fun `an id that merely contains ytm is still a server song`() {
        assertTrue(track("album-ytm:1").canDownload)
        assertTrue(track("YTM-1").canDownload)
    }

    @Test
    fun `the download manager refuses a YouTube song and writes nothing`() = runBlocking {
        val dao = OndaluneDatabase.getInstance(app).dao()
        val server = SubsonicServerConfig(name = "Home", baseUrl = "https://music.example/", username = "u", passwordOrToken = "p")
        val manager = OndaluneDownloadManager(app, dao, OpenSubsonicClient(), this)

        val job = manager.enqueueTrackDownload(server, track("ytm:abc123", server.id))
        job.join()

        assertTrue(job.isCompleted)
        assertTrue(dao.getDownloadsForServerOnce(server.id).none { it.trackId == "ytm:abc123" })
    }

    @Test
    fun `the download manager refuses anything from a YouTube Music source`() = runBlocking {
        val dao = OndaluneDatabase.getInstance(app).dao()
        val ytm = SubsonicServerConfig(
            id = 9_001L, name = "YouTube Music", baseUrl = "https://music.youtube.com/", username = "youtube",
            passwordOrToken = "cookies", sourceType = SourceType.YOUTUBE_MUSIC.name
        )
        val manager = OndaluneDownloadManager(app, dao, OpenSubsonicClient(), this)

        manager.enqueueAlbumDownload(ytm, listOf(track("odd-id", ytm.id))).forEach { it.join() }

        assertTrue(dao.getDownloadsForServerOnce(ytm.id).isEmpty())
    }

    @Test
    fun `a direct download, as resume and retry use, refuses a YouTube song too`() = runBlocking {
        val dao = OndaluneDatabase.getInstance(app).dao()
        val server = SubsonicServerConfig(id = 9_002L, name = "Home", baseUrl = "https://music.example/", username = "u", passwordOrToken = "p")
        val manager = OndaluneDownloadManager(app, dao, OpenSubsonicClient(), this)

        val result = manager.downloadTrackNow(server, track("ytm:direct1", server.id))

        assertEquals(OfflineDownloadState.FAILED.name, result.status)
        assertEquals(STREAM_ONLY, result.errorMessage)
        assertTrue(dao.getDownloadsForServerOnce(server.id).isEmpty())
        assertFalse(java.io.File(result.localFilePath).exists())
    }

    @Test
    fun `songs coming up are saved ahead from a server, never from YouTube`() {
        val home = SubsonicServerConfig(id = 1L, name = "Home", baseUrl = "https://music.example/", username = "u", passwordOrToken = "p")
        val ytm = home.copy(id = 2L, sourceType = SourceType.YOUTUBE_MUSIC.name)
        assertTrue(mayBeSavedAhead(track("tr-1"), home))
        assertFalse(mayBeSavedAhead(track("ytm:abc"), home))
        assertFalse(mayBeSavedAhead(track("odd-id", 2L), ytm))
        assertFalse(mayBeSavedAhead(track("tr-1"), home.copy(isDemoServer = true)))
    }
}
