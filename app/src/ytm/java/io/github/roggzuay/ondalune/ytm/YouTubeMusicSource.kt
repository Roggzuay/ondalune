package io.github.roggzuay.ondalune.ytm

import io.github.roggzuay.ondalune.data.local.OndaluneCredentialSecurity
import io.github.roggzuay.ondalune.data.model.PingDiagnosticResult
import io.github.roggzuay.ondalune.data.model.RemotePlaylist
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient.LibrarySnapshot
import io.github.roggzuay.ondalune.data.source.MusicSource

/**
 * A signed-in YouTube Music library as an Ondalune source. The "server" row holds the sign-in
 * cookies (encrypted, like any server password). Songs play through Ondalune's own engine, so EQ,
 * reverb and the rest apply.
 */
class YouTubeMusicSource(
    private val innerTube: InnerTube,
    private val streams: () -> YtmStreams
) : MusicSource {

    override suspend fun ping(server: SubsonicServerConfig): PingDiagnosticResult {
        val started = System.currentTimeMillis()
        return runCatching {
            innerTube.refreshClientVersion()
            val res = innerTube.browse(cookies(server), InnerTube.LIBRARY_SONGS)
            if (InnerTubeParser.isLoggedIn(res)) {
                PingDiagnosticResult(true, "Signed in to YouTube Music", serverType = "YouTube Music",
                    latencyMs = System.currentTimeMillis() - started)
            } else {
                PingDiagnosticResult(false, "YouTube didn't accept the sign-in. Sign in again.")
            }
        }.getOrElse {
            io.github.roggzuay.ondalune.data.diagnostics.Diagnostics.note("YouTube Music", "sign-in check failed", it)
            PingDiagnosticResult(false, it.message ?: "Couldn't reach YouTube Music")
        }
    }

    /** Library songs and liked songs, merged; liked ones come in hearted. */
    override suspend fun fetchLibrary(server: SubsonicServerConfig, onProgress: (Int) -> Unit): LibrarySnapshot? {
        val cookies = cookies(server)
        val library = runCatching { innerTube.allSongs(cookies, InnerTube.LIBRARY_SONGS, onPage = onProgress) }
        val liked = runCatching {
            innerTube.allSongs(cookies, InnerTube.LIKED_SONGS) { onProgress((library.getOrNull()?.size ?: 0) + it) }
        }
        library.exceptionOrNull()?.let { io.github.roggzuay.ondalune.data.diagnostics.Diagnostics.note("YouTube Music", "library songs failed", it) }
        liked.exceptionOrNull()?.let { io.github.roggzuay.ondalune.data.diagnostics.Diagnostics.note("YouTube Music", "liked songs failed", it) }
        if (library.isFailure && liked.isFailure) return null
        val likedIds = liked.getOrDefault(emptyList()).mapTo(HashSet()) { it.videoId }
        val songs = (library.getOrDefault(emptyList()) + liked.getOrDefault(emptyList())).distinctBy { it.videoId }
        return LibrarySnapshot(
            songs.map { it.toTrack(server.id, starred = it.videoId in likedIds) },
            complete = library.isSuccess && liked.isSuccess
        )
    }

    override suspend fun playablePath(server: SubsonicServerConfig, track: SubsonicTrack): String? =
        videoId(track.id)?.let { streams().audioUrl(it) }

    /** YouTube's own lyrics aren't timed; Ondalune's other lyric sources take over. */
    override suspend fun lyrics(server: SubsonicServerConfig, track: SubsonicTrack) = TrackLyricsResult()

    override suspend fun setFavourite(server: SubsonicServerConfig, itemId: String, favourite: Boolean, isArtist: Boolean) {
        if (isArtist) return
        videoId(itemId)?.let { innerTube.like(cookies(server), it, favourite) }
    }

    override suspend fun playlists(server: SubsonicServerConfig): List<RemotePlaylist>? = runCatching {
        InnerTubeParser.playlists(innerTube.browse(cookies(server), InnerTube.LIBRARY_PLAYLISTS)).map {
            RemotePlaylist(
                id = it.id, name = it.title, comment = "", owner = "", isPublic = false,
                songCount = it.songCount, coverArtId = it.thumbnailUrl.orEmpty(), changed = ""
            )
        }
    }.onFailure { io.github.roggzuay.ondalune.data.diagnostics.Diagnostics.note("YouTube Music", "playlists failed", it) }.getOrNull()

    override suspend fun playlistSongs(server: SubsonicServerConfig, playlistId: String): List<SubsonicTrack>? = runCatching {
        innerTube.allSongs(cookies(server), "VL$playlistId").map { it.toTrack(server.id, starred = false) }
    }.onFailure { io.github.roggzuay.ondalune.data.diagnostics.Diagnostics.note("YouTube Music", "playlist songs failed", it) }.getOrNull()

    /**
     * `newest`: the first page of library songs, which YouTube Music lists most recently added
     * first. `recent`: the account's listening history. It counts no plays, so no `frequent`.
     */
    override suspend fun albumOrder(server: SubsonicServerConfig, type: String): List<String>? = runCatching {
        val songs = when (type) {
            "newest" -> InnerTubeParser.songPage(innerTube.browse(cookies(server), InnerTube.LIBRARY_SONGS)).songs
            "recent" -> InnerTubeParser.everySong(innerTube.browse(cookies(server), InnerTube.HISTORY))
            else -> return null
        }
        songs.mapNotNull { it.albumId }.distinct().map { ID_PREFIX + it }
    }.onFailure { io.github.roggzuay.ondalune.data.diagnostics.Diagnostics.note("YouTube Music", "home shelf order failed", it) }.getOrNull()

    override suspend fun searchCatalog(server: SubsonicServerConfig, query: String): List<SubsonicTrack>? = runCatching {
        InnerTubeParser.everySong(innerTube.searchSongs(cookies(server), query))
            .distinctBy { it.videoId }
            .map { it.toTrack(server.id, starred = false) }
    }.onFailure { io.github.roggzuay.ondalune.data.diagnostics.Diagnostics.note("YouTube Music", "catalogue search failed", it) }.getOrNull()

    private fun cookies(server: SubsonicServerConfig): String =
        OndaluneCredentialSecurity.tryDecryptCredential(server.passwordOrToken).getOrDefault("")

    companion object {
        const val ID_PREFIX = io.github.roggzuay.ondalune.data.model.YOUTUBE_TRACK_PREFIX

        fun videoId(trackId: String): String? = trackId.takeIf { it.startsWith(ID_PREFIX) }?.removePrefix(ID_PREFIX)

        fun YtmSong.toTrack(serverId: Long, starred: Boolean) = SubsonicTrack(
            id = ID_PREFIX + videoId,
            serverId = serverId,
            title = title,
            artist = artist.ifBlank { "Unknown artist" },
            artistId = ID_PREFIX + (artistId ?: "artist:" + artist.lowercase()),
            album = album.orEmpty(),
            albumId = albumId?.let { ID_PREFIX + it }.orEmpty(),
            durationSec = durationSec,
            bitRate = 160,
            suffix = "OPUS",
            starred = starred,
            year = 0,
            genre = "",
            folderPath = "",
            coverArtUrl = thumbnailUrl.orEmpty()
        )
    }
}
