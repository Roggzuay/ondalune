package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.LoopState
import io.github.roggzuay.ondalune.audio.MomentPlayer
import io.github.roggzuay.ondalune.audio.SourceRingBuffer
import io.github.roggzuay.ondalune.audio.beatsToMs
import io.github.roggzuay.ondalune.data.recipe.Moment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.management.ManagementFactory

/**
 * Loop in song time. The source is a ramp: song frame n carries the value n on the left channel
 * and -n on the right, so every output frame says which song frame it is.
 */
class MomentPlayerTest {
    private val rate = 48_000

    @Test fun decoderTimestampRoundingKeepsLoopsSampleExact() {
        for (sampleRate in listOf(44_100, 48_000)) {
            val player = MomentPlayer(SourceRingBuffer(sampleRate * 20))
            player.trigger(0, 500, 2, sampleRate)
            // MediaCodec timestamps are whole microseconds, then positionFrames truncates again.
            val run = Run(player, rate = sampleRate, timestamp = { frame ->
                (frame * 1_000_000L / sampleRate) * sampleRate / 1_000_000L
            }).runUntil(sampleRate * 2)
            val length = sampleRate / 2
            for (i in 0 until sampleRate * 2) {
                val expected = if (i < length * 2) i % length else i - length
                assertEquals("At $sampleRate Hz, output frame $i", expected.toLong(), run.out[i])
            }
            assertEquals(listOf(1, 2), run.passes)
        }
    }

    @Test fun explicitOneFrameSeekStillDropsLoopAndStartsAtNewPosition() {
        val player = MomentPlayer(SourceRingBuffer(rate * 20))
        player.trigger(0, 500, 4, rate)
        player.process(FloatArray(2048), 1024, 0, rate)
        player.reset()
        player.process(FloatArray(2048), 1024, 1025, rate)
        assertNull(player.state.value)
        assertEquals(2049L, player.outputSongFrame())
    }

    /**
     * Drives a [MomentPlayer] the way the engine's PCM loop does: while it holds the decoder the
     * output comes from [MomentPlayer.render]; otherwise the ramp "decoder" is pulled for as many
     * frames as [MomentPlayer.decoderFramesWanted] allows and handed to [MomentPlayer.process].
     * The decoder only moves when it is pulled, so held audio is never dropped.
     */
    private class Run(
        val player: MomentPlayer,
        val songFrames: Long = Long.MAX_VALUE,
        val chunk: Int = 1024,
        val rate: Int = 48_000,
        val timestamp: (Long) -> Long = { it }
    ) {
        var decoderPos = 0L
        val out = ArrayList<Long>()
        val passes = ArrayList<Int>()
        var ended = false
        private val buf = FloatArray(chunk * 2)

        fun step() {
            val n: Int
            if (player.holdsDecoder()) {
                n = player.render(buf, chunk)
            } else {
                val want = player.decoderFramesWanted(chunk)
                val left = songFrames - decoderPos
                val take = minOf(want.toLong(), left).toInt()
                if (take <= 0) {
                    if (player.songEnded()) return step()
                    ended = true
                    return
                }
                for (i in 0 until take) {
                    buf[i * 2] = (decoderPos + i).toFloat()
                    buf[i * 2 + 1] = -(decoderPos + i).toFloat()
                }
                player.process(buf, take, timestamp(decoderPos), rate)
                decoderPos += take
                n = take
            }
            for (i in 0 until n) {
                val l = buf[i * 2].toLong()
                check(buf[i * 2 + 1].toLong() == -l) { "channels out of step at ${out.size}" }
                out += l
            }
            player.state.value?.passIndex?.let { if (passes.lastOrNull() != it) passes += it }
        }

        fun runUntil(frames: Int): Run {
            while (out.size < frames && !ended) step()
            return this
        }

        fun runToEnd(): Run {
            while (!ended) step()
            return this
        }

        /** Indices where the output does not continue with the next song frame. */
        fun jumps(): List<Int> = (1 until out.size).filter { out[it] != out[it - 1] + 1 }
    }

    private fun player(capacityFrames: Int = 20 * 48_000) = MomentPlayer(SourceRingBuffer(capacityFrames))

    private fun assertRamp(out: List<Long>, from: Int, until: Int, firstValue: Long) {
        for (i in from until until) assertEquals("output frame $i", firstValue + (i - from), out[i])
    }

