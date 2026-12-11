package io.github.roggzuay.ondalune.audio

import io.github.roggzuay.ondalune.data.recipe.Moment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToLong

/** A running loop: [repeats] plays of [lengthMs] from [startSongMs] (song time), now on pass [passIndex] (1-based). */
data class LoopState(val startSongMs: Long, val lengthMs: Long, val repeats: Int, val passIndex: Int)

/** Length of [beats] at [bpm], in ms. */
fun beatsToMs(beats: Float, bpm: Float): Long = (beats * 60_000f / bpm).roundToLong()

/**
 * Loop, in song time (source frames, before speed and pitch, which the AudioTrack applies later).
 *
 * Sits in the PCM loop between the decoder (the mixer) and the effects. Every decoded frame goes
 * into [ring] stamped with its song frame, so a stretch can be played again gaplessly with no seek
 * and no flush. Two heads describe where things are:
 * - the decoder head: the song frame of the next frame the decoder would give;
 * - the output head: the song frame of the next frame handed on to the effects.
 *
 * While the output head is behind the decoder head the output comes from the ring and the decoder
 * is held where it is ([holdsDecoder]): its audio is kept, not dropped. A loop is a stretch
 * `[start, end)` played `repeats` times in all, the first play included: each time the output
 * head reaches the end with passes left it goes back to the start. After the last pass it simply
 * carries on (ring up to the decoder head, then the decoder again), so the song continues from the
 * end of the stretch with no jump.
 *
 * The engine drives it once per chunk: when [holdsDecoder], [render]; otherwise it pulls at most
 * [decoderFramesWanted] frames from the decoder and hands them to [process], which records them
 * and, if a pass ends inside the chunk, replaces the rest of it in place with the next pass.
 *
 * Every method takes the same lock, so the main thread may trigger or stop a loop while the audio
 * thread renders, and an old audio thread still finishing its last chunk can't corrupt the ring.
 * [process], [render] and the per-chunk queries never allocate.
 */
class MomentPlayer(ring: SourceRingBuffer) {
    private var ring = ring

    /** Rate of the song frames in [ring]; 0 until known. */
    private var rate = 0

    private val _state = MutableStateFlow<LoopState?>(null)
    val state: StateFlow<LoopState?> = _state.asStateFlow()

    /** Song frame of the next decoded frame; -1 until the first audio after a reset. */
    private var decoderHead = -1L

    /** Song frame of the next frame handed on; -1 until the first audio after a reset. */
    private var outputHead = -1L

    /** Where the song ends for a loop (the hand-over to a crossfade counts as the end); 0 = unknown. */
    private var songEndFrame = 0L

    /** Output frame, within the last [process] or [render], where the song position jumped; -1 = none. */
    private var lastJump = -1

    /** The output head was moved between calls: the next call's audio starts at a new place. */
    private var jumpBeforeNext = false

    private var looping = false
    private var loopStart = 0L
    private var loopEnd = 0L
    private var repeats = 0
    private var pass = 0
    private var passStates: Array<LoopState> = NoStates

    // Scheduled loops, as primitive arrays so the audio thread walks them without an iterator.
    private var schedAtMs = LongArray(0)
    private var schedLengthMs = LongArray(0)
    private var schedRepeats = IntArray(0)
    private var schedFired = BooleanArray(0)
    private var schedStates: Array<Array<LoopState>> = emptyArray()

    /**
     * Gets ready for a new PCM pipeline at [sampleRate]: a ring of [RingSeconds] at that rate
     * (made anew only when the rate changed), emptied, and no loop. Scheduled loops stay.
     */
    @Synchronized
    fun prepareFor(sampleRate: Int) {
        require(sampleRate > 0) { "sampleRate must be positive" }
        val wanted = RingSeconds * sampleRate
        if (ring.capacityFrames != wanted) ring = SourceRingBuffer(wanted)
        rate = sampleRate
        resetLocked()
    }

    /**
     * Plays `[startSongMs, startSongMs + lengthMs)` [repeats] times in all. If the output already
     * went past the end of that stretch, what was played counts as pass 1 and pass 2 starts with
     * the very next frame. A start that is no longer in the ring moves to the oldest frame kept.
     * A stretch past the song end is cut at the end. Repeats under 2, or a stretch (after that
     * cut) shorter than [MinLoopMs], is no loop.
     */
    @Synchronized
    fun trigger(startSongMs: Long, lengthMs: Long, repeats: Int, sampleRate: Int) {
        if (sampleRate <= 0 || repeats < 2 || lengthMs < MinLoopMs) {
            clearLoop()
            return
        }
        rate = sampleRate
        arm(msToFrames(startSongMs), msToFrames(lengthMs), repeats, null)
        jumpBeforeNext = jumpBeforeNext || lastArmJumped
    }

