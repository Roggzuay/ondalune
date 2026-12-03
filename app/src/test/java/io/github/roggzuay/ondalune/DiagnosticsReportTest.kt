package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.diagnostics.Diagnostics
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Crashes kept for the next launch, and a report that holds the problem but not the person. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiagnosticsReportTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val original = Thread.getDefaultUncaughtExceptionHandler()
    private var serverId = 0L

    @Before
    fun setUp() {
        Diagnostics.dismissCrash(app)
        app.filesDir.resolve("diagnostics").deleteRecursively()
    }

    @After
    fun tearDown() {
        Thread.setDefaultUncaughtExceptionHandler(original)
        if (serverId != 0L) runBlocking { OndaluneDatabase.getInstance(app).dao().deleteServer(serverId) }
    }

    @Test
    fun `a crash is written down, then handed on to the handler that was there before`() {
        var handedOn: Throwable? = null
        val before = Thread.UncaughtExceptionHandler { _, e -> handedOn = e }
        Thread.setDefaultUncaughtExceptionHandler(before)
        Diagnostics.installCrashHandler(app)
        val installed = Thread.getDefaultUncaughtExceptionHandler()!!

        val boom = IllegalStateException("queue index out of range")
        installed.uncaughtException(Thread.currentThread(), boom)

        assertSame(boom, handedOn)
        val crash = Diagnostics.pendingCrash(app)
        assertNotNull(crash)
        assertTrue(crash!!.contains("IllegalStateException: queue index out of range"))
        assertTrue(crash.contains("Version ${BuildConfig.VERSION_NAME}"))
    }

    @Test
    fun `installing twice doesn't wrap the handler in itself`() {
        Diagnostics.installCrashHandler(app)
        val first = Thread.getDefaultUncaughtExceptionHandler()
        Diagnostics.installCrashHandler(app)
        assertSame(first, Thread.getDefaultUncaughtExceptionHandler())
    }

    @Test
    fun `no crash, no prompt`() {
        assertNull(Diagnostics.pendingCrash(app))
    }

    @Test
    fun `not now stops the prompt but a later report still holds the crash`() = runBlocking {
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> }
        Diagnostics.installCrashHandler(app)
        Thread.getDefaultUncaughtExceptionHandler()!!.uncaughtException(Thread.currentThread(), RuntimeException("lost track"))

        Diagnostics.dismissCrash(app)
        assertNull(Diagnostics.pendingCrash(app))
        val report = Diagnostics.writeReport(app, log = "no log in tests").readText()
        assertTrue(report, report.contains("RuntimeException: lost track"))
    }

    @Test
    fun `the report removes this phone's own server, user and password`() = runBlocking {
        serverId = OndaluneDatabase.getInstance(app).dao().insertServer(
            SubsonicServerConfig(
                name = "Family music room", baseUrl = "https://tunes.private-home.example/", username = "quietlistener",
                passwordOrToken = "correct-horse-battery", isActive = false,
                sourceType = "JELLYFIN", remoteUserId = "private-user-93"
            )
        )
        val log = "W Ondalune: sync of Family music room at tunes.private-home.example for quietlistener " +
            "failed (correct-horse-battery), GET https://tunes.private-home.example/Users/private-user-93/Items"
        val report = Diagnostics.writeReport(app, log = log).readText()
        listOf("Family music room", "tunes.private-home.example", "quietlistener", "correct-horse-battery", "private-user-93").forEach {
            assertFalse("'$it' left in the report", report.contains(it))
        }
        assertTrue(report.contains("Ondalune ${BuildConfig.VERSION_NAME}"))
        assertTrue(report.contains("Sources: JELLYFIN"))
    }

    @Test
    fun `the bug form is GitHub's own, filled with the version and nothing personal`() {
        val url = Diagnostics.newIssueUrl(listOf("YOUTUBE_MUSIC", "SUBSONIC"))
        assertTrue(url.startsWith("https://github.com/Roggzuay/ondalune/issues/new?template=bug_report.yml&version="))
        assertTrue(url, url.contains(android.net.Uri.encode(BuildConfig.VERSION_NAME)))
        assertTrue(url, url.endsWith("&sources=" + android.net.Uri.encode("SUBSONIC, YOUTUBE_MUSIC")))
    }

    @Test
    fun `the bug form's fields exist in the repository's template`() {
        val template = java.io.File("../.github/ISSUE_TEMPLATE/bug_report.yml").takeIf { it.isFile }
            ?: java.io.File(".github/ISSUE_TEMPLATE/bug_report.yml")
        val text = template.readText()
        listOf("version", "device", "sources").forEach { assertTrue("no field id $it", text.contains("id: $it")) }
        assertEquals(1, Regex("""(?m)^name:""").findAll(text).count())
    }

    @Test
    fun `the report goes out through the share provider every build keeps`() = runBlocking {
        val file = Diagnostics.writeReport(app, log = "no log in tests")
        val uri = io.github.roggzuay.ondalune.data.local.ShareFileProvider.uriFor(app, file)
        assertEquals("${app.packageName}.share", uri.authority)
        val manifest = java.io.File("src/main/AndroidManifest.xml").takeIf { it.isFile } ?: java.io.File("app/src/main/AndroidManifest.xml")
        // The F-Droid and Play manifests remove only the updater's provider, never this one.
        listOf("noSelfUpdate", "playStore").forEach { variant ->
            val v = java.io.File(manifest.parentFile.parentFile, "$variant/AndroidManifest.xml").readText()
            assertFalse(variant, v.contains(".share"))
        }
    }
}
