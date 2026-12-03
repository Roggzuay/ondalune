package io.github.roggzuay.ondalune

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.AppUpdateInstaller
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppUpdateInstallerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val updates get() = File(app.cacheDir, "updates")

    @Before fun setUp() { updates.deleteRecursively(); updates.mkdirs() }
    @After fun tearDown() { updates.deleteRecursively() }

    @Test fun `a leftover download named for the old Ondalune+ is never the update`() = runBlocking {
        File(updates, "Ondalune-2.2.0.apk").writeText("release")
        File(updates, "Ondalune-plus-2.2.0.apk").writeText("plus")
        val apk = AppUpdateInstaller.download(app, "2.2.0") { error("cached download reported progress") }
        assertEquals("release", apk.readText())
    }

    @Test fun `a cached update is reused without downloading again`() = runBlocking {
        val cached = File(updates, "Ondalune-2.2.0.apk").apply { writeText("finished download") }
        assertEquals(cached, AppUpdateInstaller.download(app, "2.2.0") { error("unexpected download") })
        assertEquals("finished download", cached.readText())
    }
}
