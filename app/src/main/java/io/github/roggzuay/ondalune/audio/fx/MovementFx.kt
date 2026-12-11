package io.github.roggzuay.ondalune.audio.fx

import io.github.roggzuay.ondalune.data.recipe.MovementKind
import io.github.roggzuay.ondalune.data.recipe.MovementSettings
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

/** Fractional modulated delay; independent channel memories and offset modulation phases. */
class MovementFx : StereoFx {
    private var settings: MovementSettings? = null
    private var rate = 0
    private var left = FloatArray(0)
    private var right = FloatArray(0)
    private var position = 0
    private var phase = 0.0
    override val isNeutral get() = settings == null || settings?.kind == MovementKind.OFF || settings?.mix == 0f

    @Suppress("UNUSED_PARAMETER")
    fun set(settings: MovementSettings?, tempoBpm: Float? = null) {
        val next = settings?.copy(rateHz = settings.rateHz.safeIn(0.05f, 8f, 1f),
            depth = settings.depth.safeIn(0f, 1f, 0f), mix = settings.mix.safeIn(0f, 1f, 0f),
            feedback = settings.feedback.safeIn(0f, 0.9f, 0f))
        if (next == this.settings) return
        val oldKind = this.settings?.kind
        this.settings = next
        if (isNeutral || oldKind != next?.kind) reset()
    }

    private fun read(buffer: FloatArray, delay: Double): Float {
        var index = position - delay
        if (index < 0) index += buffer.size
        val first = index.toInt()
        val next = if (first + 1 == buffer.size) 0 else first + 1
        return (buffer[first] + (buffer[next] - buffer[first]) * (index - first)).toFloat()
    }

    override fun prepare(sampleRate: Int) {
        if (sampleRate <= 0 || rate == sampleRate) return
        left = FloatArray(maxOf(4, (sampleRate * 0.04).toInt() + 2)); right = FloatArray(left.size)
        rate = sampleRate; reset()
    }

    override fun process(samples: FloatArray, frames: Int, sampleRate: Int) {
        val end = safeFrames(samples, frames, sampleRate) * 2
        if (isNeutral || end == 0) return
        val s = settings ?: return
        if (rate != sampleRate) prepare(sampleRate)
        val chorus = s.kind == MovementKind.CHORUS
        val base = (if (chorus) 0.014 else 0.002) * sampleRate
        val sweep = (if (chorus) 0.008 else 0.0018) * sampleRate * s.depth
        val step = 2 * PI * s.rateHz / sampleRate
        val dry = 1f - s.mix
        val compensation = 1f / sqrt(dry * dry + s.mix * s.mix)
        val feedback = if (chorus) 0f else s.feedback
        var i = 0
        while (i < end) {
            val dl = read(left, (base + sweep * sin(phase)).coerceIn(1.0, left.size - 2.0))
            val dr = read(right, (base + sweep * sin(phase + PI * 0.5)).coerceIn(1.0, right.size - 2.0))
            val l = samples[i]; val r = samples[i + 1]
            left[position] = l + dl * feedback
            right[position] = r + dr * feedback
            samples[i] = (l * dry + dl * s.mix) * compensation
            samples[i + 1] = (r * dry + dr * s.mix) * compensation
            if (++position == left.size) position = 0
            phase += step
            if (phase >= 2 * PI) phase -= 2 * PI
            i += 2
        }
    }

    override fun reset() { left.fill(0f); right.fill(0f); position = 0; phase = 0.0 }
}
