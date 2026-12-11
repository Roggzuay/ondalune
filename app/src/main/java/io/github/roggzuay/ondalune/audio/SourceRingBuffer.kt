package io.github.roggzuay.ondalune.audio

/**
 * Keeps the most recent [capacityFrames] frames of pre-DSP source PCM (interleaved float),
 * each stamped with its position in song time, so a stretch of the song can be replayed
 * gaplessly (Loop).
 *
 * Storage is preallocated; [write] and [read] never allocate, so both are safe to call
 * from the audio engine's PCM loop. Not thread-safe: its owner ([MomentPlayer]) serializes
 * every access under its own lock.
 */
class SourceRingBuffer(
    val capacityFrames: Int,
    private val channels: Int = 2,
) {
    init {
        // Ahead of [data], so a negative size is refused here rather than by the array.
        require(capacityFrames > 0) { "capacityFrames must be positive" }
        require(channels > 0) { "channels must be positive" }
    }

    private val data = FloatArray(capacityFrames * channels)

    /** Physical frame index the next written frame lands on. */
    private var writeIndex = 0

    /** Frames currently retained, at most [capacityFrames]. */
    private var count = 0

    /** Song frame just past the newest retained frame; meaningful only when [count] > 0. */
    private var newestExclusive = 0L

    /**
     * Appends [frames] interleaved frames from [samples], the first being song frame
     * [firstSongFrame]. A write that does not continue where the previous one ended (a seek)
     * discards what was kept. If [frames] exceeds the capacity only the last
     * [capacityFrames] frames are kept.
     */
    fun write(samples: FloatArray, frames: Int, firstSongFrame: Long) {
        if (frames <= 0) return
        if (count > 0 && firstSongFrame != newestExclusive) resetLocked()

        var srcFrame = 0
        var remaining = frames
        if (remaining > capacityFrames) {
            srcFrame = remaining - capacityFrames
            remaining = capacityFrames
        }

        var copied = 0
        while (copied < remaining) {
            val chunk = minOf(remaining - copied, capacityFrames - writeIndex)
            System.arraycopy(
                samples, (srcFrame + copied) * channels,
                data, writeIndex * channels,
                chunk * channels,
            )
            writeIndex = (writeIndex + chunk) % capacityFrames
            copied += chunk
        }

        count = minOf(count + remaining, capacityFrames)
        newestExclusive = firstSongFrame + frames
    }

    /**
     * Copies up to [frames] frames starting at song frame [fromSongFrame] into [dest], from frame
     * [destOffsetFrames] on, and returns how many were copied. Returns 0 if [fromSongFrame] was
     * already overwritten or has not been written yet; a range cut short by the newest edge
     * returns what exists. [dest] must have room for all [frames] frames.
     */
    fun read(fromSongFrame: Long, dest: FloatArray, frames: Int, destOffsetFrames: Int = 0): Int {
        require(destOffsetFrames >= 0 && (destOffsetFrames + maxOf(frames, 0)) * channels <= dest.size) {
            "dest holds ${dest.size / channels} frames, asked for $frames from frame $destOffsetFrames"
        }
        if (count == 0 || frames <= 0) return 0
        val oldest = newestExclusive - count
        if (fromSongFrame < oldest || fromSongFrame >= newestExclusive) return 0

        val available = newestExclusive - fromSongFrame
        val toCopy = minOf(frames.toLong(), available).toInt()

        val oldestIndex = ((writeIndex - count) % capacityFrames + capacityFrames) % capacityFrames
        var readIndex = ((oldestIndex + (fromSongFrame - oldest)) % capacityFrames).toInt()

        var copied = 0
        while (copied < toCopy) {
            val chunk = minOf(toCopy - copied, capacityFrames - readIndex)
            System.arraycopy(
                data, readIndex * channels,
                dest, (destOffsetFrames + copied) * channels,
                chunk * channels,
            )
            readIndex = (readIndex + chunk) % capacityFrames
            copied += chunk
        }
        return toCopy
    }

    /** Song frame of the oldest retained frame, or null when empty. Boxes: not for per-chunk use. */
    fun oldestSongFrame(): Long? = if (count == 0) null else newestExclusive - count

    /** Song frame just past the newest retained frame, or null when empty. Boxes: not for per-chunk use. */
    fun newestSongFrameExclusive(): Long? = if (count == 0) null else newestExclusive

    /** [oldestSongFrame] without boxing: [ifEmpty] when nothing is kept. */
    fun oldestSongFrameOr(ifEmpty: Long): Long = if (count == 0) ifEmpty else newestExclusive - count

    /** [newestSongFrameExclusive] without boxing: [ifEmpty] when nothing is kept. */
    fun newestSongFrameExclusiveOr(ifEmpty: Long): Long = if (count == 0) ifEmpty else newestExclusive

    fun clear() = resetLocked()

    private fun resetLocked() {
        writeIndex = 0
        count = 0
        newestExclusive = 0L
    }
}
