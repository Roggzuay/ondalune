package io.github.roggzuay.ondalune.data.lyrics

import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult

/** A song whose words contain the search, and the line they contain it in. */
data class LyricHit(
    val track: SubsonicTrack,
    /** The matching line as it was written, for showing under the song. */
    val line: String,
)

/**
 * Searching the words of songs.
 *
 * ## What it can see
 *
 * Ondalune holds lyrics in two places, and this reads both:
 *
 *  - `SubsonicTrack.syncedLyricsRaw`, filled from a local file's own tags when the phone's music
 *    folders are scanned;
 *  - [LyricsStore], written when a song is played and its lyrics are fetched from the server or
 *    from LRCLIB.
 *
 * So a library synced from a server has lyrics only for songs that have been played at least once.
 * Covering the rest means fetching lyrics for songs nobody has opened yet, which is a separate job
 * and, for LRCLIB, a privacy decision — it is not done here.
 *
 * ## Why it is an index and not a scan
 *
 * Folding and stripping LRC on every keystroke, for every song, is far too slow to run while
 * someone types. The folded text is built once per library change, off the main thread, and each
 * query is then a substring test over strings already in the right shape.
 */
class LyricsIndex(private val store: LyricsStore?) {

    /** Folded, timestamp-free words per track id. */
    private var folded: Map<Pair<Long, String>, String> = emptyMap()

    /** The original text per track id, so a hit can quote the line as written. */
    private var original: Map<Pair<Long, String>, String> = emptyMap()

    /** How many songs the index holds words for. */
    val size: Int get() = folded.size

    /**
     * Rebuilds from [tracks]. Call off the main thread: this parses every lyric it can find.
     *
     * Songs with no lyrics anywhere are skipped rather than stored empty, so [size] is the honest
     * count of what lyric search can actually reach.
     */
    fun rebuild(tracks: List<SubsonicTrack>) {
        val foldedBuilder = HashMap<Pair<Long, String>, String>(tracks.size)
        val originalBuilder = HashMap<Pair<Long, String>, String>(tracks.size)
        for (track in tracks) {
            val raw = rawLyricsFor(track)
            if (raw.isNullOrBlank()) continue
            val plain = SearchableLyrics.plainText(raw)
            val searchable = SearchableLyrics.fold(plain)
            if (searchable.isBlank()) continue
            val key = track.serverId to track.id
            foldedBuilder[key] = searchable
            originalBuilder[key] = plain
        }
        folded = foldedBuilder
        original = originalBuilder
    }

    /** The song's own lyrics, preferring what was fetched for it over what its file carried. */
    private fun rawLyricsFor(track: SubsonicTrack): String? {
        val key = lyricsKey(track.serverId, track.id)
        val stored = store?.let {
            val result = pickLyrics(it.serverCopy(key) ?: TrackLyricsResult(), it.overlay(key))
            result.plainLyrics.ifBlank { result.syncedLines.joinToString("\n") { line -> line.text } }
                .takeIf(String::isNotBlank)
        }
        return stored ?: track.syncedLyricsRaw.takeIf { it.isNotBlank() }
    }

    /**
     * Songs whose words contain [query], each with the line that matched.
     *
     * Ordered by where the match falls: a song that opens with the phrase is a better answer than
     * one that buries it in a late verse.
     */
    fun search(tracks: List<SubsonicTrack>, query: String, limit: Int = 25): List<LyricHit> {
        val needle = SearchableLyrics.fold(query)
        if (limit <= 0 || needle.length < SearchableLyrics.MinQueryLength || folded.isEmpty()) return emptyList()

        val scored = ArrayList<Pair<SubsonicTrack, Int>>()
        for (track in tracks) {
            val key = track.serverId to track.id
            val at = folded[key]?.indexOf(needle) ?: -1
            if (at < 0) continue
            scored += track to at
        }
        return scored.sortedBy { it.second }.asSequence().mapNotNull { (track, _) ->
            val key = track.serverId to track.id
            val line = original[key]
                ?.lineSequence()
                ?.firstOrNull { SearchableLyrics.fold(it).contains(needle) }
                ?.trim()
                ?: return@mapNotNull null
            LyricHit(track, line)
        }.take(limit).toList()
    }
}
