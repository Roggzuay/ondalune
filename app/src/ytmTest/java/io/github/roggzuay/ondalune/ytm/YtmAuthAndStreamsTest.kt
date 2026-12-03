package io.github.roggzuay.ondalune.ytm

import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.services.youtube.ItagItem
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod

class YtmAuthAndStreamsTest {

    private val jar = "PREF=f1=50000000; SID=abc; SAPISID=abcXYZ; __Secure-3PAPISID=other; HSID=h"

    @Test
    fun `cookie reads one value out of the header`() {
        assertEquals("abc", YtmAuth.cookie(jar, "SID"))
        assertEquals("f1=50000000", YtmAuth.cookie(jar, "PREF"))
        assertNull(YtmAuth.cookie(jar, "MISSING"))
        assertNull(YtmAuth.cookie("EMPTY=; X=1", "EMPTY"))
    }

    @Test
    fun `SAPISID falls back to the secure cookie`() {
        assertEquals("abcXYZ", YtmAuth.sapisid(jar))
        assertEquals("other", YtmAuth.sapisid("__Secure-3PAPISID=other"))
        assertNull(YtmAuth.sapisid("SID=abc"))
    }

    @Test
    fun `signed in needs a SAPISID`() {
        assertTrue(YtmAuth.isSignedIn(jar))
        assertFalse(YtmAuth.isSignedIn("SID=abc; HSID=h"))
        assertFalse(YtmAuth.isSignedIn(""))
    }

    @Test
    fun `authorization header matches YouTube's SAPISIDHASH`() {
        // sha1("1700000000 abcXYZ https://music.youtube.com")
        assertEquals(
            "SAPISIDHASH 1700000000_34d552b6c0166a4e29b6407ec5acba6dd69c1d09",
            YtmAuth.authorization("abcXYZ", 1_700_000_000L)
        )
    }

    @Test
    fun `stream addresses are kept until a minute before they expire`() {
        val streams = YtmStreams(OkHttpClient()) { 1_000L }
        assertEquals(1_800_000_000L * 1000 - 60_000, streams.expiry("https://rr1.googlevideo.com/videoplayback?expire=1800000000&itag=251"))
        assertEquals(1_000L + 3_600_000, streams.expiry("https://rr1.googlevideo.com/videoplayback?itag=251"))
    }

    private fun audio(itag: Int, kbps: Int, progressive: Boolean = true, track: AudioTrackType? = null): AudioStream =
        AudioStream.Builder()
            .setId("$itag-$track")
            .setContent("https://example.invalid/$itag/$track", true)
            .setMediaFormat(if (itag == 140) MediaFormat.M4A else MediaFormat.WEBMA_OPUS)
            .setDeliveryMethod(if (progressive) DeliveryMethod.PROGRESSIVE_HTTP else DeliveryMethod.DASH)
            .setAverageBitrate(kbps)
            .setItagItem(ItagItem.getItag(itag))
            .apply { if (track != null) setAudioTrackType(track).setAudioTrackId(track.name).setAudioTrackName(track.name) }
            .build()

    @Test
    fun `opus 251 wins over aac 140`() {
        assertEquals(251, YtmStreams.pickAudio(listOf(audio(140, 128), audio(251, 160), audio(250, 70)))!!.itag)
    }

    @Test
    fun `aac 140 when there is no opus 251`() {
        assertEquals(140, YtmStreams.pickAudio(listOf(audio(249, 50), audio(140, 128)))!!.itag)
    }

    @Test
    fun `otherwise the highest bitrate`() {
        assertEquals(250, YtmStreams.pickAudio(listOf(audio(249, 50), audio(250, 70)))!!.itag)
    }

    @Test
    fun `dash only streams are not playable`() {
        assertNull(YtmStreams.pickAudio(listOf(audio(251, 160, progressive = false))))
        assertNull(YtmStreams.pickAudio(emptyList()))
    }

    @Test
    fun `the original track wins over a dubbed one`() {
        val picked = YtmStreams.pickAudio(listOf(audio(251, 160, track = AudioTrackType.DUBBED), audio(251, 160, track = AudioTrackType.ORIGINAL)))
        assertEquals(AudioTrackType.ORIGINAL, picked!!.audioTrackType)
    }

    @Test
    fun `sign-in user agent drops the WebView markers and keeps the rest`() {
        val wv = "Mozilla/5.0 (Linux; Android 15; SM-S928B Build/AP3A; wv) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Version/4.0 Chrome/131.0.6778.135 Mobile Safari/537.36"
        assertEquals(
            "Mozilla/5.0 (Linux; Android 15; SM-S928B Build/AP3A) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/131.0.6778.135 Mobile Safari/537.36",
            browserUserAgent(wv)
        )
    }

    @Test
    fun `a plain browser user agent is left alone`() {
        val chrome = "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        assertEquals(chrome, browserUserAgent(chrome))
        assertEquals("", browserUserAgent(""))
    }
}
