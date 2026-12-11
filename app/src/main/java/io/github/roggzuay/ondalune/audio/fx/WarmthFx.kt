package io.github.roggzuay.ondalune.audio.fx

/** Gentle compensated soft saturation; unity at drive zero is an exact bypass. */
class WarmthFx : StereoFx {
    private var drive = 0f
    override val isNeutral get() = drive == 0f

    @Suppress("UNUSED_PARAMETER")
    fun set(settings: Float?, tempoBpm: Float? = null) { drive = settings?.safeIn(0f, 1f, 0f) ?: 0f }

    override fun process(samples: FloatArray, frames: Int, sampleRate: Int) {
        if (isNeutral) return
        val end = safeFrames(samples, frames, sampleRate) * 2
        val compensation = 1.0 + 0.08 * drive
        val curve = 0.2 * drive
        var i = 0
        while (i < end) {
            val x = samples[i].toDouble()
            samples[i] = (x * compensation / (1.0 + curve * x * x)).toFloat()
            i++
        }
    }

    override fun reset() = Unit
}
