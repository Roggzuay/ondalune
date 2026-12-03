package io.github.roggzuay.ondalune.ytm

import org.json.JSONArray
import org.json.JSONObject

/** One song row from a YouTube Music list (library, liked songs, a playlist). */
data class YtmSong(
    val videoId: String,
    val title: String,
    val artist: String,
    val artistId: String?,
    val album: String?,
    val albumId: String?,
    val durationSec: Int,
    val thumbnailUrl: String?
)

/** One page of a song list, and the token for the next page (null on the last). */
data class YtmSongPage(val songs: List<YtmSong>, val continuation: String?)

/** A playlist card from the library's playlist grid. [id] has no `VL` prefix. */
data class YtmPlaylistRef(val id: String, val title: String, val songCount: Int, val thumbnailUrl: String?)

/**
 * Reads InnerTube (WEB_REMIX) responses. YouTube moves its renderers around, so each reader looks
 * for the renderer it needs anywhere in the response instead of following one fixed path.
 */
object InnerTubeParser {

    /** The song rows of a list page, first page or continuation. */
    fun songPage(response: JSONObject): YtmSongPage {
        val list = shelfContents(response) ?: return YtmSongPage(emptyList(), null)
        val songs = ArrayList<YtmSong>(list.length())
        var next: String? = null
        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            item.optJSONObject("musicResponsiveListItemRenderer")?.let { r -> song(r)?.let(songs::add) }
            item.optJSONObject("continuationItemRenderer")?.let { next = continuationToken(it) ?: next }
        }
        return YtmSongPage(songs, next ?: legacyContinuation(response))
    }

    /** Every song row anywhere in [response], in page order: history comes in several dated shelves. */
    fun everySong(response: JSONObject): List<YtmSong> {
        val out = ArrayList<YtmSong>()
        forEachObject(response, "musicResponsiveListItemRenderer") { r -> song(r)?.let(out::add) }
        return out
    }

    /** The playlist cards of the library's playlist grid. "New playlist" and other non-playlist cards are skipped. */
    fun playlists(response: JSONObject): List<YtmPlaylistRef> {
        val out = ArrayList<YtmPlaylistRef>()
        forEachObject(response, "musicTwoRowItemRenderer") { r ->
            val browseId = r.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")
                ?.optString("browseId").orEmpty()
            if (!browseId.startsWith("VL")) return@forEachObject
            val title = runsText(r.optJSONObject("title"))
            val subtitle = runsText(r.optJSONObject("subtitle"))
            val count = Regex("""([\d,]+)\s+(?:songs?|tracks?)""").find(subtitle)
                ?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull() ?: 0
            val thumb = bestThumbnail(r.optJSONObject("thumbnailRenderer"))
            out += YtmPlaylistRef(browseId.removePrefix("VL"), title, count, thumb)
        }
        return out.distinctBy { it.id }
    }

    /** Whether YouTube treated the request as signed in (it says so in the response's tracking params). */
    fun isLoggedIn(response: JSONObject): Boolean {
        val services = response.optJSONObject("responseContext")?.optJSONArray("serviceTrackingParams") ?: return false
        for (i in 0 until services.length()) {
            val params = services.optJSONObject(i)?.optJSONArray("params") ?: continue
            for (j in 0 until params.length()) {
                val p = params.optJSONObject(j) ?: continue
                if (p.optString("key") == "logged_in") return p.optString("value") == "1"
            }
        }
        return false
    }

    /** One song row, or null for rows that can't be played (no video id, e.g. a removed song). */
    fun song(r: JSONObject): YtmSong? {
        val columns = r.optJSONArray("flexColumns") ?: return null
        val titleRuns = columnRuns(columns, 0)
        val videoId = r.optJSONObject("playlistItemData")?.optString("videoId")?.takeIf { it.isNotBlank() }
            ?: titleRuns.firstNotNullOfOrNull { it.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId") }
                ?.takeIf { it.isNotBlank() }
            ?: return null
        val title = titleRuns.joinToString("") { it.optString("text") }.ifBlank { return null }

        val artistRuns = ArrayList<JSONObject>()
        var album: String? = null
        var albumId: String? = null
        var duration = 0
        for (c in 1 until columns.length()) {
            for (run in columnRuns(columns, c)) {
                when (pageType(run)) {
                    "MUSIC_PAGE_TYPE_ARTIST", "MUSIC_PAGE_TYPE_USER_CHANNEL" -> artistRuns += run
                    "MUSIC_PAGE_TYPE_ALBUM" -> { album = run.optString("text"); albumId = browseId(run) }
                    else -> parseDuration(run.optString("text")).takeIf { it > 0 }?.let { duration = it }
                }
            }
        }
        // Rows without artist links ("Song • Artist • 3:05") name the artist in the first plain run.
        val artist = artistRuns.joinToString(", ") { it.optString("text") }.ifBlank {
            columnRuns(columns, 1).map { it.optString("text") }
                .firstOrNull { it.isNotBlank() && it != " • " && it != "Song" && it != "Video" && parseDuration(it) == 0 }
                .orEmpty()
        }
        val fixed = r.optJSONArray("fixedColumns")?.optJSONObject(0)
            ?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")?.optJSONObject("text")
        parseDuration(runsText(fixed)).takeIf { it > 0 }?.let { duration = it }

        return YtmSong(
            videoId = videoId,
            title = title,
            artist = artist,
            artistId = artistRuns.firstOrNull()?.let(::browseId),
            album = album?.takeIf { it.isNotBlank() },
            albumId = albumId,
            durationSec = duration,
            thumbnailUrl = bestThumbnail(r.optJSONObject("thumbnail"))
        )
    }

    /** "3:05" or "1:02:03" in seconds; 0 for anything else. */
    fun parseDuration(text: String): Int {
        if (!Regex("""\d{1,2}(:\d{2}){1,2}""").matches(text.trim())) return 0
        return text.trim().split(":").fold(0) { acc, part -> acc * 60 + part.toInt() }
    }

    /** The largest thumbnail, asking Google's image server for a 544px square where it can. */
    fun bestThumbnail(holder: JSONObject?): String? {
        var url: String? = null
        forEachObject(holder ?: return null, "thumbnail") { t ->
            val list = t.optJSONArray("thumbnails") ?: return@forEachObject
            if (list.length() > 0) url = list.optJSONObject(list.length() - 1)?.optString("url")
        }
        return url?.takeIf { it.isNotBlank() }?.replace(Regex("""=w\d+-h\d+[^&?]*$"""), "=w544-h544-l90-rj")
    }

    private fun shelfContents(response: JSONObject): JSONArray? {
        // A continuation page.
        response.optJSONArray("onResponseReceivedActions")?.let { actions ->
            for (i in 0 until actions.length()) {
                actions.optJSONObject(i)?.optJSONObject("appendContinuationItemsAction")
                    ?.optJSONArray("continuationItems")?.let { return it }
            }
        }
        response.optJSONObject("continuationContents")?.let { c ->
            (c.optJSONObject("musicPlaylistShelfContinuation") ?: c.optJSONObject("musicShelfContinuation"))
                ?.optJSONArray("contents")?.let { return it }
        }
        // A first page: the playlist shelf, else the first shelf that holds song rows.
        findObject(response, "musicPlaylistShelfRenderer")?.optJSONArray("contents")?.let { return it }
        var found: JSONArray? = null
        forEachObject(response, "musicShelfRenderer") { s ->
            val contents = s.optJSONArray("contents") ?: return@forEachObject
            if (found == null && contents.optJSONObject(0)?.has("musicResponsiveListItemRenderer") == true) found = contents
        }
        return found
    }

    /** Older pages carry the next-page token on the shelf instead of as a last row. */
    private fun legacyContinuation(response: JSONObject): String? {
        val shelf = response.optJSONObject("continuationContents")?.let {
            it.optJSONObject("musicPlaylistShelfContinuation") ?: it.optJSONObject("musicShelfContinuation")
        } ?: findObject(response, "musicPlaylistShelfRenderer") ?: findObject(response, "musicShelfRenderer")
        return shelf?.optJSONArray("continuations")?.optJSONObject(0)
            ?.optJSONObject("nextContinuationData")?.optString("continuation")?.takeIf { it.isNotBlank() }
    }

    private fun continuationToken(item: JSONObject): String? =
        item.optJSONObject("continuationEndpoint")?.optJSONObject("continuationCommand")
            ?.optString("token")?.takeIf { it.isNotBlank() }

    private fun columnRuns(columns: JSONArray, index: Int): List<JSONObject> {
        val runs = columns.optJSONObject(index)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")?.optJSONArray("runs") ?: return emptyList()
        return (0 until runs.length()).mapNotNull(runs::optJSONObject)
    }

    private fun runsText(text: JSONObject?): String {
        val runs = text?.optJSONArray("runs") ?: return text?.optString("simpleText").orEmpty()
        return (0 until runs.length()).joinToString("") { runs.optJSONObject(it)?.optString("text").orEmpty() }
    }

    private fun browseEndpoint(run: JSONObject) = run.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")

    private fun browseId(run: JSONObject): String? = browseEndpoint(run)?.optString("browseId")?.takeIf { it.isNotBlank() }

    private fun pageType(run: JSONObject): String? = browseEndpoint(run)
        ?.optJSONObject("browseEndpointContextSupportedConfigs")
        ?.optJSONObject("browseEndpointContextMusicConfig")?.optString("pageType")

    private fun findObject(node: Any?, key: String): JSONObject? {
        var hit: JSONObject? = null
        forEachObject(node, key) { if (hit == null) hit = it }
        return hit
    }

    /** Calls [block] for every object stored under [key], depth first, in document order. */
    private fun forEachObject(node: Any?, key: String, block: (JSONObject) -> Unit) {
        when (node) {
            is JSONObject -> {
                val keys = node.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = node.opt(k)
                    if (k == key && v is JSONObject) block(v) else forEachObject(v, key, block)
                }
            }
            is JSONArray -> for (i in 0 until node.length()) forEachObject(node.opt(i), key, block)
        }
    }
}
