package io.github.roggzuay.ondalune

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.PingDiagnosticResult
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * The status line under a source in Settings → Music sources says how its last connection went.
 * It must be that source's result: after tapping YouTube Music it read "Authenticated with
 * navidrome", the server's result, until YouTube Music's own check finished.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ServerStatusLineTest {
    private val navidrome = SubsonicServerConfig(id = 3, name = "Home", baseUrl = "https://music.example", username = "me", passwordOrToken = "x")
    private val youTube = navidrome.copy(id = 7, name = "YouTube Music")

    @Test
    fun `a result is about the source it was stamped with`() {
        val result = PingDiagnosticResult(true, "Authenticated with navidrome", serverId = navidrome.id)
        assertTrue(result.isAbout(navidrome))
        assertFalse(result.isAbout(youTube))
    }

    @Test
    fun `the server's result never shows with YouTube Music in use`() {
        val result = PingDiagnosticResult(true, "Authenticated with navidrome", serverId = navidrome.id)
        assertFalse(result.showsWith(activeServer = youTube))
        assertTrue(result.showsWith(activeServer = navidrome))
    }

    @Test
    fun `a refused new server, never saved, still shows on the in-use card`() {
        // Nothing to put it beside but the card: there's no row for a server that wasn't kept.
        val refused = PingDiagnosticResult(false, "Wrong password")
        assertEquals(0L, refused.serverId)
        assertTrue(refused.showsWith(activeServer = navidrome))
        assertFalse(refused.isAbout(navidrome))
    }
}

/** The view model stamps each result with its source. Real view model and database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ServerStatusLineViewModelTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val vm = OndaluneViewModel(app)
    private val dao = OndaluneDatabase.getInstance(app).dao()
    private var addedId = 0L
    private var firstActiveId = 0L

    private fun waitFor(what: String, check: () -> Boolean) {
        repeat(400) {
            shadowOf(Looper.getMainLooper()).idle()
            if (check()) return
            Thread.sleep(25)
        }
        error("Never happened: $what; the status line reads ${vm.pingDiagnostic.value}")
    }

    @After
    fun tearDown() = runBlocking {
        if (firstActiveId != 0L) dao.setActiveServer(firstActiveId)
        if (addedId != 0L) dao.deleteServer(addedId)
    }

    @Test
    fun `the launch check is about the source in use`() {
        waitFor("the launch check") { vm.pingDiagnostic.value != null }
        val active = runBlocking { dao.getActiveServer()!! }
        assertEquals(active.id, vm.pingDiagnostic.value!!.serverId)
    }

    @Test
    fun `switching sources ends with the new source's result, not the old one's`() {
        waitFor("the launch check") { vm.pingDiagnostic.value != null }
        val before = runBlocking { dao.getActiveServer()!! }
        firstActiveId = before.id
        // Nothing listens on port 9 here: the check fails at once, and never leaves the machine.
        val other = SubsonicServerConfig(name = "Other", baseUrl = "http://127.0.0.1:9", username = "me", passwordOrToken = "x", isActive = false)
        addedId = runBlocking { dao.insertServer(other) }

        vm.activateExistingServer(other.copy(id = addedId))
        waitFor("the new source's result") { vm.pingDiagnostic.value?.serverId == addedId }

        val result = vm.pingDiagnostic.value!!
        assertTrue(result.isAbout(other.copy(id = addedId)))
        assertFalse("the old source's result moved to the new row", result.isAbout(before))
    }
}
