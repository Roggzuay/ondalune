package io.github.roggzuay.ondalune.ytm

import android.content.Context
import androidx.compose.runtime.Composable
import io.github.roggzuay.ondalune.data.model.PingDiagnosticResult
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient.LibrarySnapshot
import io.github.roggzuay.ondalune.data.source.MusicSource

/**
 * F-Droid and Play builds: no YouTube Music. Same names as src/ytm, so the rest of the app never
 * asks which build it is in. A YouTube Music row restored from a GitHub build's backup just fails
 * to connect.
 */
object YouTubeMusic {
    const val AVAILABLE = false
    const val BASE_URL = "https://music.youtube.com"

    @Suppress("UNUSED_PARAMETER")
    fun source(context: Context): MusicSource = Unavailable

    @Suppress("UNUSED_PARAMETER")
    @Composable
    fun SignInButton(onSignedIn: (cookies: String) -> Unit) = Unit

    private object Unavailable : MusicSource {
        override suspend fun ping(server: SubsonicServerConfig) =
            PingDiagnosticResult(false, "YouTube Music is only in the GitHub build of Ondalune")
        override suspend fun fetchLibrary(server: SubsonicServerConfig, onProgress: (Int) -> Unit): LibrarySnapshot? = null
        override suspend fun playablePath(server: SubsonicServerConfig, track: SubsonicTrack): String? = null
        override suspend fun lyrics(server: SubsonicServerConfig, track: SubsonicTrack) = TrackLyricsResult()
    }
}
