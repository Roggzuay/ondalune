package io.github.roggzuay.ondalune.audio.fx

/** Audio-thread-owned, in-place interleaved stereo stage. Reset keeps the configured sound. */
interface StereoFx {
    val isNeutral: Boolean
    fun process(samples: FloatArray, frames: Int, sampleRate: Int)
    fun reset()

    /**
     * Sizes any buffers for [sampleRate] ahead of time, off the per-chunk path, so [process] at
     * that rate never allocates. Called when the rate is known, before the audio thread runs.
     */
    fun prepare(sampleRate: Int) = Unit
}

internal fun safeFrames(samples: FloatArray, frames: Int, sampleRate: Int): Int =
    if (sampleRate <= 0) 0 else frames.coerceIn(0, samples.size / 2)

internal fun Float.safeIn(min: Float, max: Float, fallback: Float): Float =
    if (isFinite()) coerceIn(min, max) else fallback
