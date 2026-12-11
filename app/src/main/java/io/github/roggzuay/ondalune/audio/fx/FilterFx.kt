package io.github.roggzuay.ondalune.audio.fx

import io.github.roggzuay.ondalune.audio.Biquad
import io.github.roggzuay.ondalune.data.recipe.FilterMode
import io.github.roggzuay.ondalune.data.recipe.FilterSettings

class FilterFx : StereoFx {
    private val filter = Biquad()
    private var settings: FilterSettings? = null
    private var configuredRate = 0
    private var dirty = true
    override val isNeutral get() = settings == null || settings?.mode == FilterMode.OFF

    @Suppress("UNUSED_PARAMETER")
    fun set(settings: FilterSettings?, tempoBpm: Float? = null) {
        val next = settings?.copy(cutoffHz = settings.cutoffHz.safeIn(20f, 20_000f, 1_000f),
            resonance = settings.resonance.safeIn(0.5f, 8f, 0.707f))
        if (next == this.settings) return
        val oldMode = this.settings?.mode
        this.settings = next
        dirty = true
        if (isNeutral || oldMode != next?.mode) reset()
    }

    override fun process(samples: FloatArray, frames: Int, sampleRate: Int) {
        val count = safeFrames(samples, frames, sampleRate)
        if (isNeutral || count == 0) return
        val s = settings ?: return
        if (dirty || configuredRate != sampleRate) {
            if (configuredRate != sampleRate) filter.reset()
            if (s.mode == FilterMode.LOW_PASS) filter.setLowPass(sampleRate, s.cutoffHz, s.resonance)
            else filter.setHighPass(sampleRate, s.cutoffHz, s.resonance)
            configuredRate = sampleRate
            dirty = false
        }
        filter.processStereo(samples, count)
    }

    override fun reset() = filter.reset()
}
