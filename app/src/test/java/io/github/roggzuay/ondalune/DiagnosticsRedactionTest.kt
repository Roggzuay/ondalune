package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.diagnostics.Redactor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A shared report must hold nothing that signs in or says who or where the user is. */
class DiagnosticsRedactionTest {
    private fun clean(s: String, vararg mine: String) = Redactor.clean(s, mine.toList())

    private fun assertGone(out: String, vararg secrets: String) =
        secrets.forEach { assertFalse("'$it' left in: $out", out.contains(it, ignoreCase = true)) }

    @Test
    fun `subsonic requests lose the server, user, token and salt but keep the endpoint`() {
        val out = clean(
            "E ExoPlayer: Source error https://music.rogg.example:4533/rest/stream.view?u=rogg&t=26719a1196d2a940705a59634eb18eab&s=c19b2d&v=1.16.1&c=Ondalune&id=tr-1"
        )
        assertGone(out, "rogg", "26719a1196d2a940705a59634eb18eab", "c19b2d", "music.rogg.example", "tr-1")
        assertTrue(out, out.contains("https://server/rest/stream.view?<removed>"))
    }

    @Test
    fun `a password sent in the clear and an api key are removed even outside an address`() {
        val out = clean("ping failed for p=enc:68756e746572 apiKey=AbCdEf123456 user=alice") // gitleaks:allow (made-up key)
        assertGone(out, "68756e746572", "AbCdEf123456", "alice")
    }

    @Test
    fun `jellyfin tokens in headers and queries are removed`() {
        val out = clean(
            "X-Emby-Token: 0123456789abcdef0123456789abcdef\n" + // gitleaks:allow (made-up token)
                "Authorization: MediaBrowser Client=\"Ondalune\", Token=\"feedfacefeedface\"\n" +
                "GET http://10.0.0.5:8096/Audio/abc/universal?api_key=deadbeefdeadbeef&UserId=u1"
        )
        assertGone(out, "0123456789abcdef0123456789abcdef", "feedfacefeedface", "deadbeefdeadbeef", "10.0.0.5")
        assertTrue(out, out.contains("http://server/Audio/abc/universal?<removed>"))
    }

    @Test
    fun `google sign-in cookies and the request signature are removed`() {
        val out = clean(
            "Cookie: SAPISID=AbC/dEf; __Secure-3PAPISID=XyZ; LOGIN_INFO=AFmmF2sw\n" +
                "sent Authorization SAPISIDHASH 1733212800_9f86d081884c7d659a2feaa0c55ad015a3bf4f1b\n" +
                "jar was SID=g.a000abc; HSID=AqWe; SSID=Ab12; __Secure-1PSIDTS=sidts-CjEB"
        )
        assertGone(out, "AbC/dEf", "XyZ", "AFmmF2sw", "9f86d081884c7d659a2feaa0c55ad015a3bf4f1b", "g.a000abc", "AqWe", "Ab12", "sidts-CjEB")
    }

    @Test
    fun `youtube stream addresses keep their host but lose the signed query, which holds the phone's address`() {
        val out = clean(
            "HttpDataSource failed https://rr3---sn-4g5e6nzs.googlevideo.com/videoplayback?expire=1733&ip=203.0.113.7&sig=AOq0QJ8&n=Xy"
        )
        assertGone(out, "203.0.113.7", "AOq0QJ8", "sn-4g5e6nzs")
        assertTrue(out, out.contains("https://googlevideo.com/videoplayback?<removed>"))
    }

    @Test
    fun `public services stay readable`() {
        val out = clean("POST https://music.youtube.com/youtubei/v1/browse?prettyPrint=false -> 401")
        assertTrue(out, out.contains("https://music.youtube.com/youtubei/v1/browse?<removed> -> 401"))
    }

    @Test
    fun `this phone's own server values are removed wherever they appear`() {
        val out = clean(
            "Sync of Rogg's NAS at nas.home.arpa by roggzuay failed: hunter2-long-password",
            "https://nas.home.arpa", "nas.home.arpa", "roggzuay", "hunter2-long-password"
        )
        assertGone(out, "nas.home.arpa", "roggzuay", "hunter2-long-password")
    }

    @Test
    fun `emails and addresses are removed, version numbers and loopback are not`() {
        val out = clean("user someone.else+music@proton.me on 192.168.1.20 and fe80:0:0:0:1:2:3:4, app 1.8.1.2-preview, local 127.0.0.1")
        assertGone(out, "someone.else", "proton.me", "192.168.1.20", "fe80:0:0:0:1:2:3:4")
        assertTrue(out, out.contains("1.8.1.2-preview"))
        assertTrue(out, out.contains("127.0.0.1"))
    }

    @Test
    fun `ordinary log lines pass through unchanged`() {
        val line = "12-03 10:00:01.123  4242  4260 W Ondalune: LibrarySync: 3 albums had no cover"
        assertEquals(line, clean(line))
    }

    @Test
    fun `short or blank known values are ignored instead of shredding the text`() {
        val line = "I Ondalune: a b ab started"
        assertEquals(line, clean(line, "a", "ab", "  "))
    }

    @Test
    fun `host names in network errors without an address are removed`() {
        val out = clean(
            "java.net.UnknownHostException: Unable to resolve host \"navi.rogg.example\": No address\n" +
                "java.net.ConnectException: Failed to connect to music.home.example/10.1.2.3:4533"
        )
        assertGone(out, "navi.rogg.example", "music.home.example", "10.1.2.3")
        assertTrue(out, out.contains("Unable to resolve host \"server"))
    }

    @Test
    fun `public hosts in network errors stay readable`() {
        val out = clean("Unable to resolve host \"music.youtube.com\": No address")
        assertTrue(out, out.contains("music.youtube.com"))
    }

    @Test
    fun `each cookie in a jar is removed even when logged on its own`() {
        val jar = "LSID=lsidvalue123456; OSID=osidvalue987654; a=b"
        assertEquals(listOf("lsidvalue123456", "osidvalue987654"), Redactor.cookieValues(jar))
        val out = clean("token refresh saw osidvalue987654 alone", *(Redactor.cookieValues(jar) + jar).toTypedArray())
        assertGone(out, "osidvalue987654")
    }
}
