package io.github.roggzuay.ondalune.ytm

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InnerTubeSecurityTest {
    @Test
    fun `authenticated redirect never sends the cookie to another server`() = runTest {
        MockWebServer().use { origin ->
            MockWebServer().use { target ->
                target.enqueue(MockResponse().setBody("{}"))
                origin.enqueue(MockResponse().setResponseCode(302).setHeader("Location", target.url("/collect")))
                val innerTube = InnerTube(OkHttpClient(), origin.url("").toString().trimEnd('/'))

                val outcome = runCatching { innerTube.browse("SAPISID=dummy-session", InnerTube.LIBRARY_SONGS) }

                assertEquals("Redirect target must receive no request or cookie", 0, target.requestCount)
                assertTrue(outcome.exceptionOrNull() is IOException)
                assertEquals("YouTube Music answered HTTP 302", outcome.exceptionOrNull()?.message)
                assertEquals("SAPISID=dummy-session", origin.takeRequest().getHeader("Cookie"))
            }
        }
    }

    @Test
    fun `same-origin redirect is also rejected without replaying credentials`() = runTest {
        MockWebServer().use { origin ->
            origin.enqueue(MockResponse().setResponseCode(303).setHeader("Location", "/unexpected"))
            origin.enqueue(MockResponse().setBody("{}"))
            val innerTube = InnerTube(OkHttpClient(), origin.url("").toString().trimEnd('/'))

            val outcome = runCatching { innerTube.browse("SAPISID=dummy-session", InnerTube.LIBRARY_SONGS) }

            assertEquals(1, origin.requestCount)
            assertTrue(outcome.exceptionOrNull() is IOException)
            assertEquals("YouTube Music answered HTTP 303", outcome.exceptionOrNull()?.message)
        }
    }
}
