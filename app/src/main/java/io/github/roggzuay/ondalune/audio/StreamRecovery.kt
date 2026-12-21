package io.github.roggzuay.ondalune.audio

import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketException
import java.net.UnknownHostException
import kotlin.math.min

/**
 * When a song that streams loses its connection, the player opens it again where it stopped: soon
 * at first, then less often, [MaxTries] times in a row before it shows the error. Playing on for a
 * while ([ProgressMs]) past the last loss starts the count over.
 */
internal class StreamRecovery {
    private var trackId: String? = null
    private var tries = 0
    private var lastAtMs = 0L

    /** The wait before trying [trackId] again from [atMs]; null when it's time to give up. */
    fun next(trackId: String, atMs: Long): Long? {
        if (trackId != this.trackId || atMs > lastAtMs + ProgressMs) {
            this.trackId = trackId
            tries = 0
        }
        lastAtMs = atMs
        if (++tries > MaxTries) return null
        return min(1_000L shl min(tries - 1, 4), 15_000L)
    }

    /** The listener asked for the song again: the next loss starts a new count. */
    fun reset() {
        trackId = null
        tries = 0
    }

    companion object {
        const val MaxTries = 8
        const val ProgressMs = 15_000L

        /**
         * A connection that dropped, timed out or stalled. Not a song the server refuses, a file
         * that is gone, a certificate it won't accept, or data that can't decode: none of those
         * get better by asking again, and retrying them only hid the real error behind a minute
         * of buffering.
         */
        fun isConnectionLoss(e: Throwable): Boolean {
            val chain = generateSequence(e) { it.cause }.take(8).toList()
            return chain.none { it is HttpStatusException } && chain.any {
                it is StreamLostException || it is SocketException || it is UnknownHostException ||
                    // Socket and OkHttp timeouts.
                    it is InterruptedIOException
            }
        }
    }
}

/** The server answered [code] for the song: asking again won't help. */
internal class HttpStatusException(val code: Int) : IOException("HTTP $code")

/** The stream stopped arriving: the server went quiet or the connection is gone. Worth asking again. */
internal class StreamLostException(message: String, cause: Throwable? = null) : IOException(message, cause)