    /**
     * New length and repeats for the running loop, from the same start. The pass under way becomes
     * pass 1. Repeats under 2 ends the loop; a length under [MinLoopMs] is ignored.
     */
    @Synchronized
    fun rearm(lengthMs: Long, repeats: Int) {
        if (!looping || lengthMs < MinLoopMs) return
        if (repeats < 2) {
            clearLoop()
            return
        }
        arm(loopStart, msToFrames(lengthMs), repeats, null)
        jumpBeforeNext = jumpBeforeNext || lastArmJumped
    }

    /** No further passes; the audio carries on from where it is (ring, then decoder) with no jump. */
    @Synchronized
    fun stop() {
        if (looping) endLoop() else clearLoop()
    }

    /** Drops the loop at once: the next audio is the decoder's, wherever the output was (seek, skip, transition). */
    @Synchronized
    fun cancel() {
        clearLoop()
        if (outputHead >= 0L && outputHead < decoderHead) {
            outputHead = decoderHead
            jumpBeforeNext = true
        }
    }

    /** A seek: no loop, nothing kept. The next [process] starts afresh wherever the decoder now is. */
    @Synchronized
    fun reset() = resetLocked()

    /** Another song took over: as [reset], and the old song's scheduled loops are dropped. */
    @Synchronized
    fun trackChanged() {
        resetLocked()
        setScheduleLocked(emptyList())
    }

    /**
     * Loops that start by themselves when the decoder reaches each [Moment.Loop.atMs], once each
     * (again after a seek back before it). Only loops with [Moment.Loop.lengthMs] are used: beats
     * are resolved to ms by the caller. Replaces any earlier schedule.
     */
    @Synchronized
    fun schedule(loops: List<Moment.Loop>) = setScheduleLocked(loops)

    /** The song's end in frames (0 = unknown). A first pass still being decoded is cut there. */
    @Synchronized
    fun setSongEnd(frame: Long) {
        songEndFrame = frame
        if (!looping || frame <= 0L || loopEnd <= frame || decoderHead >= loopEnd) return
        val end = maxOf(frame, decoderHead, outputHead)
        if (end - loopStart < minLoopFrames()) {
            clearLoop()
            return
        }
        loopEnd = end
        // Rare (once per loop at most): the reported length changes.
        passStates = buildStates(loopStart, loopEnd - loopStart, repeats)
        publish()
        if (outputHead >= loopEnd) passEnded(-1)
    }

    /**
     * The decoder ran out before the end of the stretch (a song shorter than it said): the
     * stretch ends here. Returns true when the output now comes from the ring.
     */
    @Synchronized
    fun songEnded(): Boolean {
        if (!looping || decoderHead < 0L || loopEnd <= decoderHead) return holdsDecoderLocked()
        if (decoderHead - loopStart < minLoopFrames()) {
            clearLoop()
            return holdsDecoderLocked()
        }
        loopEnd = decoderHead
        passStates = buildStates(loopStart, loopEnd - loopStart, repeats)
        publish()
        if (outputHead >= loopEnd) passEnded(-1)
        return holdsDecoderLocked()
    }

    /** True while the output comes from the ring: don't pull the decoder, call [render]. */
    @Synchronized
    fun holdsDecoder(): Boolean = holdsDecoderLocked()

    /** How many frames the decoder may give next: never past the end of a stretch still to be repeated. */
    @Synchronized
    fun decoderFramesWanted(maxFrames: Int): Int {
        if (looping && decoderHead >= 0L && loopEnd > decoderHead) {
            return minOf(maxFrames.toLong(), loopEnd - decoderHead).toInt()
        }
        return maxFrames
    }

