package io.github.roggzuay.ondalune.ytm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.util.concurrent.ConcurrentHashMap
import org.schabi.newpipe.extractor.downloader.Request as NpRequest
import org.schabi.newpipe.extractor.downloader.Response as NpResponse

/**
 * Turns a YouTube video id into an audio address the engine can open, through NewPipe Extractor.
 * Addresses expire after a few hours, so they are kept only in memory, until shortly before then.
 */
class YtmStreams(private val http: OkHttpClient, private val now: () -> Long = System::currentTimeMillis) {
    private val cache = ConcurrentHashMap<String, Pair<String, Long>>()

    init {
        initNewPipe(http)
    }

    suspend fun audioUrl(videoId: String): String = withContext(Dispatchers.IO) {
        cache[videoId]?.let { (url, expiresAt) -> if (now() < expiresAt) return@withContext url }
        val info = StreamInfo.getInfo(ServiceList.YouTube, "https://music.youtube.com/watch?v=$videoId")
        val stream = pickAudio(info.audioStreams) ?: error("YouTube offered no playable audio for this song")
        stream.content.also { cache[videoId] = it to expiry(it) }
    }

    /** Remembered until a minute before YouTube's `expire=` stamp; an hour when there is none. */
    internal fun expiry(url: String): Long {
        val expire = Regex("""[?&]expire=(\d+)""").find(url)?.groupValues?.get(1)?.toLongOrNull()
        return if (expire != null) expire * 1000 - 60_000 else now() + 3_600_000
    }

    companion object {
        @Volatile private var initialised = false

        @Synchronized private fun initNewPipe(http: OkHttpClient) {
            if (initialised) return
            NewPipe.init(OkHttpDownloader(http), Localization("en", "US"))
            initialised = true
        }

        /**
         * Opus 251 (≈160k) first, then AAC 140 (128k), then the highest bitrate: plain progressive
         * HTTP only, which MediaExtractor can open and seek.
         */
        fun pickAudio(streams: List<AudioStream>): AudioStream? {
            val progressive = streams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            // Some songs also carry dubbed or described tracks with the same itags; keep the original.
            val usable = progressive.filter { it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL }
                .ifEmpty { progressive }
            return usable.firstOrNull { it.itag == 251 }
                ?: usable.firstOrNull { it.itag == 140 }
                ?: usable.maxByOrNull { it.averageBitrate }
        }
    }
}

private class OkHttpDownloader(private val http: OkHttpClient) : Downloader() {
    override fun execute(request: NpRequest): NpResponse {
        val builder = Request.Builder().url(request.url()).header("User-Agent", InnerTube.USER_AGENT)
        request.headers().forEach { (name, values) ->
            builder.removeHeader(name)
            values.forEach { builder.addHeader(name, it) }
        }
        builder.method(request.httpMethod(), request.dataToSend()?.toRequestBody())
        http.newCall(builder.build()).execute().use { res ->
            return NpResponse(res.code, res.message, res.headers.toMultimap(), res.body?.string(), res.request.url.toString())
        }
    }
}
