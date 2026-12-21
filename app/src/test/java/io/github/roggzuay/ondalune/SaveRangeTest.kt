package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import java.io.File
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Saving a song (ahead of play, or to keep) asks for it by range, which YouTube sends at full speed. */
@RunWith(RobolectricTestRunner::class)
class SaveRangeTest {
    @get:Rule val folder = TemporaryFolder()

    private val song = SubsonicTrack(
        id = "s1", serverId = 1, title = "Song", artist = "x", artistId = "x", album = "a", albumId = "a",
        durationSec = 10, bitRate = 320, suffix = "opus"
    )

    @Test
    fun asksByRangeAndKeepsTheWholeAnswer() = runBlocking {
        val bytes = ByteArray(300_000) { (it % 251).toByte() }
        MockWebServer().use { server ->
            server.enqueue(
                MockResponse().setResponseCode(206)
                    .setHeader("Content-Range", "bytes 0-${bytes.size - 1}/${bytes.size}")
                    .setBody(Buffer().write(bytes))
            )
            server.start()
            val target = File(folder.root, "song.opus")
            val result = OpenSubsonicClient().downloadAudioStreamToFile(server.url("/videoplayback?id=1").toString(), song, target) { _, _ -> }
            assertTrue(result.exceptionOrNull()?.toString() ?: "", result.isSuccess)
            assertEquals("bytes=0-", server.takeRequest().getHeader("Range"))
            assertArrayEquals(bytes, target.readBytes())
        }
    }

    @Test
    fun aServerThatIgnoresTheRangeStillSavesTheSong() = runBlocking {
        val bytes = ByteArray(50_000) { (it % 13).toByte() }
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(bytes)))
            server.start()
            val target = File(folder.root, "song2.mp3")
            val result = OpenSubsonicClient().downloadAudioStreamToFile(server.url("/rest/stream.view").toString(), song, target) { _, _ -> }
            assertTrue(result.isSuccess)
            assertArrayEquals(bytes, target.readBytes())
        }
    }
}