    /**
     * Takes [frames] decoded frames from [samples], the first being song frame [songFrame], and
     * leaves in [samples] the audio to play: the same frames, except that from where a pass ends
     * the rest of the chunk is the next pass (replaced in place). A [songFrame] that does not
     * follow the previous chunk (a seek) drops the loop and what the ring held.
     */
    @Synchronized
    fun process(samples: FloatArray, frames: Int, songFrame: Long, sampleRate: Int) {
        beginCall()
        if (frames <= 0) return
        rate = sampleRate
        // Codec timestamps use whole microseconds; converting them back can land one frame
        // either side of the continuous PCM. Keep sample counts exact. Explicit seeks reset first.
        val firstFrame = if (decoderHead >= 0L && kotlin.math.abs(songFrame - decoderHead) <= 1L)
            decoderHead else songFrame
        if (decoderHead < 0L || firstFrame != decoderHead) {
            if (decoderHead >= 0L) {
                clearLoop()
                ring.clear()
            }
            outputHead = firstFrame
            rearmSchedule(firstFrame)
        }
        ring.write(samples, frames, firstFrame)
        decoderHead = firstFrame + frames
        if (!looping) fireSchedule(firstFrame, decoderHead)

        var i = 0
        if (outputHead == firstFrame) {
            // The decoder's own frames go through untouched up to the end of the stretch.
            val run = if (looping && loopEnd > outputHead) minOf(frames.toLong(), loopEnd - outputHead).toInt() else frames
            outputHead += run
            i = run
            if (looping && outputHead >= loopEnd) passEnded(i)
        }
        while (i < frames) {
            val n = readRing(samples, i, frames - i)
            if (n <= 0) break
            i += n
        }
    }

    /** While [holdsDecoder]: fills [dest] with up to [frames] frames from the ring; returns how many. */
    @Synchronized
    fun render(dest: FloatArray, frames: Int): Int {
        beginCall()
        var i = 0
        while (i < frames) {
            val n = readRing(dest, i, frames - i)
            if (n <= 0) break
            i += n
        }
        return i
    }

    /** Song frame of the next frame to be played; -1 when unknown (after a reset, before audio). */
    @Synchronized
    fun outputSongFrame(): Long = outputHead

    /** Frame within the last [process] or [render] where playback jumped to another song position; -1 = none. */
    @Synchronized
    fun lastJumpOffset(): Int = lastJump

    // ---- Internals: all called with the lock held ----------------------------------------------

    private var lastArmJumped = false

    private fun holdsDecoderLocked() = decoderHead >= 0L && outputHead >= 0L && outputHead < decoderHead

    private fun beginCall() {
        lastJump = if (jumpBeforeNext) 0 else -1
        jumpBeforeNext = false
    }

    private fun markJump(atOffset: Int) {
        if (atOffset >= 0) lastJump = atOffset else jumpBeforeNext = true
    }

    /** Sets up a loop over `[start, start + length)` frames; [states] are reused when they still fit. */
    private fun arm(start: Long, length: Long, repeats: Int, states: Array<LoopState>?) {
        lastArmJumped = false
        var s = start.coerceAtLeast(0L)
        // Room in the ring for the stretch plus what is decoded past it.
        var len = minOf(length, (ring.capacityFrames - ring.capacityFrames / 8).toLong())
        if (decoderHead >= 0L) {
            val oldest = ring.oldestSongFrameOr(outputHead.coerceAtLeast(0L))
            if (s < oldest) s = oldest
        }
        if (songEndFrame > 0L && s + len > songEndFrame) len = songEndFrame - s
        if (len <= 0L || len < minLoopFrames()) {
            clearLoop()
            return
        }
        looping = true
        loopStart = s
        loopEnd = s + len
        this.repeats = repeats
        passStates = if (states != null && states.size == repeats &&
            states[0].startSongMs == framesToMs(s) && states[0].lengthMs == framesToMs(len)
        ) states else buildStates(s, len, repeats)
        if (outputHead >= 0L && outputHead >= loopEnd) {
            // The stretch has already gone out once: that was pass 1, pass 2 is next.
            pass = 2
            outputHead = loopStart
            lastArmJumped = true
        } else {
            pass = 1
        }
        publish()
    }

    /** The output head reached the end of the stretch, [atOffset] frames into this call (-1: between calls). */
    private fun passEnded(atOffset: Int) {
        if (pass >= repeats) {
            // Last pass done: the song goes on from the end of the stretch.
            endLoop()
            return
        }
        val oldest = ring.oldestSongFrameOr(loopStart)
        val from = maxOf(loopStart, oldest)
        if (from >= loopEnd) {
            clearLoop()
            return
        }
        pass++
        outputHead = from
        markJump(atOffset)
        publish()
    }

