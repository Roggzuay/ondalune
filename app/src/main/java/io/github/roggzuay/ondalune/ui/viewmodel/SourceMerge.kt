package io.github.roggzuay.ondalune.ui.viewmodel

import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.source

/*
 * Home's shelves when the library has more than one source (a server with YouTube Music next to
 * it). The sources give orders but no times that compare (YouTube Music gives no dates at all),
 * so they take turns: each shelf starts with the top of every source.
 */

/**
 * The source search asks beyond the library: YouTube Music, when it is in the library and the
 * filter doesn't narrow the library to another source.
 */
internal fun catalogSearchSource(
    sources: List<SubsonicServerConfig>,
    inLibrary: List<Long>,
    onlySourceId: Long?,
    // An F-Droid build installed over the GitHub one keeps the old YouTube Music row; it can't search it.
    youTube: Boolean = io.github.roggzuay.ondalune.ytm.YouTubeMusic.AVAILABLE
): SubsonicServerConfig? = if (!youTube) null else sources.firstOrNull {
    it.source == SourceType.YOUTUBE_MUSIC && it.id in inLibrary && (onlySourceId == null || onlySourceId == it.id)
}

/** Catalogue results that aren't already in the library, which search lists above them. */
internal fun notInLibrary(results: List<SubsonicTrack>, library: List<SubsonicTrack>): List<SubsonicTrack> {
    val have = library.mapTo(HashSet()) { it.serverId to it.id }
    return results.filterNot { (it.serverId to it.id) in have }
}

/** One from each list in turn, first list first, skipping anything already taken. */
internal fun <T> interleave(lists: List<List<T>>): List<T> {
    val out = LinkedHashSet<T>()
    val longest = lists.maxOfOrNull { it.size } ?: 0
    for (i in 0 until longest) lists.forEach { list -> list.getOrNull(i)?.let(out::add) }
    return out.toList()
}

/**
 * Most played, source by source in [tracks] order, the sources taking turns. A source that counts
 * plays (a server) is ranked by its count; one that doesn't (YouTube Music) by the plays Ondalune
 * saw, from [localPlays], keyed by (serverId, trackId).
 */
internal fun mostPlayedAcross(
    tracks: List<SubsonicTrack>,
    localPlays: Map<Pair<Long, String>, Int>,
    limit: Int = 200
): List<SubsonicTrack> {
    val perSource = tracks.groupBy { it.serverId }.values.map { songs ->
        songs.map { it to if (it.playCount > 0) it.playCount else localPlays[it.serverId to it.id] ?: 0 }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }
    return interleave(perSource).take(limit)
}
