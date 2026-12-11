package io.github.roggzuay.ondalune.audio.fx

import io.github.roggzuay.ondalune.data.recipe.LofiSettings
import kotlin.math.round

class LofiFx : StereoFx {
    private var settings: LofiSettings? = null
    private var remaining = 0
    private var left = 0f
    private var right = 0f
    private var rate = 0
    override val isNeutral get() = settings == null || settings?.mix == 0f

    @Suppress("UNUSED_PARAMETER")
    fun set(settings: LofiSettings?, tempoBpm: Float? = null) {
        val next = settings?.copy(bits = settings.bits.coerceIn(4, 16),
            rateReduction = settings.rateReduction.coerceIn(1, 16), mix = settings.mix.safeIn(0f, 1f, 0f))
        if (next == this.settings) return
        this.settings = next
        reset()
    }

    override fun process(samples: FloatArray, frames: Int, sampleRate: Int) {
        val s = settings ?: return
        val end = safeFrames(samples, frames, sampleRate) * 2
        if (isNeutral || end == 0) return
        if (rate != sampleRate) { reset(); rate = sampleRate }
        val scale = (1 shl (s.bits - 1)).toFloat()
        val dry = 1f - s.mix
        var i = 0
        while (i < end) {
            if (remaining == 0) {
                // Integer codes give exactly 2^bits levels, including one canonical zero.
                left = round(samples[i].coerceIn(-1f, 1f) * scale).coerceIn(-scale, scale - 1f).toInt() / scale
                right = round(samples[i + 1].coerceIn(-1f, 1f) * scale).coerceIn(-scale, scale - 1f).toInt() / scale
                remaining = s.rateReduction
            }
            samples[i] = samples[i] * dry + left * s.mix
            samples[i + 1] = samples[i + 1] * dry + right * s.mix
            remaining--
            i += 2
        }
    }

    override fun reset() { remaining = 0; left = 0f; right = 0f }
}
