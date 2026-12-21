package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.HttpStream
import java.util.concurrent.TimeUnit
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Opening a song the way Android's extractor does it (the start, past a 2.7 MB cover-art tag, back,
 * eight times) over a link with 150 ms of delay per answer. Android's own loader took 11.4 s for
 * this on the demo server; the budget is 1.5 s, and a few requests.
 */
@RunWith(RobolectricTestRunner::class)
class HttpStreamPerformanceTest {
    private val song = ByteArray(16_000_000) { (it % 253).toByte() }
    private lateinit var server: MockWebServer

    @Before
    fun start() {
        server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val spec = request.getHeader("Range")!!.removePrefix("bytes=")
                val from = spec.substringBefore('-').toInt()
                val to = minOf(spec.substringAfter('-').toInt(), song.size - 1)
                return MockResponse().setResponseCode(206)
                    .setHeader("Content-Range", "bytes $from-$to/${song.size}")
                    .setBody(Buffer().write(song, from, to - from + 1))
                    .setHeadersDelay(150, TimeUnit.MILLISECONDS)
            }
        }
        server.start()
    }

    @After
    fun stop() = server.shutdown()

    @Test
    fun openingPastALargeTagStaysWithinBudget() {
        val started = System.nanoTime()
        val s = HttpStream(server.url("/rest/stream.view?id=1").toString())
        val buf = ByteArray(8192)
        try {
            s.awaitAnswer()
            repeat(8) {
                s.read(0L, buf, 0, buf.size)
                s.read(2_702_498L, buf, 0, buf.size)
            }
            // And the first second of audio after the tag.
            var at = 2_702_498L
            while (at < 2_702_498L + 40_000) at += s.read(at, buf, 0, buf.size)
        } finally {
            s.close()
        }
        val ms = (System.nanoTime() - started) / 1_000_000L
        println("open past a 2.7 MB tag: $ms ms, ${s.requests} requests")
        assertTrue("took $ms ms (budget 1500)", ms < 1_500L)
        assertTrue("made ${s.requests} requests", s.requests <= 3)
    }
}
