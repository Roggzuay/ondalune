package io.github.roggzuay.ondalune

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.audio.OndaluneAudioEngine
import io.github.roggzuay.ondalune.audio.PcmSource
import io.github.roggzuay.ondalune.audio.QueuedSource
import io.github.roggzuay.ondalune.audio.StreamLostException
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * A streamed song that loses its connection mid-way: the engine opens it again from where it
 * stopped, by itself, and Play does the same once it has stopped trying. The server here stands in
 * for the user's music server and records each time the song is asked for again.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EngineStreamRecoveryTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val engine = OndaluneAudioEngine(app, OpenSubsonicClient(), scope)
    private lateinit var server: MockWebServer
    private lateinit var config: SubsonicServerConfig
    private val rate = 48_000

    /** Plays about [goodFrames] of silence, then fails with [failure], as a stream does when the network goes. */
    private class FailingSource(private val goodFrames: Long, private val failure: () -> Exception) : PcmSource {
        override val sampleRate = 48_000
        override val durationFrames = 200L * 48_000
        override var positionFrames = 0L
        override fun read(dst: FloatArray, offset: Int, frames: Int): Int {
            // Like the decoder: it waits for the bytes and throws, rather than giving a short read
            // (which the mixer takes for the end of the song).
            if (positionFrames + frames > goodFrames) throw failure()
            dst.fill(0f, offset * 2, (offset + frames) * 2)
            positionFrames += frames
            return frames
        }
        override fun seekTo(ms: Long) { positionFrames = ms * sampleRate / 1000L }
        override fun release() {}
    }

    private val song = SubsonicTrack(
        id = "song-1", serverId = 1, title = "Song", artist = "x", artistId = "x", album = "a", albumId = "a",
        durationSec = 200, bitRate = 320, suffix = "mp3"
    )

    @Before
    fun start() {
        server = MockWebServer()
        // Whatever is asked for is gone now: the attempt is seen, and it ends there.
        server.dispatcher = object : okhttp3.mockwebserver.Dispatcher() {
            override fun dispatch(request: okhttp3.mockwebserver.RecordedRequest) = MockResponse().setResponseCode(404)
        }
        server.start()
        config = SubsonicServerConfig(id = 1, name = "s", baseUrl = server.url("/").toString(), username = "u", passwordOrToken = "p")
    }

    @After
    fun stop() {
        scope.cancel()
        server.shutdown()
    }

    private fun waitFor(what: String, timeoutMs: Long = 8_000L, check: () -> Boolean) {
        val until = System.currentTimeMillis() + timeoutMs
        while (!check()) {
            if (System.currentTimeMillis() > until) throw AssertionError("timed out waiting for $what")
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    /** Requests for this song's stream the server has seen, waiting up to [ms] for the first. */
    private fun streamRequest(ms: Long) = server.takeRequest(ms, TimeUnit.MILLISECONDS)?.takeIf {
        it.path.orEmpty().contains("stream") && it.path.orEmpty().contains("id=song-1")
    }

    private fun loseTheConnectionAfter(frames: Long, failure: () -> Exception = { StreamLostException("Stream stalled") }) {
        engine.startPcmPipeline(QueuedSource(song, FailingSource(frames, failure), 200_000L, streamedFrom = config))
    }

    @Test
    fun aStreamThatLosesItsConnectionIsOpenedAgainWhereItStopped() {
        loseTheConnectionAfter(rate / 2L)
        waitFor("the engine to wait for the connection") { engine.isBuffering.value && !engine.isPlaying.value }
        assertNull("no error while it tries again", engine.audioSessionError.value)
        assertTrue("keeps its place: ${engine.positionMs.value}", engine.positionMs.value in 300L..1_000L)
        // The first wait is a second; the song is then asked for again, from the same server.
        val again = run {
            var r: okhttp3.mockwebserver.RecordedRequest? = null
            waitFor("the song to be asked for again") { r = streamRequest(50); r != null }
            r
        }
        assertNotNull(again)
        assertTrue("asks by range: ${again!!.getHeader("Range")}", again.getHeader("Range").orEmpty().startsWith("bytes="))
        // The server no longer has it: that is no lost connection, so it says so and stops trying.
        waitFor("the refusal to show") { engine.audioSessionError.value != null }
        assertEquals("HTTP 404", engine.audioSessionError.value)
        assertFalse(engine.isBuffering.value)
        assertNull("not asked for again", streamRequest(2_500))
    }

    @Test
    fun playAfterPausingTheWaitOpensItAgainAtOnce() {
        loseTheConnectionAfter(rate / 2L)
        waitFor("the engine to wait for the connection") { engine.isBuffering.value }
        // Pause while it waits: no more tries by itself.
        shadowOf(Looper.getMainLooper()).idle()
        engine.pausePlayback()
        assertFalse(engine.isBuffering.value)
        assertNull("no try while paused", streamRequest(1_600))
        // Play: before, this unpaused a pipeline that was gone and nothing played.
        engine.togglePlayPause()
        var r: okhttp3.mockwebserver.RecordedRequest? = null
        waitFor("Play to ask for the song again") { r = streamRequest(50); r != null }
    }

    @Test
    fun aSongThatCantDecodeIsNotTriedAgain() {
        loseTheConnectionAfter(rate / 2L) { IllegalStateException("decoder broke") }
        waitFor("the error to show") { engine.audioSessionError.value != null }
        assertFalse(engine.isBuffering.value)
        assertEquals("decoder broke", engine.audioSessionError.value)
        assertNull("not asked for again", streamRequest(1_600))
    }

    @Test
    fun aSongFromThisDeviceIsNotTriedAgain() {
        engine.startPcmPipeline(QueuedSource(song, FailingSource(rate / 2L) { IOException("read error") }, 200_000L, streamedFrom = null))
        waitFor("the error to show") { engine.audioSessionError.value != null }
        assertFalse(engine.isBuffering.value)
        assertNull(streamRequest(1_600))
    }

    @Test
    fun aSongLeftBehindThatFailsLaterDoesNotStopTheNextOne() {
        // Song A's read is stuck on a dead connection, as HttpStream's is until its stall.
        val stuck = CountDownLatch(1)
        val reachedTheGap = CountDownLatch(1)
        val a = object : PcmSource by FailingSource(Long.MAX_VALUE, { error("unused") }) {
            override val sampleRate = 48_000
            var read = 0L
            override fun read(dst: FloatArray, offset: Int, frames: Int): Int {
                if (read > rate / 2L) {
                    reachedTheGap.countDown()
                    stuck.await()
                    throw StreamLostException("Stream stalled")
                }
                dst.fill(0f, offset * 2, (offset + frames) * 2)
                read += frames
                return frames
            }
        }
        engine.startPcmPipeline(QueuedSource(song, a, 200_000L, streamedFrom = config))
        assertTrue(reachedTheGap.await(5, TimeUnit.SECONDS))
        // You skip on to a song on the phone while A hangs.
        engine.release()
        val b = song.copy(id = "song-2", title = "Next")
        val bStopped = CountDownLatch(1)
        val bSource = object : PcmSource by FailingSource(Long.MAX_VALUE, { error("unused") }) {
            override fun release() = bStopped.countDown()
        }
        engine.startPcmPipeline(QueuedSource(b, bSource, 200_000L, streamedFrom = null))
        // A gives up only now. Before, that switched off the flag B's loop runs on, and B fell silent.
        stuck.countDown()
        assertFalse("B was stopped by A's failure", bStopped.await(1_500, TimeUnit.MILLISECONDS))
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse("A brought itself back over B", engine.isBuffering.value)
        assertNull(engine.audioSessionError.value)
        assertNull("A was asked for again", streamRequest(1_000))
    }
}
