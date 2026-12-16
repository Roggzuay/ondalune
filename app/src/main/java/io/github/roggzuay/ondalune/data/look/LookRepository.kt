package io.github.roggzuay.ondalune.data.look

import android.util.Log
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SaveResult { data object Saved : SaveResult; data object Full : SaveResult }

class LookRepository(private val dir: File) {
    private val changes = MutableStateFlow(0)
    val revision = changes.asStateFlow()
    private val idPattern = Regex(LookCodec.IdPattern)
    private fun file(id: String): File? = if (idPattern.matches(id)) File(dir, "$id.ondalune-theme.json") else null

    @Synchronized fun list(): List<Look> = dir.listFiles { f -> f.name.endsWith(".ondalune-theme.json") }.orEmpty()
        .mapNotNull { f ->
            val result = runCatching {
                if (f.length() > LookCodec.MaxBytes) null else (LookCodec.decode(f.readText()) as? LookResult.Ok)?.look
            }.getOrNull()
            if (result == null || file(result.id)?.name != f.name) {
                Log.w("LookRepository", "Skipping unreadable theme ${f.name}")
                null
            } else f.lastModified() to result
        }.sortedWith(compareByDescending<Pair<Long, Look>> { it.first }.thenBy { it.second.name }).map { it.second }

    @Synchronized fun save(look: Look): SaveResult {
        val target = requireNotNull(file(look.id)) { "Theme id must be a UUID" }
        val json = LookCodec.encode(look)
        require(LookCodec.decode(json) is LookResult.Ok) { "Theme must validate before saving" }
        val existing = list()
        if (existing.size >= 50 && existing.none { it.id == look.id }) return SaveResult.Full
        check(dir.isDirectory || dir.mkdirs()) { "Cannot create theme directory" }
        val newest = dir.listFiles().orEmpty().maxOfOrNull { it.lastModified() } ?: 0L
        val temporary = File.createTempFile(".theme-", ".tmp", dir)
        try {
            FileOutputStream(temporary).use { stream -> stream.write(json.toByteArray(Charsets.UTF_8)); stream.fd.sync() }
            check(temporary.setLastModified(maxOf(System.currentTimeMillis(), newest + 1))) { "Cannot date theme" }
            check(temporary.renameTo(target)) { "Cannot save theme" }
        } finally { temporary.delete() }
        changes.value++
        return SaveResult.Saved
    }

    @Synchronized fun get(id: String): Look? = list().firstOrNull { it.id == id }

    @Synchronized fun rename(id: String, name: String, description: String? = get(id)?.description): LookResult {
        val look = get(id) ?: return LookResult.Invalid(listOf(LookError("id", "Theme no longer exists")))
        val result = LookCodec.decode(LookCodec.encode(look.copy(name = name, description = description)))
        if (result is LookResult.Ok) save(result.look)
        return result
    }

    fun duplicate(look: Look, newId: String, now: String): Look {
        val end = look.name.offsetByCodePoints(0, minOf(55, look.name.codePointCount(0, look.name.length)))
        val prefix = look.name.substring(0, end).trimEnd()
        return look.copy(id = newId, name = "$prefix copy", createdAt = now)
    }

    @Synchronized fun delete(id: String) {
        val target = file(id) ?: return
        if (target.exists()) { check(target.delete()) { "Cannot delete theme" }; changes.value++ }
    }
}