    /** Copies ring audio from the output head into [dest] at [offset], up to the next seam; returns frames copied. */
    private fun readRing(dest: FloatArray, offset: Int, maxFrames: Int): Int {
        if (outputHead < 0L || outputHead >= decoderHead) return 0
        var n = minOf(maxFrames.toLong(), decoderHead - outputHead)
        if (looping && loopEnd > outputHead) n = minOf(n, loopEnd - outputHead)
        val got = ring.read(outputHead, dest, n.toInt(), offset)
        if (got == 0) {
            // Gone from the ring: carry on from the oldest frame still kept, never silence.
            val oldest = ring.oldestSongFrameOr(decoderHead)
            clearLoop()
            if (oldest <= outputHead) {
                outputHead = decoderHead
                return 0
            }
            outputHead = oldest
            markJump(offset)
            return readRing(dest, offset, maxFrames)
        }
        outputHead += got
        if (looping && outputHead >= loopEnd) passEnded(offset + got)
        return got
    }

    private fun publish() {
        _state.value = if (looping && pass >= 1 && pass <= passStates.size) passStates[pass - 1] else null
    }

    private fun clearLoop() {
        looping = false
        pass = 0
        _state.value = null
    }

    /**
     * A loop finished or was stopped, and the song goes on from the output head, through the ring
     * up to the decoder head. Scheduled loops only fire as the decoder reaches them, and never
     * while a loop runs, so a start already decoded ahead of the output would be missed for this
     * play: one decoded during the loop, or one that fired and was then replaced when a loop held
     * from touch-down reached back past it. As after a seek back, the schedule is re-armed from
     * where the song now goes on, and a start already waiting in the ring fires now.
     */
    private fun endLoop() {
        clearLoop()
        if (outputHead < 0L) return
        // Past the output head: a scheduled loop stopped right on its own start stays stopped.
        rearmSchedule(outputHead + 1)
        if (outputHead < decoderHead) fireSchedule(outputHead, decoderHead)
    }

    private fun resetLocked() {
        clearLoop()
        ring.clear()
        decoderHead = -1L
        outputHead = -1L
        lastJump = -1
        jumpBeforeNext = false
    }

    private fun setScheduleLocked(loops: List<Moment.Loop>) {
        val usable = loops.filter { (it.lengthMs ?: 0L) >= MinLoopMs && it.repeats >= 2 && it.atMs >= 0L }
        schedAtMs = LongArray(usable.size) { usable[it].atMs }
        schedLengthMs = LongArray(usable.size) { usable[it].lengthMs!! }
        schedRepeats = IntArray(usable.size) { usable[it].repeats }
        schedFired = BooleanArray(usable.size)
        schedStates = Array(usable.size) { i ->
            val loop = usable[i]
            Array(loop.repeats) { LoopState(loop.atMs, loop.lengthMs!!, loop.repeats, it + 1) }
        }
    }

    /** Arms the first unfired scheduled loop whose start lies in `[from, to)`. */
    private fun fireSchedule(from: Long, to: Long) {
        if (rate <= 0) return
        for (k in schedAtMs.indices) {
            if (schedFired[k]) continue
            val at = msToFrames(schedAtMs[k])
            if (at < from || at >= to) continue
            schedFired[k] = true
            // The output is at or before [at] here, so this is always pass 1: no jump.
            arm(at, msToFrames(schedLengthMs[k]), schedRepeats[k], schedStates[k])
            return
        }
    }

    /** After a jump of the decoder to [from], loops from there on can fire again. */
    private fun rearmSchedule(from: Long) {
        if (rate <= 0) return
        for (k in schedAtMs.indices) {
            if (msToFrames(schedAtMs[k]) >= from) schedFired[k] = false
        }
    }

    private fun buildStates(start: Long, length: Long, repeats: Int): Array<LoopState> {
        val startMs = framesToMs(start)
        val lengthMs = framesToMs(length)
        return Array(repeats) { LoopState(startMs, lengthMs, repeats, it + 1) }
    }

    private fun msToFrames(ms: Long): Long = ms * rate / 1000L
    private fun minLoopFrames(): Long = msToFrames(MinLoopMs)
    private fun framesToMs(frames: Long): Long = (frames * 1000L + rate / 2) / rate

    companion object {
        /** Seconds of source audio the ring keeps: room for an 8 s look-back plus the longest loop. */
        const val RingSeconds = 20

        /**
         * Shortest loop, in ms. [AudibleClock] keeps one pending seam, so a pass has to outlast the
         * AudioTrack's buffer (about 0.1-0.2 s) for the heard position to go back at the right time.
         */
        const val MinLoopMs = 250L
        private val NoStates = emptyArray<LoopState>()
    }
}