    @Test
    fun loopPlaysExactlyRepeatsPasses() {
        val p = player()
        p.trigger(startSongMs = 0, lengthMs = 500, repeats = 2, sampleRate = rate)
        val run = Run(p).runUntil(100_000)

        assertRamp(run.out, 0, 24_000, 0)
        assertRamp(run.out, 24_000, 48_000, 0)
        // Held back, not dropped: the song carries on from the end of the stretch.
        assertRamp(run.out, 48_000, 100_000, 24_000)
        assertEquals(listOf(1, 2), run.passes)
        assertNull(p.state.value)
    }

    @Test
    fun fourRepeatsPlayFourPasses() {
        val p = player()
        p.trigger(0, 250, 4, rate)
        val run = Run(p).runUntil(80_000)

        assertEquals(4, run.out.count { it == 0L })
        assertEquals(listOf(12_000, 24_000, 36_000), run.jumps())
        assertRamp(run.out, 48_000, 80_000, 12_000)
        assertEquals(listOf(1, 2, 3, 4), run.passes)
    }

    @Test
    fun stretchAlreadyWrittenCountsAsPassOne() {
        val p = player()
        val run = Run(p).runUntil(30_000)
        val decoded = run.decoderPos // 30 720: past the end of the stretch below
        val at = run.out.size

        p.trigger(100, 250, 2, rate) // frames 4 800 until 16 800
        assertEquals(LoopState(100, 250, 2, 2), p.state.value)
        run.runUntil(at + 12_000 + (decoded - 16_800).toInt() + 20_000)

        // Pass 2 is the very next frame, then the song goes on from the stretch's end without a skip.
        assertRamp(run.out, at, at + 12_000, 4_800)
        assertRamp(run.out, at + 12_000, run.out.size, 16_800)
        assertNull(p.state.value)
    }

    @Test
    fun loopInBeatsUsesBpm() {
        assertEquals(2000L, beatsToMs(4f, 120f))
        assertEquals(667L, beatsToMs(1f, 90f))
        assertEquals(8000L, beatsToMs(16f, 120f))
    }

    @Test
    fun stopFinishesWithoutJump() {
        val p = player()
        p.trigger(0, 500, 4, rate)
        val run = Run(p).runUntil(24_000 + 5_000)
        assertEquals(2, p.state.value?.passIndex)

        p.stop()
        assertNull(p.state.value)
        run.runUntil(120_000)

        // One jump only, back to the start for pass 2; no pass 3 and no jump forward.
        assertEquals(listOf(24_000), run.jumps())
        assertRamp(run.out, 24_000, 120_000, 0)
    }

    @Test
    fun cancelIsImmediate() {
        val p = player()
        p.trigger(0, 500, 4, rate)
        val run = Run(p).runUntil(24_000 + 5_000)
        val decoderHead = run.decoderPos
        val at = run.out.size

        p.cancel()
        assertNull(p.state.value)
        assertFalse(p.holdsDecoder())
        run.runUntil(at + 2_000)
        assertEquals(decoderHead, run.out[at])
        assertRamp(run.out, at, run.out.size, decoderHead)
    }

    @Test
    fun loopPastSongEndClamps() {
        val p = player()
        p.setSongEnd(32_000)
        p.trigger(400, 500, 3, rate) // 19 200 + 24 000 is past the end at 32 000
        assertEquals(LoopState(400, 267, 3, 1), p.state.value)
        val run = Run(p, songFrames = 32_000).runToEnd()

        assertEquals(32_000 + 2 * 12_800, run.out.size)
        assertRamp(run.out, 0, 32_000, 0)
        assertRamp(run.out, 32_000, 44_800, 19_200)
        assertRamp(run.out, 44_800, 57_600, 19_200)
    }

    @Test
    fun loopPastAnUnknownEndClampsWhereTheSongStops() {
        val p = player()
        p.trigger(400, 500, 3, rate)
        val run = Run(p, songFrames = 32_000).runToEnd()

        assertEquals(32_000 + 2 * 12_800, run.out.size)
        assertRamp(run.out, 32_000, 44_800, 19_200)
        assertRamp(run.out, 44_800, 57_600, 19_200)
    }

