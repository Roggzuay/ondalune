package io.github.roggzuay.ondalune.ui.viewmodel

import android.content.SharedPreferences
import androidx.compose.runtime.snapshots.Snapshot
import io.github.roggzuay.ondalune.data.look.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

data class ThemeEntry(val look: Look, val builtIn: Boolean)
data class ActiveTheme(val id: String, val name: String, val edited: Boolean)

class ThemeController(
    private val store: SettingsStore,
    private val repo: LookRepository,
    private val builtIns: List<Look>,
    private val prefs: SharedPreferences,
    private val clock: () -> String,
    scope: CoroutineScope
) {
    // Above undoAvailable, which already asks for it.
    private var decoded: Pair<String?, Look?> = null to null
    private val entries = MutableStateFlow(builtIns.map { ThemeEntry(it, true) } + repo.list().map { ThemeEntry(it, false) })
    val themes = entries.asStateFlow()
    private val current = MutableStateFlow<ActiveTheme?>(null)
    val active = current.asStateFlow()
    private val undoAvailable = MutableStateFlow(previous() != null)
    val canUndo = undoAvailable.asStateFlow()
    private val count = MutableStateFlow(0)
    val applyCount = count.asStateFlow()
    private var hideUndo = false
    private fun pref(key: String): String? = prefs.all[key] as? String
    /** Asked on every settings change, so it is read again only when it is another look. */
    private fun previous(): Look? {
        val text = pref("cfg_previous_look")
        if (text != decoded.first) decoded = text to text?.let { (LookCodec.decode(it) as? LookResult.Ok)?.look }
        return decoded.second
    }
    private fun refreshActive() {
        val look = entries.value.firstOrNull { it.look.id == pref("cfg_active_theme") }?.look
        current.value = look?.let { ActiveTheme(it.id, it.name, LookApplier.isEdited(store.customization.value, it)) }
        undoAvailable.value = !hideUndo && previous() != null
    }
    init {
        refreshActive()
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "cfg_active_theme" || key == "cfg_previous_look" || key == null) refreshActive()
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        scope.coroutineContext[Job]?.invokeOnCompletion { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
        scope.launch { store.customization.collect { refreshActive() } }
        scope.launch { repo.revision.collect {
            entries.value = builtIns.map { ThemeEntry(it, true) } + repo.list().map { ThemeEntry(it, false) }
            refreshActive()
        } }
    }

    fun apply(look: Look, sections: Set<LookSection> = LookSection.entries.toSet(), makeActive: Boolean = true) {
        hideUndo = false
        val before = LookApplier.capture(store.customization.value, UUID.randomUUID().toString(), "Previous look", createdAt = clock())
        prefs.edit().putString("cfg_previous_look", LookCodec.encode(before))
            .putString("cfg_previous_active", pref("cfg_active_theme").orEmpty()).apply()
        Snapshot.withMutableSnapshot {
            store.update { LookApplier.apply(it, look, sections) }
            if (makeActive) prefs.edit().putString("cfg_active_theme", look.id).apply()
            count.value++
        }
        refreshActive()
    }

    fun undo() {
        val previous = previous() ?: return
        val activeId = pref("cfg_previous_active").orEmpty()
        Snapshot.withMutableSnapshot {
            store.update { LookApplier.apply(it, previous) }
            prefs.edit().apply {
                if (activeId.isEmpty()) remove("cfg_active_theme") else putString("cfg_active_theme", activeId)
                remove("cfg_previous_look"); remove("cfg_previous_active")
            }.apply()
            count.value++
        }
        refreshActive()
    }

    fun clearUndoChip() { hideUndo = true; undoAvailable.value = false }

    fun saveCurrent(name: String, description: String? = null): SaveResult = repo.save(
        LookApplier.capture(store.customization.value, UUID.randomUUID().toString(), name, description = description, createdAt = clock())
    )
    fun saveImported(look: Look): Pair<SaveResult, Look> {
        val copy = look.copy(id = UUID.randomUUID().toString(), createdAt = clock())
        return repo.save(copy) to copy
    }
    fun updateFromCurrent(id: String) {
        require(!id.startsWith("builtin:")) { "Built-in themes cannot be changed" }
        val old = requireNotNull(repo.get(id)) { "Theme no longer exists" }
        repo.save(LookApplier.capture(store.customization.value, id, old.name, old.author, old.description, clock()))
    }
    fun rename(id: String, name: String, description: String? = repo.get(id)?.description): LookResult = repo.rename(id, name, description)
    fun duplicate(look: Look): SaveResult = repo.save(repo.duplicate(look, UUID.randomUUID().toString(), clock()))
    fun delete(id: String) { require(!id.startsWith("builtin:")); repo.delete(id) }
}
