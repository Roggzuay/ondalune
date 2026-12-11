package io.github.roggzuay.ondalune.audio.fx

import io.github.roggzuay.ondalune.data.recipe.EchoSettings
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt

class EchoFx : StereoFx {
    private var settings: EchoSettings? = null
    private var delaySeconds = 0.0
    private var rate = 0
    private var left = FloatArray(0)
    private var right = FloatArray(0)
    private var position = 0
    private var toneLeft = 0.0
    private var toneRight = 0.0
    override val isNeutral get() = settings == null || settings?.mix == 0f || delaySeconds <= 0.0

    fun set(settings: EchoSettings?, tempoBpm: Float? = null) {
        val next = settings?.copy(feedback = settings.feedback.safeIn(0f, 0.9f, 0f),
            mix = settings.mix.safeIn(0f, 1f, 0f), toneHz = settings.toneHz.safeIn(1_000f, 20_000f, 20_000f))
        val seconds = if (next?.division != null && tempoBpm != null && tempoBpm.isFinite() && tempoBpm > 0f)
            (60.0 * next.division.beats / tempoBpm).coerceIn(0.001, 8.0)
        else next?.timeMs?.takeIf { it.isFinite() && it > 0f }?.let { it.coerceIn(20f, 2_000f) / 1_000.0 } ?: 0.0
        if (next == this.settings && seconds == delaySeconds) return
        val wasNeutral = isNeutral
        val oldPing = this.settings?.pingPong
        this.settings = next
        delaySeconds = seconds
        if (isNeutral || wasNeutral || oldPing != next?.pingPong) reset()
    }

    /** The delay lines for [sampleRate], made only when the rate changes. */
    override fun prepare(sampleRate: Int) {
        if (sampleRate <= 0 || rate == sampleRate) return
        // Eight seconds holds a bar even at the recipe minimum of 30 BPM.
        left = FloatArray(sampleRate * 8 + 2)
        right = FloatArray(left.size)
        rate = sampleRate
        reset()
    }

    override fun process(samples: FloatArray, frames: Int, sampleRate: Int) {
        val end = safeFrames(samples, frames, sampleRate) * 2
        if (isNeutral || end == 0) return
        val s = settings ?: return
        // Normally done by [prepare] before playback; only a rate nobody prepared for lands here.
        if (rate != sampleRate) prepare(sampleRate)
        val delay = (delaySeconds * sampleRate).roundToInt().coerceIn(1, left.size - 1)
        val tone = 1.0 - exp(-2.0 * PI * minOf(s.toneHz.toDouble(), sampleRate * 0.45) / sampleRate)
        val dry = 1f - s.mix
        var i = 0
        while (i < end) {
            var read = position - delay
            if (read < 0) read += left.size
            toneLeft += tone * (left[read] - toneLeft)
            toneRight += tone * (right[read] - toneRight)
            val l = samples[i]
            val r = samples[i + 1]
            left[position] = l + ((if (s.pingPong) toneRight else toneLeft) * s.feedback).toFloat()
            right[position] = r + ((if (s.pingPong) toneLeft else toneRight) * s.feedback).toFloat()
            samples[i] = l * dry + toneLeft.toFloat() * s.mix
            samples[i + 1] = r * dry + toneRight.toFloat() * s.mix
            if (++position == left.size) position = 0
            i += 2
        }
    }

    override fun reset() {
        left.fill(0f); right.fill(0f)
        position = 0; toneLeft = 0.0; toneRight = 0.0
    }
}
