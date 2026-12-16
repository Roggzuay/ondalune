package io.github.roggzuay.ondalune
import android.content.*
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.look.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.ByteArrayInputStream
import java.io.File
@RunWith(RobolectricTestRunner::class)
class ThemeRoutingTest {
    private val resolver = ApplicationProvider.getApplicationContext<Context>().contentResolver
    private val uri = Uri.parse("content://test/open")
    @Test fun jsonViewRoutesToThemeAndUnknownJsonFallsBackToSong() {
        shadowOf(resolver).registerInputStream(uri, ByteArrayInputStream(File("../themes/schema/fixtures/valid/full.json").readBytes()))
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/json")
        assertEquals(OpenedRoute.Theme(uri), ThemeFiles.routeOpenedUri(resolver, intent))
        shadowOf(resolver).registerInputStream(uri, ByteArrayInputStream("{}".toByteArray()))
        assertEquals(OpenedRoute.Song(uri), ThemeFiles.routeOpenedUri(resolver, intent))
    }
    @Test fun audioViewNeverReadsThemeBytesAndHistoryDoesNothing() {
        shadowOf(resolver).registerInputStream(uri, object: java.io.InputStream() { override fun read(): Int = error("Audio fast path must not read") })
        for (mime in listOf("audio/flac", "application/ogg", "application/x-flac")) {
            val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
            assertEquals(OpenedRoute.Song(uri), ThemeFiles.routeOpenedUri(resolver, intent))
        }
        assertEquals(OpenedRoute.None, ThemeFiles.routeOpenedUri(resolver, Intent(Intent.ACTION_VIEW).setData(uri).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)))
        assertEquals(OpenedRoute.None, ThemeFiles.routeOpenedUri(resolver, Intent(Intent.ACTION_MAIN)))
    }
}
