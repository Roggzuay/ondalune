package io.github.roggzuay.ondalune.ui.viewmodel

import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.repository.OndaluneRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The album orders Home's shelves follow (`newest`, `recent`, `frequent`), each source's kept
 * between refreshes, the sources taking turns.
 *
 * A shelf shows an album only when the order names it and its songs are in the library, so a
 * refresh also brings in the songs of albums the server added since the last sync. Refreshes run
 * one at a time, in the order they were asked for, so an older answer never replaces a newer one.
 */
internal class HomeAlbumOrder(private val repository: OndaluneRepository) {
    private val lock = Mutex()
    private val lists = HashMap<Long, Map<String, List<String>>>() // source id -> type -> album ids
    private val _order = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val order: StateFlow<Map<String, List<String>>> = _order.asStateFlow()

    /**
     * Asks [primary] and, with [withCompanions] (or when one hasn't answered yet), [companions]
     * for their orders. A source that can't answer keeps the order it gave last.
     */
    suspend fun refresh(
        primary: SubsonicServerConfig,
        companions: List<SubsonicServerConfig>,
        withCompanions: Boolean = true
    ) = lock.withLock {
        val sources = (listOf(primary) + companions.filter { it.id != primary.id }).filterNot { it.isDemoServer }
        lists.keys.retainAll(sources.mapTo(HashSet()) { it.id })
        for (source in sources) {
            if (source.id != primary.id && !withCompanions && source.id in lists) continue
            val answered = Types.mapNotNull { type -> repository.albumOrder(source, type)?.let { type to it } }
            lists[source.id] = lists[source.id].orEmpty() + answered
        }
        lists[primary.id]?.get("newest")?.let { repository.addMissingAlbums(primary, it) }
        _order.value = Types.associateWith { type -> interleave(sources.map { lists[it.id]?.get(type).orEmpty() }) }
            .filterValues { it.isNotEmpty() }
    }

    private companion object {
        val Types = listOf("newest", "recent", "frequent")
    }
}
