package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.HttpStatusException
import io.github.roggzuay.ondalune.audio.StreamRecovery
import io.github.roggzuay.ondalune.audio.StreamLostException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamRecoveryTest {
    @Test
    fun waitsLongerEachTimeThenGivesUp() {
        val r = StreamRecovery()
        val waits = (1..StreamRecovery.MaxTries).map { r.next("song", 30_000L) }
        assertEquals(listOf(1_000L, 2_000L, 4_000L, 8_000L, 15_000L, 15_000L, 15_000L, 15_000L), waits)
        assertNull("gives up after ${StreamRecovery.MaxTries} in a row", r.next("song", 30_000L))
    }

    @Test
    fun anotherSongStartsTheCountOver() {
        val r = StreamRecovery()
        repeat(5) { r.next("one", 0L) }
        assertEquals(1_000L, r.next("two", 0L))
    }

    @Test
    fun playingOnAWhileStartsTheCountOver() {
        val r = StreamRecovery()
        repeat(StreamRecovery.MaxTries) { r.next("song", 10_000L) }
        // It played on past where it last stopped, then lost the connection again.
        assertEquals(1_000L, r.next("song", 10_000L + StreamRecovery.ProgressMs + 1))
    }

    @Test
    fun stoppingAtTheSamePlaceKeepsCounting() {
        val r = StreamRecovery()
        r.next("song", 10_000L)
        assertEquals(2_000L, r.next("song", 12_000L))
    }

    @Test
    fun resetStartsTheCountOver() {
        val r = StreamRecovery()
        repeat(StreamRecovery.MaxTries) { r.next("song", 0L) }
        r.reset()
        assertEquals(1_000L, r.next("song", 0L))
    }

    @Test
    fun aLostConnectionIsOneToRetry() {
        assertTrue(StreamRecovery.isConnectionLoss(StreamLostException("Stream stalled")))
        assertTrue(StreamRecovery.isConnectionLoss(java.net.SocketException("Connection reset")))
        assertTrue(StreamRecovery.isConnectionLoss(java.net.ConnectException("Network is unreachable")))
        assertTrue(StreamRecovery.isConnectionLoss(java.io.InterruptedIOException("timeout")))
        assertTrue(StreamRecovery.isConnectionLoss(SocketTimeoutException()))
        assertTrue(StreamRecovery.isConnectionLoss(UnknownHostException("music.example")))
        // As a song's source wraps what the network threw.
        assertTrue(StreamRecovery.isConnectionLoss(IllegalStateException("resolve failed", SocketTimeoutException())))
    }

    @Test
    fun aRefusedOrUndecodableSongIsNot() {
        assertFalse(StreamRecovery.isConnectionLoss(HttpStatusException(404)))
        assertFalse(StreamRecovery.isConnectionLoss(IOException("wrapped", HttpStatusException(403))))
        assertFalse(StreamRecovery.isConnectionLoss(IllegalStateException("codec")))
        // A song gone from the phone or the server: buffering through every try only hid that.
        assertFalse(StreamRecovery.isConnectionLoss(java.io.FileNotFoundException("\"Song\" is no longer on this phone")))
        // A certificate the phone won't accept is the same on every try.
        assertFalse(StreamRecovery.isConnectionLoss(
            javax.net.ssl.SSLHandshakeException("bad cert").apply { initCause(java.security.cert.CertificateException("expired")) }
        ))
        // Damaged data, read without a network fault.
        assertFalse(StreamRecovery.isConnectionLoss(IOException("FLAC frame of 12 bytes")))
        assertFalse(StreamRecovery.isConnectionLoss(IOException("Stream stalled")))
    }
}
