package io.github.roggzuay.ondalune.audio.fx

import io.github.roggzuay.ondalune.data.recipe.AutoPanSettings
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

class AutoPanFx : StereoFx {
    private var period = 2f
    private var depth = 0f
    private var phase = 0.0
    override val isNeutral get() = depth == 0f

    @Suppress("UNUSED_PARAMETER")
    fun set(settings: AutoPanSettings?, tempoBpm: Float? = null) {
        period = settings?.periodSec?.safeIn(2f, 30f, 2f) ?: 2f
        depth = settings?.depth?.safeIn(0f, 1f, 0f) ?: 0f
        if (isNeutral) reset()
    }

    override fun process(samples: FloatArray, frames: Int, sampleRate: Int) {
        if (isNeutral) return
        val end = safeFrames(samples, frames, sampleRate) * 2
        if (end == 0) return
        val step = 2 * PI / (sampleRate * period.toDouble())
        var i = 0
        while (i < end) {
            val pan = sin(phase) * depth
            samples[i] *= sqrt(1.0 - pan).toFloat()
            samples[i + 1] *= sqrt(1.0 + pan).toFloat()
            phase += step
            if (phase >= 2 * PI) phase -= 2 * PI
            i += 2
        }
    }

    override fun reset() { phase = 0.0 }
}
