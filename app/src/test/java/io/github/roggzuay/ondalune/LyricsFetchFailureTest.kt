package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.lyrics.LyricsStore
import io.github.roggzuay.ondalune.data.lyrics.ServerLyricsIndexer
import io.github.roggzuay.ondalune.data.lyrics.lyricsKey
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.network.LyricsServerUnreachable
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * A server that can't be reached must not be read as "this song has no lyrics". Without this, one
 * pass over a library while the server is asleep would write every song off for a month.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(ExperimentalCoroutinesApi::class)
class LyricsFetchFailureTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Before fun emptyTheStore() {
        File(app.filesDir, "lyrics").deleteRecursively()
    }

    private val song = SubsonicTrack(
        id = "s1", serverId = 7, title = "Song", artist = "Artist", artistId = "a",
        album = "Album", albumId = "al", durationSec = 200, bitRate = 0, suffix = "FLAC"
    )

    @Test fun `an unreachable server throws instead of answering no lyrics`() = runTest {
        val server = SubsonicServerConfig(
            // Port 1 refuses at once: a transport failure, not an HTTP answer.
            id = 7, name = "Off", baseUrl = "http://127.0.0.1:1/", username = "me", passwordOrToken = "x",
            sourceType = SourceType.SUBSONIC.name
        )
        val thrown = runCatching { OpenSubsonicClient().fetchTrackLyrics(server, song) }.exceptionOrNull()
        assertTrue("expected LyricsServerUnreachable, got $thrown", thrown is LyricsServerUnreachable)
    }

    @Test fun `that failure leaves the song to be asked about again`() = runTest {
        val store = LyricsStore(app)
        val result = ServerLyricsIndexer.run(listOf(song), store, pause = {}) {
            throw LyricsServerUnreachable(java.net.ConnectException("refused"))
        }

        assertEquals(0, result.asked)
        assertEquals(1, result.remaining)
        assertNull(store.serverMissAt(lyricsKey(7, "s1")))
        assertEquals(listOf(song), ServerLyricsIndexer.pending(listOf(song), store))
    }
}
