package io.github.roggzuay.ondalune.ytm

import android.webkit.CookieManager
import android.webkit.WebView
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YtmSignInLifecycleTest {
    @get:Rule val compose = createComposeRule()

    private fun browser(): WebView {
        compose.waitForIdle()
        fun find(view: View): WebView? {
            if (view is WebView) return view
            if (view is ViewGroup) for (i in 0 until view.childCount) find(view.getChildAt(i))?.let { return it }
            return null
        }
        return requireNotNull(WindowInspector.getGlobalWindowViews().firstNotNullOfOrNull(::find))
    }

    private fun open(onSignedIn: (String) -> Unit = {}): WebView {
        compose.setContent { MaterialTheme { YtmSignInButton(onSignedIn) } }
        compose.onNodeWithTag("ytm_sign_in_button").performClick()
        return browser()
    }

    @Test
    fun `releasing sign-in clears cookies disk cache form data and history`() {
        val web = WebView(ApplicationProvider.getApplicationContext())
        val cookies = CookieManager.getInstance()
        cookies.setCookie(YtmAuth.ORIGIN, "SAPISID=dummy-session; Secure")
        assertTrue(cookies.hasCookies())

        releaseYtmSignIn(web)

        assertFalse(cookies.hasCookies())
        assertTrue(shadowOf(web).wasClearCacheCalled())
        assertTrue(shadowOf(web).didClearCacheIncludeDiskFiles())
        assertTrue(shadowOf(web).wasClearFormDataCalled())
        assertTrue(shadowOf(web).wasClearHistoryCalled())
        assertTrue(shadowOf(web).wasDestroyCalled())
    }

    @Test
    fun `releasing a blank sign-in view still destroys it`() {
        val web = WebView(ApplicationProvider.getApplicationContext())
        releaseYtmSignIn(web)
        assertFalse(CookieManager.getInstance().hasCookies())
        assertTrue(shadowOf(web).wasDestroyCalled())
    }

    @Test
    fun `cancel destroys the sign-in browser and removes an unfinished session`() {
        val web = open()
        compose.runOnIdle { CookieManager.getInstance().setCookie(YtmAuth.ORIGIN, "SAPISID=dummy-session; Secure") }
        compose.onNodeWithContentDescription("Cancel").performClick()
        compose.runOnIdle {
            assertFalse(CookieManager.getInstance().hasCookies())
            assertTrue(shadowOf(web).wasDestroyCalled())
            assertTrue(shadowOf(web).didClearCacheIncludeDiskFiles())
        }
    }

    @Test
    fun `removing the sign-in composition cleans up without a cancel click`() {
        var visible by mutableStateOf(true)
        compose.setContent { if (visible) MaterialTheme { YtmSignInButton {} } }
        compose.onNodeWithTag("ytm_sign_in_button").performClick()
        val web = browser()
        compose.runOnIdle {
            CookieManager.getInstance().setCookie(YtmAuth.ORIGIN, "SAPISID=dummy-session; Secure")
            visible = false
        }
        compose.runOnIdle {
            assertFalse(CookieManager.getInstance().hasCookies())
            assertTrue(shadowOf(web).wasDestroyCalled())
        }
    }

    @Test
    fun `successful sign-in delivers cookies before browser cleanup`() {
        var delivered = ""
        val web = open { jar ->
            assertTrue(CookieManager.getInstance().hasCookies())
            delivered = jar
        }
        compose.runOnIdle {
            CookieManager.getInstance().setCookie(YtmAuth.ORIGIN, "SAPISID=dummy-session; Secure")
            shadowOf(web).webViewClient.onPageFinished(web, YtmAuth.ORIGIN)
        }
        compose.runOnIdle {
            assertEquals("dummy-session", YtmAuth.sapisid(delivered))
            assertFalse(CookieManager.getInstance().hasCookies())
            assertTrue(shadowOf(web).wasDestroyCalled())
        }
    }

    @Test
    @Suppress("DEPRECATION")
    fun `sign-in client blocks outside navigation and accepts account pages`() {
        val web = WebView(ApplicationProvider.getApplicationContext())
        val client = YtmSignInWebViewClient {}
        assertTrue(client.shouldOverrideUrlLoading(web, "https://evil.example/login"))
        assertTrue(client.shouldOverrideUrlLoading(web, "http://accounts.google.com/"))
        assertFalse(client.shouldOverrideUrlLoading(web, "https://accounts.google.com/signin"))
        assertFalse(client.shouldOverrideUrlLoading(web, YtmAuth.ORIGIN))
    }

    @Test
    fun `page callbacks capture only trusted Google and YouTube pages`() {
        val web = WebView(ApplicationProvider.getApplicationContext())
        var captures = 0
        val client = YtmSignInWebViewClient { captures++ }
        client.onPageFinished(web, "https://evil.example/")
        client.doUpdateVisitedHistory(web, "http://music.youtube.com/", false)
        assertEquals(0, captures)
        client.onPageFinished(web, "https://accounts.google.com/")
        client.doUpdateVisitedHistory(web, YtmAuth.ORIGIN, false)
        assertEquals(2, captures)
    }
}
