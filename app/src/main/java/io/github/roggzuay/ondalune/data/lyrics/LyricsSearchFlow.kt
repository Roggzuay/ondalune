package io.github.roggzuay.ondalune.data.lyrics

import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.withContext

/** Reuses the index while typing; refreshes it when the library or saved lyrics change. */
@OptIn(ExperimentalCoroutinesApi::class)
fun lyricSearchResults(
    tracks: Flow<List<SubsonicTrack>>,
    query: Flow<String>,
    store: LyricsStore?,
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
): Flow<List<LyricHit>> = flow {
    var indexedTracks: List<SubsonicTrack>? = null
    var indexedRevision: Long? = null
    var index = LyricsIndex(store)
    var shownQuery: String? = null
    emitAll(combine(tracks, query, store?.changes ?: flowOf(0L)) { songs, text, revision ->
        Triple(songs, text, revision)
    }.transformLatest { (songs, text, revision) ->
        // Only a new query clears and waits. Newly saved lyrics arrive while someone is reading
        // results: emptying the list for each batch the indexer writes would flicker them away.
        val typed = text != shownQuery
        shownQuery = text
        if (typed) emit(emptyList())
        if (!SearchableLyrics.isSearchable(text)) return@transformLatest
        if (typed) delay(220L)
        val (updated, hits) = withContext(dispatcher) {
            val updated = if (indexedTracks !== songs || indexedRevision != revision) {
                LyricsIndex(store).apply { rebuild(songs) }
            } else index
            updated to updated.search(songs, text)
        }
        // Publish only after uncancelled work returns; an obsolete rebuild cannot replace this cache.
        index = updated
        indexedTracks = songs
        indexedRevision = revision
        emit(hits)
    })
}
