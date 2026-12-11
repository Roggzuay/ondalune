package io.github.roggzuay.ondalune.audio.fx

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow

/** Stereo-linked feedforward compression, with a fast guard against initial transient overshoot. */
class PunchFx : StereoFx {
    private var amount = 0f
    private var threshold = 1.0
    private var exponent = 0.0
    private var makeup = 1.0
    private var envelope = 0.0
    private var rate = 0
    override val isNeutral get() = amount == 0f

    @Suppress("UNUSED_PARAMETER")
    fun set(settings: Float?, tempoBpm: Float? = null) {
        amount = settings?.safeIn(0f, 1f, 0f) ?: 0f
        val thresholdDb = -24.0 * amount
        threshold = 10.0.pow(thresholdDb / 20.0)
        exponent = 1.0 - 1.0 / (1.0 + 5.0 * amount)
        makeup = 10.0.pow(-thresholdDb * exponent * 0.5 / 20.0)
        if (isNeutral) reset()
    }

    override fun process(samples: FloatArray, frames: Int, sampleRate: Int) {
        val end = safeFrames(samples, frames, sampleRate) * 2
        if (isNeutral || end == 0) return
        if (rate != sampleRate) { reset(); rate = sampleRate }
        val attack = exp(-1.0 / (sampleRate * 0.010))
        val release = exp(-1.0 / (sampleRate * 0.120))
        var i = 0
        while (i < end) {
            val l = samples[i]; val r = samples[i + 1]
            val peak = maxOf(abs(l.toDouble()), abs(r.toDouble()))
            val coefficient = if (peak > envelope) attack else release
            envelope = coefficient * envelope + (1.0 - coefficient) * peak
            // Instantaneous peaks also see the curve, so the first hit cannot bypass compression.
            val detector = maxOf(envelope, peak)
            val gain = if (detector > threshold) (threshold / detector).pow(exponent) * makeup else makeup
            samples[i] = (l * gain).toFloat()
            samples[i + 1] = (r * gain).toFloat()
            i += 2
        }
    }

    override fun reset() { envelope = 0.0 }
}
