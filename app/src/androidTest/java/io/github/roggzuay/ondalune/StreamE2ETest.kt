package io.github.roggzuay.ondalune

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.audio.CodecPcmSource
import io.github.roggzuay.ondalune.audio.OpenedAudio
import java.io.IOException
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.math.PI
import kotlin.math.sin
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A song streamed from a server, read by the phone's own extractor and decoder through the app's
 * ranged reader: it plays whole, every request asks for a range, and a connection that goes mid-song
 * is reported as such rather than as the end of the song.
 */
@RunWith(AndroidJUnit4::class)
class StreamE2ETest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val rate = 44_100
    private val seconds = 20
    private val song = wav(seconds)
    private val ranges = CopyOnWriteArrayList<String?>()
    private lateinit var server: ServerSocket
    /** Bytes the server sends before it stops answering (-1: all of them). */
    @Volatile private var cutAt = -1

    @Before
    fun start() {
        server = ServerSocket(0)
        Thread {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                Thread { serve(socket) }.start()
            }
        }.start()
    }

    @After
    fun stop() {
        server.close()
    }

    private val url get() = "http://127.0.0.1:${server.localPort}/rest/stream.view?id=song"

    /** One request: answers its range, up to [cutAt] at most. */
    private fun serve(socket: Socket) {
        socket.use { s ->
        val reader = s.getInputStream().bufferedReader()
        reader.readLine() ?: return
        var range: String? = null
        while (true) {
            val line = reader.readLine() ?: return
            if (line.isEmpty()) break
            if (line.startsWith("Range:", ignoreCase = true)) range = line.substringAfter(':').trim()
        }
        ranges += range
        val cut = cutAt
        val spec = range?.removePrefix("bytes=")
        val from = spec?.substringBefore('-')?.toIntOrNull() ?: 0
        if (cut in 0..from) return // Gone: the connection closes without an answer.
        val to = (spec?.substringAfter('-')?.toIntOrNull() ?: (song.size - 1)).coerceAtMost(song.size - 1)
        val head = "HTTP/1.1 206 Partial Content\r\nContent-Type: audio/wav\r\n" +
            "Content-Range: bytes $from-$to/${song.size}\r\nContent-Length: ${to - from + 1}\r\nConnection: close\r\n\r\n"
        val out = s.getOutputStream()
        out.write(head.toByteArray())
        val end = if (cut >= 0) minOf(to + 1, cut) else to + 1
        runCatching { out.write(song, from, end - from); out.flush() }
        }
    }

    /** A 16-bit stereo WAV of a 440 Hz tone. */
    private fun wav(seconds: Int): ByteArray {
        val frames = rate * seconds
        val data = frames * 4
        val b = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN)
        b.put("RIFF".toByteArray()).putInt(36 + data).put("WAVE".toByteArray())
        b.put("fmt ".toByteArray()).putInt(16).putShort(1).putShort(2).putInt(rate).putInt(rate * 4).putShort(4).putShort(16)
        b.put("data".toByteArray()).putInt(data)
        for (i in 0 until frames) {
            val v = (sin(2 * PI * 440 * i / rate) * 8000).toInt().toShort()
            b.putShort(v).putShort(v)
        }
        return b.array()
    }

    @Test
    fun aStreamPlaysWholeThroughTheAppsOwnReader() {
        val opened = OpenedAudio.open(context, url, ownHttp = true)
        assertNotNull("opened", opened)
        assertNotNull("read through the app's reader", opened!!.stream)
        val source = CodecPcmSource.from(opened)
        assertNotNull("decodes", source)
        val buffer = FloatArray(4096 * 2)
        var frames = 0L
        while (true) {
            val n = source!!.read(buffer, 0, 4096)
            if (n <= 0) break
            frames += n
        }
        source!!.release()
        assertEquals(rate.toLong() * seconds, frames)
        assertTrue("$ranges", ranges.isNotEmpty() && ranges.all { it != null && it.startsWith("bytes=") })
    }

    @Test
    fun aConnectionLostMidSongIsAnErrorNotTheEnd() {
        cutAt = 1_000_000 // About 5.7 s of the 20.
        val source = CodecPcmSource.from(OpenedAudio.open(context, url, ownHttp = true)!!)!!
        val buffer = FloatArray(4096 * 2)
        var frames = 0L
        try {
            while (true) {
                val n = source.read(buffer, 0, 4096)
                if (n <= 0) fail("the song ended at ${frames / rate} s instead of reporting the lost connection")
                frames += n
            }
        } catch (e: IOException) {
            // What the player picks the song up again from.
            assertTrue("stopped near the cut: ${frames / rate} s", frames in (rate * 4L)..(rate * 6L))
        } finally {
            source.release()
        }
    }
}
