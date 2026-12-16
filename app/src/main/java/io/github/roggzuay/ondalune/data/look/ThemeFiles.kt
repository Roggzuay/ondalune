package io.github.roggzuay.ondalune.data.look

import android.content.ClipData
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import io.github.roggzuay.ondalune.data.local.ShareFileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.Locale
import java.util.UUID

sealed interface OpenedRoute {
    data class Theme(val uri: Uri) : OpenedRoute
    data class Song(val uri: Uri) : OpenedRoute
    data object None : OpenedRoute
}

object ThemeFiles {
    /** Built-in identifiers belong to this installation, never to the portable format. */
    fun exportText(look: Look): String = LookCodec.encode(
        if (look.id.startsWith("builtin:")) look.copy(id = UUID.randomUUID().toString()) else look
    )

    fun shareIntent(context: Context, look: Look): Intent {
        val json = exportText(look)
        val dir = File(context.cacheDir, "shared/themes").apply { check(isDirectory || mkdirs()) }
        val file = File(dir, "${slug(look.name)}.ondalune-theme.json").apply { writeText(json) }
        val uri = ShareFileProvider.uriFor(context, file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, json)
            clipData = ClipData.newUri(context.contentResolver, look.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun slug(name: String): String = name.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "-")
        .trim('-').take(40).trimEnd('-').ifEmpty { "theme" }

    private fun InputStream.readAtMost(limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(1024)
        while (output.size() < limit) {
            val count = read(buffer, 0, minOf(buffer.size, limit - output.size()))
            if (count < 0) break
            if (count == 0) break
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    fun readUri(resolver: ContentResolver, uri: Uri): String? = runCatching {
        resolver.openInputStream(uri)?.use { String(it.readAtMost(LookCodec.MaxBytes + 1), Charsets.UTF_8) }
    }.getOrNull()

    fun looksLikeTheme(resolver: ContentResolver, uri: Uri): Boolean {
        if (uri.scheme !in listOf("content", "file")) return false
        val name = if (uri.scheme == "file") uri.lastPathSegment else runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        if (name?.endsWith(".ondalune-theme.json", ignoreCase = true) == true) return true
        return runCatching {
            resolver.openInputStream(uri)?.use { String(it.readAtMost(1024), Charsets.UTF_8).contains("\"ondalune-theme\"") } == true
        }.getOrDefault(false)
    }

    /** Call off the main thread; explicit audio types take the fast path without opening the URI. */
    fun routeOpenedUri(resolver: ContentResolver, intent: Intent?): OpenedRoute {
        if (intent == null || intent.action != Intent.ACTION_VIEW || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return OpenedRoute.None
        val uri = intent.data ?: return OpenedRoute.None
        val type = intent.type.orEmpty()
        if (type.startsWith("audio/") || type == "application/ogg" || type == "application/x-flac") return OpenedRoute.Song(uri)
        return if (looksLikeTheme(resolver, uri)) OpenedRoute.Theme(uri) else OpenedRoute.Song(uri)
    }
}