    @Test
    fun songEndMovingCloserClampsARunningFirstPass() {
        val p = player()
        p.trigger(0, 500, 2, rate)
        val run = Run(p).runUntil(5_000)
        // A crossfade got lined up: the song now has to hand over at 12 000.
        p.setSongEnd(12_000)
        run.runUntil(30_000)

        // The decoder was never pulled past the new end while the loop ran.
        assertEquals(listOf(12_000), run.jumps())
        assertRamp(run.out, 12_000, 24_000, 0)
        assertRamp(run.out, 24_000, 30_000, 12_000)
    }

    @Test
    fun rearmKeepsStart() {
        val p = player()
        p.trigger(0, 500, 4, rate)
        val run = Run(p).runUntil(24_000 + 5_000)
        val at = run.out.size
        val position = run.out.last() + 1

        p.rearm(lengthMs = 250, repeats = 2)
        assertEquals(LoopState(0, 250, 2, 1), p.state.value)
        run.runUntil(at + 80_000)

        // The pass under way runs on to the new end, plays once more from the same start, then
        // the song continues from the new end: ring first, then the decoder.
        val toEnd = (12_000 - position).toInt()
        assertRamp(run.out, at, at + toEnd, position)
        assertRamp(run.out, at + toEnd, at + toEnd + 12_000, 0)
        assertRamp(run.out, at + toEnd + 12_000, run.out.size, 12_000)
        assertNull(p.state.value)
    }

    @Test
    fun scheduledLoopFiresAtAtMs() {
        val p = player()
        p.schedule(
            listOf(
                Moment.Loop(atMs = 200, lengthMs = 250, repeats = 3),
                // Beats only: resolved to ms by the caller, ignored here.
                Moment.Loop(atMs = 1000, lengthBeats = 4f, repeats = 2)
            )
        )
        val run = Run(p).runUntil(100_000)

        assertEquals(listOf(21_600, 33_600), run.jumps())
        assertRamp(run.out, 21_600, 33_600, 9_600)
        assertRamp(run.out, 33_600, 45_600, 9_600)
        assertRamp(run.out, 45_600, 100_000, 21_600)
    }

    @Test
    fun scheduledLoopFiresAgainAfterSeekingBack() {
        val p = player()
        p.schedule(listOf(Moment.Loop(atMs = 200, lengthMs = 250, repeats = 2)))
        val run = Run(p).runUntil(40_000)
        assertEquals(1, run.jumps().size)

        // A seek: the engine clears the player and the decoder starts again at the seek target.
        p.reset()
        run.decoderPos = 0L
        val at = run.out.size
        run.runUntil(at + 40_000)

        val after = run.jumps().filter { it > at }
        assertEquals(listOf(at + 21_600), after)
    }

    @Test
    fun aScheduledLoopReplacedByAnEarlierHeldLoopStillPlaysWhenTheSongGetsThere() {
        val p = player()
        p.schedule(listOf(Moment.Loop(atMs = 450, lengthMs = 250, repeats = 2))) // 21 600 until 33 600
        val run = Run(p).runUntil(30_000)
        val at = run.out.size // 30 720: the scheduled loop is in its first pass
        assertEquals(LoopState(450, 250, 2, 1), p.state.value)

        // A loop held from further back takes over: 4 800 until 16 800, its first pass already heard.
        p.trigger(100, 250, 2, rate)
        run.runUntil(at + 60_000)

        // Pass 2 of the held loop, then the song goes on through the ring and the scheduled
        // loop, whose start is still ahead, plays both its passes.
        assertEquals(listOf(at, at + 28_800), run.jumps())
        assertRamp(run.out, at, at + 12_000, 4_800)
        assertRamp(run.out, at + 12_000, at + 28_800, 16_800)
        assertRamp(run.out, at + 28_800, at + 40_800, 21_600)
        assertRamp(run.out, at + 40_800, run.out.size, 33_600)
        assertNull(p.state.value)
    }

    @Test
    fun stoppingAScheduledLoopRightOnItsStartDoesNotStartItAgain() {
        val p = player()
        p.schedule(listOf(Moment.Loop(atMs = 200, lengthMs = 250, repeats = 4))) // 9 600 until 21 600
        // Chunks of 1 200 frames end exactly on the seam, so pass 2 has not played a frame yet.
        val run = Run(p, chunk = 1_200).runUntil(21_600)
        assertEquals(2, p.state.value?.passIndex)

        p.stop()
        run.runUntil(60_000)

        assertNull(p.state.value)
        assertEquals(listOf(21_600), run.jumps())
        assertRamp(run.out, 21_600, run.out.size, 9_600)
    }

