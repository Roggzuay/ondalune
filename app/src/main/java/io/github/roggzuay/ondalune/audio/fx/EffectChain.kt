package io.github.roggzuay.ondalune.audio.fx

import io.github.roggzuay.ondalune.audio.OndaluneEqDsp
import io.github.roggzuay.ondalune.data.recipe.*

/** Render-thread stages; immutable requests may be published from the UI thread. */
class EffectChain {
    private data class Settings(val sound: RecipeSound, val eq: RecipeEq?, val bpm: Float?)
    @Volatile private var requested = Settings(RecipeSound(), null, null)
    private var applied: Settings? = null
    private val eq = OndaluneEqDsp()
    private val filter = Transition(::FilterFx, { fx, s: FilterSettings?, bpm -> fx.set(s, bpm) }) { it?.mode }
    private val warmth = Transition(::WarmthFx, { fx, s: Float?, bpm -> fx.set(s, bpm) }) { it != null && it > 0f }
    private val lofi = Transition(::LofiFx, { fx, s: LofiSettings?, bpm -> fx.set(s, bpm) }) {
        it?.takeIf { s -> s.mix > 0f }?.let { s -> s.bits to s.rateReduction }
    }
    private val punch = Transition(::PunchFx, { fx, s: Float?, bpm -> fx.set(s, bpm) }) { it != null && it > 0f }
    private val movement = Transition(::MovementFx, { fx, s: MovementSettings?, bpm -> fx.set(s, bpm) }) { it?.kind }
    private val echo = Transition(::EchoFx, { fx, s: EchoSettings?, bpm -> fx.set(s, bpm) }) {
        it?.takeIf { s -> s.mix > 0f }?.let { s -> s.pingPong to s.division }
    }
    private val width = Transition(::WidthFx, { fx, s: Float?, bpm -> fx.set(s, bpm) }) { it != null && it != 1f }
    private val pan = Transition(::AutoPanFx, { fx, s: AutoPanSettings?, bpm -> fx.set(s, bpm) }) { it != null && it.depth > 0f }
    private val stages = listOf(filter, warmth, lofi, punch, movement, echo, width, pan)

    fun apply(sound: RecipeSound, listenerEq: RecipeEq?, tempoBpm: Float?) {
        val next = Settings(sound, sound.eq ?: listenerEq, tempoBpm?.takeIf { it.isFinite() && it > 0f })
        if (next != requested) requested = next
    }

    private fun synchronize() {
        val next = requested
        if (next == applied) return
        val s = next.sound
        filter.set(s.filter, next.bpm)
        warmth.set(s.warmth, next.bpm)
        lofi.set(s.lofi, next.bpm)
        punch.set(s.punch, next.bpm)
        movement.set(s.movement, next.bpm)
        echo.set(s.echo, next.bpm)
        width.set(s.width, next.bpm)
        pan.set(s.pan8d, next.bpm)
        val curve = next.eq
        if (applied == null || curve != applied?.eq) {
            eq.set(curve?.bandsDb ?: List(5) { 0f }, curve?.bassDb ?: 0f, curve?.trebleDb ?: 0f)
        }
        applied = next
    }

    fun processPre(samples: FloatArray, frames: Int, sampleRate: Int) {
        if (sampleRate <= 0 || frames <= 0) return
        synchronize()
        filter.process(samples, frames, sampleRate)
        eq.process(samples, frames, sampleRate)
        warmth.process(samples, frames, sampleRate)
        lofi.process(samples, frames, sampleRate)
        punch.process(samples, frames, sampleRate)
        movement.process(samples, frames, sampleRate)
        echo.process(samples, frames, sampleRate)
    }

    fun processPost(samples: FloatArray, frames: Int, sampleRate: Int) {
        if (sampleRate <= 0 || frames <= 0) return
        synchronize()
        width.process(samples, frames, sampleRate)
        pan.process(samples, frames, sampleRate)
    }

    /** Sizes every stage's buffers for [sampleRate]; call when the PCM path starts, not per chunk. */
    fun prepare(sampleRate: Int) {
        if (sampleRate <= 0) return
        stages.forEach { it.prepare(sampleRate) }
    }

    fun reset() {
        stages.forEach { it.reset() }
        eq.reset()
        // A stage reset drops a change still queued behind a running blend. Forgetting what was
        // applied makes the next chunk hand every stage the requested sound again, so that change
        // still lands instead of waiting for the next time something moves.
        applied = null
    }
}

/**
 * A stepped change blends both real outputs for 20 ms, including an effect turning off.
 *
 * The stage owns exactly two instances and swaps them: the one going out keeps playing through the
 * blend, and the next step takes it back after a [StereoFx.reset]. Making a new instance per step
 * allocated on the PCM thread for every tap (Echo's delay lines are 3 MB at 48 kHz, 12 MB at
 * 192 kHz); both are sized once by [prepare] instead.
 */
private class Transition<S, F : StereoFx>(
    create: () -> F,
    private val configure: (F, S?, Float?) -> Unit,
    private val stepKey: (S?) -> Any?
) : StereoFx {
    private data class Request<S>(val value: S?, val bpm: Float?)
    private val first = create()
    private val second = create()
    /** Which instance is in use; the other is the one going out while [fading], idle otherwise. */
    private var firstIsCurrent = true
    private var fading = false
    private val current get() = if (firstIsCurrent) first else second
    private val outgoing get() = if (firstIsCurrent) second else first
    private var settings: Request<S>? = null
    private var queued: Request<S>? = null
    private var progress = 0
    private var fadeFrames = 0
    private var scratch = FloatArray(0)
    override val isNeutral get() = !fading && current.isNeutral

    fun set(value: S?, bpm: Float?) {
        val next = Request(value, bpm)
        if (next == settings) {
            queued = null
            return
        }
        if (settings != null && stepKey(value) != stepKey(settings?.value)) {
            if (fading) {
                queued = next
                return
            }
            firstIsCurrent = !firstIsCurrent
            // The instance coming in last played an older sound: it starts again from silence.
            current.reset()
            fading = true
            progress = 0
            fadeFrames = 0
        }
        queued = null
        configure(current, value, bpm)
        settings = next
    }

    override fun prepare(sampleRate: Int) {
        first.prepare(sampleRate)
        second.prepare(sampleRate)
    }

    override fun process(samples: FloatArray, frames: Int, sampleRate: Int) {
        val count = safeFrames(samples, frames, sampleRate)
        if (count == 0) return
        if (!fading) queued?.let { queued = null; set(it.value, it.bpm) }
        if (!fading) {
            current.process(samples, count, sampleRate)
            return
        }
        val outgoing = outgoing
        if (fadeFrames == 0) fadeFrames = (sampleRate / 50).coerceAtLeast(1)
        if (scratch.size < count * 2) scratch = FloatArray(count * 2)
        samples.copyInto(scratch, endIndex = count * 2)
        outgoing.process(scratch, count, sampleRate)
        current.process(samples, count, sampleRate)
        for (f in 0 until count) {
            val mix = (progress.toFloat() / fadeFrames).coerceIn(0f, 1f)
            val i = f * 2
            samples[i] = scratch[i] + (samples[i] - scratch[i]) * mix
            samples[i + 1] = scratch[i + 1] + (samples[i + 1] - scratch[i + 1]) * mix
            if (progress < fadeFrames) progress++
        }
        if (progress >= fadeFrames) fading = false
    }

    override fun reset() {
        current.reset()
        fading = false
        queued = null
        progress = 0
        fadeFrames = 0
    }
}
