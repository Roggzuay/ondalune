package io.github.roggzuay.ondalune.audio.fx

class WidthFx : StereoFx {
    private var width = 1f
    override val isNeutral get() = width == 1f

    @Suppress("UNUSED_PARAMETER")
    fun set(settings: Float?, tempoBpm: Float? = null) { width = settings?.safeIn(0f, 2f, 1f) ?: 1f }

    override fun process(samples: FloatArray, frames: Int, sampleRate: Int) {
        if (isNeutral) return
        val end = safeFrames(samples, frames, sampleRate) * 2
        var i = 0
        while (i < end) {
            val mid = (samples[i] + samples[i + 1]) * 0.5f
            val side = (samples[i] - samples[i + 1]) * (0.5f * width)
            samples[i] = mid + side
            samples[i + 1] = mid - side
            i += 2
        }
    }

    override fun reset() = Unit
}