    @Test
    fun trackChangeDropsLoopAndSchedule() {
        val p = player()
        p.schedule(listOf(Moment.Loop(atMs = 900, lengthMs = 250, repeats = 2)))
        p.trigger(0, 500, 4, rate)
        val run = Run(p).runUntil(30_000)

        p.trackChanged()
        assertNull(p.state.value)
        assertFalse(p.holdsDecoder())
        // The next song starts at its own frame 0; nothing of the old song plays or fires.
        run.decoderPos = 0L
        val at = run.out.size
        run.runUntil(at + 60_000)
        assertRamp(run.out, at, run.out.size, 0)
    }

    @Test
    fun evictedStartFallsBackWithoutSilence() {
        val p = player(capacityFrames = 48_000)
        val run = Run(p).runUntil(144_000)
        val oldest = run.decoderPos - 48_000
        val at = run.out.size

        p.trigger(0, 250, 2, rate) // frame 0 is long gone from a 1 s ring
        assertEquals(oldest * 1000 / rate, p.state.value?.startSongMs)
        run.runUntil(at + 60_000)

        assertEquals(oldest, run.out[at])
        assertRamp(run.out, at, at + 12_000, oldest)
        assertTrue("never silence", run.out.drop(at).all { it > 0L })
        assertRamp(run.out, at + 12_000, run.out.size, oldest + 12_000)
    }

    @Test
    fun loopShorterThanTheMinimumIsRefused() {
        val p = player()
        p.trigger(0, MomentPlayer.MinLoopMs - 1, 4, rate)
        assertNull(p.state.value)
        p.schedule(listOf(Moment.Loop(atMs = 100, lengthMs = 100, repeats = 2)))
        val run = Run(p).runUntil(50_000)
        assertTrue(run.jumps().isEmpty())
    }

    @Test
    fun clampedBelowTheMinimumIsNoLoop() {
        val p = player()
        p.setSongEnd(30_000)
        p.trigger(500, 1_000, 4, rate) // 24 000 until the end: 125 ms
        assertNull(p.state.value)
        val run = Run(p, songFrames = 30_000).runToEnd()
        assertTrue(run.jumps().isEmpty())
    }

    @Test
    fun rearmBelowTheMinimumKeepsTheRunningLoop() {
        val p = player()
        p.trigger(0, 500, 4, rate)
        Run(p).runUntil(5_000)
        p.rearm(100, 2)
        assertEquals(LoopState(0, 500, 4, 1), p.state.value)
    }

    @Test
    fun repeatsOfOneIsNoLoop() {
        val p = player()
        p.trigger(0, 500, 1, rate)
        assertNull(p.state.value)
        val run = Run(p).runUntil(50_000)
        assertTrue(run.jumps().isEmpty())
    }

    @Test
    fun processAndRenderDoNotAllocate() {
        val bean = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
        assertTrue("this JVM can measure allocation", bean.isThreadAllocatedMemorySupported && bean.isThreadAllocatedMemoryEnabled)
        val p = player()
        val buf = FloatArray(1024 * 2)
        var pos = 0L
        fun drive(chunks: Int) {
            repeat(chunks) {
                if (p.holdsDecoder()) {
                    p.render(buf, 1024)
                } else {
                    val n = p.decoderFramesWanted(1024)
                    p.process(buf, n, pos, rate)
                    pos += n
                }
                p.outputSongFrame()
                p.lastJumpOffset()
            }
        }
        // Warm up (class loading, JIT), then measure a whole loop: arm, passes, tail, decoder.
        p.trigger(0, 250, 4, rate)
        drive(200)
        p.trigger(pos * 1000 / rate, 250, 4, rate)
        val thread = Thread.currentThread().id
        val before = bean.getThreadAllocatedBytes(thread)
        drive(200)
        val allocated = bean.getThreadAllocatedBytes(thread) - before
        assertEquals("bytes allocated on the audio path", 0L, allocated)
    }
}
