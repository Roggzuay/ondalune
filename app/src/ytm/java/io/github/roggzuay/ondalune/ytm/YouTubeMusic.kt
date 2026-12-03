package io.github.roggzuay.ondalune.ytm

import android.content.Context
import androidx.compose.runtime.Composable
import io.github.roggzuay.ondalune.data.source.MusicSource
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** GitHub build: YouTube Music is available. The F-Droid and Play builds compile src/noYtm instead. */
object YouTubeMusic {
    const val AVAILABLE = true
    const val BASE_URL = YtmAuth.ORIGIN

    private val http by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
    private val innerTube by lazy { InnerTube(http) }
    private val streams by lazy { YtmStreams(http) }
    private val source by lazy { YouTubeMusicSource(innerTube) { streams } }

    @Suppress("UNUSED_PARAMETER")
    fun source(context: Context): MusicSource = source

    /** A "Sign in to YouTube Music" button; [onSignedIn] gets the cookie header once sign-in finishes. */
    @Composable
    fun SignInButton(onSignedIn: (cookies: String) -> Unit) = YtmSignInButton(onSignedIn)
}
