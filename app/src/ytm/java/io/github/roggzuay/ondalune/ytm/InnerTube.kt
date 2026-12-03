package io.github.roggzuay.ondalune.ytm

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest

/** Signed-in YouTube Music, from the cookies the sign-in page left behind. */
object YtmAuth {
    const val ORIGIN = "https://music.youtube.com"

    /** The value of cookie [name] in a `a=b; c=d` header, or null. */
    fun cookie(cookies: String, name: String): String? = cookies.split(';')
        .map { it.trim() }
        .firstOrNull { it.startsWith("$name=") }
        ?.substringAfter('=')
        ?.takeIf { it.isNotBlank() }

    /** The SAPISID secret that signs requests; Google sets it under one of two names. */
    fun sapisid(cookies: String): String? = cookie(cookies, "SAPISID") ?: cookie(cookies, "__Secure-3PAPISID")

    /** Whether these cookies can sign requests at all. */
    fun isSignedIn(cookies: String): Boolean = sapisid(cookies) != null

    /** `SAPISIDHASH <ts>_<sha1(ts + " " + SAPISID + " " + origin)>`, the header YouTube's own web app sends. */
    fun authorization(sapisid: String, epochSeconds: Long, origin: String = ORIGIN): String {
        val digest = MessageDigest.getInstance("SHA-1").digest("$epochSeconds $sapisid $origin".toByteArray())
        return "SAPISIDHASH ${epochSeconds}_" + digest.joinToString("") { "%02x".format(it) }
    }
}

class YtmSignedOutException : IOException("YouTube Music signed you out. Sign in again.")

/**
 * The WEB_REMIX InnerTube API that music.youtube.com itself uses. [baseUrl] is swappable so tests
 * can point it at a MockWebServer.
 */
class InnerTube(
    private val http: OkHttpClient,
    private val baseUrl: String = YtmAuth.ORIGIN,
    private val clock: () -> Long = { System.currentTimeMillis() / 1000 }
) {
    // A manually attached Cookie header must never be replayed to a redirect destination.
    private val authenticatedHttp = http.newBuilder().followRedirects(false).followSslRedirects(false).build()

    /** Bumped by hand when YouTube stops accepting it; a newer one is read from the web page when possible. */
    @Volatile var clientVersion: String = FALLBACK_CLIENT_VERSION

    suspend fun browse(cookies: String, browseId: String): JSONObject =
        post(cookies, "browse", JSONObject().put("browseId", browseId))

    suspend fun continuation(cookies: String, token: String): JSONObject =
        post(cookies, "browse", JSONObject().put("continuation", token))

    /** Likes ([like]) or un-likes a song. */
    suspend fun like(cookies: String, videoId: String, like: Boolean) {
        post(cookies, if (like) "like/like" else "like/removelike", JSONObject().put("target", JSONObject().put("videoId", videoId)))
    }

    /** YouTube Music's search, songs only (not videos, albums or artists). */
    suspend fun searchSongs(cookies: String, query: String): JSONObject =
        post(cookies, "search", JSONObject().put("query", query).put("params", SONGS_ONLY))

    /** Every song of a list (library songs, liked songs, a playlist), following continuations up to [limit]. */
    suspend fun allSongs(cookies: String, browseId: String, limit: Int = 10_000, onPage: (Int) -> Unit = {}): List<YtmSong> {
        val songs = ArrayList<YtmSong>()
        var page = InnerTubeParser.songPage(browse(cookies, browseId))
        val seen = HashSet<String>()
        while (true) {
            page.songs.filterTo(songs) { seen.add(it.videoId) }
            onPage(songs.size)
            val next = page.continuation ?: break
            if (songs.size >= limit) break
            page = InnerTubeParser.songPage(continuation(cookies, next))
        }
        return songs
    }

    /** Reads the current web client version from music.youtube.com, keeping the old one if that fails. */
    suspend fun refreshClientVersion() = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("$baseUrl/").header("User-Agent", USER_AGENT).build()
            http.newCall(req).execute().use { res ->
                Regex(""""INNERTUBE_CLIENT_VERSION":"(\d+\.\d{8}\.\d+\.\d+)""").find(res.body?.string().orEmpty())
                    ?.groupValues?.get(1)?.let { clientVersion = it }
            }
        }
    }

    private suspend fun post(cookies: String, endpoint: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val sapisid = YtmAuth.sapisid(cookies) ?: throw YtmSignedOutException()
        body.put("context", JSONObject().put("client", JSONObject()
            .put("clientName", "WEB_REMIX")
            .put("clientVersion", clientVersion)
            .put("hl", "en")
            .put("gl", "US")))
        val req = Request.Builder()
            .url("$baseUrl/youtubei/v1/$endpoint?prettyPrint=false")
            .header("User-Agent", USER_AGENT)
            .header("Cookie", cookies)
            .header("Authorization", YtmAuth.authorization(sapisid, clock()))
            .header("Origin", YtmAuth.ORIGIN)
            .header("X-Origin", YtmAuth.ORIGIN)
            .header("X-Goog-AuthUser", "0")
            .post(body.toString().toRequestBody(JSON))
            .build()
        authenticatedHttp.newCall(req).execute().use { res ->
            if (res.code == 401 || res.code == 403) throw YtmSignedOutException()
            if (!res.isSuccessful) throw IOException("YouTube Music answered HTTP ${res.code}")
            JSONObject(res.body?.string().orEmpty())
        }
    }

    companion object {
        const val FALLBACK_CLIENT_VERSION = "1.20261124.13.00"
        const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"
        const val LIBRARY_SONGS = "FEmusic_liked_videos"
        const val LIKED_SONGS = "VLLM"
        const val LIBRARY_PLAYLISTS = "FEmusic_liked_playlists"
        /** What was played, newest first, on any device signed in to the account. */
        const val HISTORY = "FEmusic_history"
        /** The search filter YouTube Music's own "Songs" chip sends. */
        const val SONGS_ONLY = "EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D"
        private val JSON = "application/json".toMediaType()
    }
}
