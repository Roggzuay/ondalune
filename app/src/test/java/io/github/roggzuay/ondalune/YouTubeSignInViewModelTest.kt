package io.github.roggzuay.ondalune

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.ui.components.YouTubeSignInState
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import io.github.roggzuay.ondalune.ytm.YouTubeMusic
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * What the release intro's sign-in page reads from the view model. Real view model and database;
 * nothing here signs in to Google.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class YouTubeSignInViewModelTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val vm = OndaluneViewModel(app)
    private val dao = OndaluneDatabase.getInstance(app).dao()

    private fun waitFor(what: String, check: () -> Boolean) {
        repeat(400) {
            shadowOf(Looper.getMainLooper()).idle()
            if (check()) return
            Thread.sleep(25)
        }
        error("Never happened: $what; sign-in reads ${vm.youTubeSignIn.value}")
    }

    private fun youTubeRows() = runBlocking {
        dao.getAllServersOnce().filter { it.sourceType == SourceType.YOUTUBE_MUSIC.name }
    }

    @Before
    fun setUp() {
        // The database outlives each test's app; start without another test's YouTube Music.
        runBlocking { youTubeRows().forEach { dao.deleteServer(it.id) } }
        waitFor("a fresh start") { vm.youTubeSignIn.value == YouTubeSignInState() }
    }

    @After
    fun tearDown() {
        runBlocking { youTubeRows().forEach { dao.deleteServer(it.id) } }
    }

    @Test
    fun `nothing to show before a sign-in`() {
        assertEquals(YouTubeSignInState(), vm.youTubeSignIn.value)
    }

    @Test
    fun `a YouTube Music source already there reads as signed in`() {
        runBlocking {
            dao.insertServer(
                SubsonicServerConfig(
                    name = "YouTube Music", baseUrl = "https://music.youtube.com", username = "youtube",
                    passwordOrToken = "x", isActive = false, sourceType = SourceType.YOUTUBE_MUSIC.name
                )
            )
        }
        waitFor("signed in") { vm.youTubeSignIn.value.signedIn }
        assertEquals(YouTubeSignInState(signedIn = true), vm.youTubeSignIn.value)
    }

    @Test
    fun `removing the YouTube Music source reads as signed out again`() {
        val id = runBlocking {
            dao.insertServer(
                SubsonicServerConfig(
                    name = "YouTube Music", baseUrl = "https://music.youtube.com", username = "youtube",
                    passwordOrToken = "x", isActive = false, sourceType = SourceType.YOUTUBE_MUSIC.name
                )
            )
        }
        waitFor("signed in") { vm.youTubeSignIn.value.signedIn }
        runBlocking { dao.deleteServer(id) }
        waitFor("signed out") { !vm.youTubeSignIn.value.signedIn }
        assertEquals(YouTubeSignInState(), vm.youTubeSignIn.value)
    }

    @Test
    fun `a refused sign-in says why and keeps nothing`() {
        // The F-Droid and Play builds refuse without going online. The GitHub build would ask
        // Google, which no test may do.
        assumeFalse("the GitHub build would sign in for real", YouTubeMusic.AVAILABLE)
        vm.signInToYouTubeMusic("cookies")
        assertTrue("signing in starts at once", vm.youTubeSignIn.value.signingIn)
        waitFor("the refusal") { vm.youTubeSignIn.value.error != null }
        assertEquals(
            YouTubeSignInState(error = "YouTube Music is only in the GitHub build of Ondalune"),
            vm.youTubeSignIn.value
        )
        assertTrue(youTubeRows().isEmpty())
    }
}
