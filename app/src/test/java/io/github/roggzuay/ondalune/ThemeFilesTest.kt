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
class ThemeFilesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val look = Look("builtin:atomic", "Atomic Teal ✨/../x")
    // AndroidX caches paths per authority; Robolectric gives each test a different application directory.
    @org.junit.Before @org.junit.After fun resetProviderPathsBetweenApplications() {
        val cache = androidx.core.content.FileProvider::class.java.getDeclaredField("sCache").apply { isAccessible = true }.get(null) as MutableMap<*, *>
        synchronized(cache) { cache.clear() }
    }
    @Test fun shareHasReadableContentUriAndValidJsonEvenForBuiltIns() {
        val intent = ThemeFiles.shareIntent(context, look)
        assertEquals(Intent.ACTION_SEND, intent.action); assertEquals("application/json", intent.type)
        val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)!!
        assertEquals("content", uri.scheme); assertEquals("${context.packageName}.share", uri.authority)
        assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)!!
        assertTrue(LookCodec.decode(text) is LookResult.Ok)
        assertFalse(text.contains("builtin:"))
        assertNotNull(intent.clipData)
        assertTrue(LookCodec.decode(ThemeFiles.exportText(look)) is LookResult.Ok)
    }
    @Test fun slugIsSafeAndHasFallbackAndBoundedLength() {
        assertEquals("atomic-teal-x", ThemeFiles.slug(look.name))
        assertEquals("theme", ThemeFiles.slug("عربي ✨"))
        assertTrue(ThemeFiles.slug("a".repeat(100)).length <= 40)
    }
    @Test fun uriReadStopsAtLimitAndHandlesUnavailableStreams() {
        val uri = Uri.parse("content://test/theme")
        shadowOf(context.contentResolver).registerInputStream(uri, ByteArrayInputStream("x".repeat(100_000).toByteArray()))
        assertEquals(LookCodec.MaxBytes + 1, ThemeFiles.readUri(context.contentResolver, uri)!!.toByteArray().size)
        assertNull(ThemeFiles.readUri(context.contentResolver, Uri.parse("file:///does-not-exist")))
    }
    @Test fun recognisesNameOrPrefixAndReadsBomCrlfFromPicker() {
        val named = File(context.cacheDir, "test.ondalune-theme.json").apply { writeText("{") }
        assertTrue(ThemeFiles.looksLikeTheme(context.contentResolver, Uri.fromFile(named)))
        val uri = Uri.parse("content://test/unusual-name")
        val text = File("../themes/schema/fixtures/valid/bom-crlf.json").readText()
        shadowOf(context.contentResolver).registerInputStream(uri, ByteArrayInputStream(text.toByteArray()))
        assertTrue(ThemeFiles.looksLikeTheme(context.contentResolver, uri))
        shadowOf(context.contentResolver).registerInputStream(uri, ByteArrayInputStream(text.toByteArray()))
        assertTrue(LookCodec.decode(ThemeFiles.readUri(context.contentResolver, uri)!!) is LookResult.Ok)
        assertFalse(ThemeFiles.looksLikeTheme(context.contentResolver, Uri.parse("https://example.com/theme")))
    }    @Test fun manifestOffersJsonOpenWithAndLeavesBroadBinaryFilesAlone() {
        val json = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://chat/attachment/1"), "application/json").setPackage(context.packageName)
        val matches = context.packageManager.queryIntentActivities(json, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        assertTrue(matches.any { it.activityInfo.name.endsWith("LauncherActivity") })
        val binary = Intent(json).setDataAndType(json.data, "application/octet-stream")
        assertFalse(context.packageManager.queryIntentActivities(binary, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY).any { it.activityInfo.name.endsWith("LauncherActivity") })
    }

}
