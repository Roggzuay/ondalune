package io.github.roggzuay.ondalune.ytm

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YtmSignInPolicyTest {
    @Test
    fun `Google account and YouTube HTTPS pages are allowed`() {
        listOf(
            "https://accounts.google.com/ServiceLogin",
            "https://accounts.google.com:443/signin/v2/challenge",
            "https://myaccount.google.com/",
            "https://music.youtube.com/",
            "https://www.youtube.com/signin",
            "https://youtube.com/"
        ).forEach { assertTrue(it, isTrustedSignInUrl(it)) }
    }

    @Test
    fun `HTTP arbitrary hosts and deceptive suffixes are rejected`() {
        listOf(
            "http://accounts.google.com/",
            "https://accounts.google.com:8443/",
            "https://evil.example/",
            "https://google.com.evil.example/",
            "https://accounts.google.com.evil.example/",
            "https://evilyoutube.com/",
            "https://accounts.google.com@evil.example/",
            "https://evil.example@accounts.google.com/",
            "https://arbitrary.google.com/",
            "javascript:alert(1)",
            "file:///sdcard/login.html",
            "intent://accounts.google.com/",
            "not a url",
            ""
        ).forEach { assertFalse(it, isTrustedSignInUrl(it)) }
    }
}
