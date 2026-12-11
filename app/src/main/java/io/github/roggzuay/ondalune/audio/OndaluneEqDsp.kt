package io.github.roggzuay.ondalune.audio

import kotlin.math.max
import kotlin.math.pow

/**
 * The equalizer: five bands, plus a bass and a treble shelf for the quick knobs.
 *
 * Each of the five bands is a bell centred where the sliders on screen say it is ([CentresHz]),
 * so every slider moves its own part of the spectrum. The shelves sit under and over them.
 *
 * Boosting makes the music louder, and a loud master clips. So the whole chain is turned down by
 * the height of the tallest point of the combined curve first (the pre-gain): a single band at +6
 * dB nets 0 dB at its own centre and the rest of the music drops by 6 dB, instead of the peaks
 * running into the ceiling. Overlapping boosts (bass shelf plus the 60 Hz band) stack up, so the
 * pre-gain is measured on the sum of everything, not read off the biggest slider. Cuts alone need
 * no pre-gain. The measuring happens in [set], off the audio thread; when the pre-gain changes it
 * glides over one buffer instead of jumping, so dragging a slider does not click.
 *
 * Flat is genuinely off: when every setting is 0 dB, [process] returns without touching a sample.
 * Bands at 0 dB are skipped individually, and coefficients are recomputed only when a setting or
 * the sample rate changes, never per buffer.
 *
 * [set] may be called from any thread. [process] is for the audio thread.
 */
class OndaluneEqDsp {

    /** One snapshot of what the listener asked for, already clamped. Replaced whole, never edited. */
    private class Settings(
        val bands: FloatArray,
        val bassDb: Float,
        val trebleDb: Float,
        /** Turn-down, in dB (zero or negative), that keeps the tallest point of the curve at 0 dB. */
        val preGainDb: Float,
    ) {
        /** Chain order: bass shelf, the five bands, treble shelf. */
        fun dbAt(slot: Int): Float = when (slot) {
            BassSlot -> bassDb
            TrebleSlot -> trebleDb
            else -> bands[slot - 1]
        }

        val flat: Boolean = (0 until Slots).all { dbAt(it) == 0f }
    }

    @Volatile
    private var settings = Settings(FloatArray(Bands), 0f, 0f, 0f)

    private val chain = Array(Slots) { Biquad() }
    private val enabled = BooleanArray(Slots)
    private var appliedSettings: Settings? = null
    private var appliedRate = 0

    /** The gain the last buffer ended on, and the gain the current settings want. */
    private var preGain = 1f
    private var targetPreGain = 1f
    private var hasProcessedAudio = false

    /** True when at least one setting is away from 0 dB, so [process] would change the sound. */
    val isActive: Boolean
        get() = !settings.flat

    /**
     * Sets every band in dB, in the order of [CentresHz]. Anything beyond five is ignored and
     * anything missing counts as 0 dB. Every value is held to plus or minus [MaxDb].
     */
    fun set(bandsDb: List<Float>, bassDb: Float = 0f, trebleDb: Float = 0f) {
        val bands = FloatArray(Bands) { clamp(bandsDb.getOrElse(it) { 0f }) }
        val bass = clamp(bassDb)
        val treble = clamp(trebleDb)
        val bare = Settings(bands, bass, treble, 0f)
        // The tallest point of the whole curve, found here so the audio thread never has to.
        settings = if (bare.flat) bare else Settings(bands, bass, treble, -max(0f, peakDb(bare)))
    }

    /** Filters [frames] interleaved stereo frames in place. Does nothing at all when flat. */
    fun process(samples: FloatArray, frames: Int, sampleRate: Int) {
        // A rate that is not a rate (a stream that has not reported one yet) is not worth a crash.
        if (sampleRate <= 0) return
        val s = settings
        if (s.flat) {
            // Remember that the memory is stale, so coming back from flat starts clean and
            // unattenuated.
            appliedSettings = null
            preGain = 1f
            if (frames > 0) hasProcessedAudio = true
            return
        }
        if (frames <= 0) return
        if (s !== appliedSettings || sampleRate != appliedRate) retune(s, sampleRate)
        // The first buffer has no preceding audio to glide from. Apply its headroom before
        // filtering; fading down from unity here would let the opening samples overload.
        if (!hasProcessedAudio) preGain = targetPreGain
        hasProcessedAudio = true

        val from = preGain
        val to = targetPreGain
        if (from != to) {
            // Glide from the old gain to the new one across this buffer, so a slider drag is a
            // smooth swell and not a click.
            val step = (to - from) / frames
            for (f in 0 until frames) {
                val g = from + step * (f + 1)
                samples[f * 2] *= g
                samples[f * 2 + 1] *= g
            }
            preGain = to
        } else if (to != 1f) {
            val end = frames * 2
            for (i in 0 until end) samples[i] *= to
        }
        for (slot in 0 until Slots) {
            if (enabled[slot]) chain[slot].processStereo(samples, frames)
        }
    }

    /** Forgets the sound that was running through the filters, for a new song or a seek. */
    fun reset() {
        for (filter in chain) filter.reset()
        hasProcessedAudio = false
    }

    /**
     * What the equalizer does to [hz], in dB, pre-gain included: the same number a sine at that
     * frequency would measure on the way out. Safe to call from the screen.
     */
    fun responseDbAt(hz: Float, sampleRate: Int = 48_000): Float {
        val s = settings
        if (s.flat || sampleRate <= 0) return 0f
        // A private set of filters, so this never disturbs the ones playing music.
        val scratch = Array(Slots) { Biquad() }
        tuneAll(scratch, s, sampleRate)
        return s.preGainDb + curveDbAt(scratch, s, hz, sampleRate)
    }

    /** Tallest point of the curve (before any pre-gain), sampled across the audible range. */
    private fun peakDb(s: Settings): Float {
        val scratch = Array(Slots) { Biquad() }
        tuneAll(scratch, s, PeakRate)
        var peak = Float.NEGATIVE_INFINITY
        for (n in 0 until PeakGridPoints) {
            val hz = PeakLowHz * (PeakHighHz / PeakLowHz).pow(n / (PeakGridPoints - 1f))
            peak = max(peak, curveDbAt(scratch, s, hz, PeakRate))
        }
        // The grid can step over a narrow top, so the band centres are checked on their own.
        for (hz in CentresHz) peak = max(peak, curveDbAt(scratch, s, hz, PeakRate))
        return peak
    }

    private fun tuneAll(filters: Array<Biquad>, s: Settings, sampleRate: Int) {
        for (slot in 0 until Slots) if (s.dbAt(slot) != 0f) tune(filters[slot], slot, s, sampleRate)
    }

    /** The combined curve at [hz] in dB, pre-gain not included. */
    private fun curveDbAt(filters: Array<Biquad>, s: Settings, hz: Float, sampleRate: Int): Float {
        var total = 0f
        for (slot in 0 until Slots) {
            if (s.dbAt(slot) != 0f) total += filters[slot].magnitudeDbAt(hz, sampleRate)
        }
        return total
    }

    private fun retune(s: Settings, sampleRate: Int) {
        val freshStart = appliedSettings == null || sampleRate != appliedRate
        for (slot in 0 until Slots) {
            val on = s.dbAt(slot) != 0f
            if (on) {
                tune(chain[slot], slot, s, sampleRate)
                // A filter that was asleep holds an old tail; wake it from silence.
                if (freshStart || !enabled[slot]) chain[slot].reset()
            }
            enabled[slot] = on
        }
        targetPreGain = 10f.pow(s.preGainDb / 20f)
        appliedSettings = s
        appliedRate = sampleRate
    }

    private fun tune(filter: Biquad, slot: Int, s: Settings, sampleRate: Int) {
        val db = s.dbAt(slot)
        when (slot) {
            BassSlot -> filter.setLowShelf(sampleRate, BassShelfHz, db)
            TrebleSlot -> filter.setHighShelf(sampleRate, TrebleShelfHz, db)
            else -> filter.setPeaking(sampleRate, CentresHz[slot - 1], BandQ, db)
        }
    }

    private fun clamp(db: Float): Float = if (db.isNaN()) 0f else db.coerceIn(-MaxDb, MaxDb)

    companion object {
        /** Where the five sliders sit, low to high. */
        val CentresHz = floatArrayOf(60f, 230f, 910f, 3600f, 14000f)

        /** How wide each bell is. About an octave and a bit: wide enough to blend, narrow enough to be its own band. */
        const val BandQ = 1.1f
        const val BassShelfHz = 100f
        const val TrebleShelfHz = 10_000f

        /** The most any one setting can boost or cut, in dB. */
        const val MaxDb = 12f

        /** The curve is measured at CD-ish rate; the shape barely moves with the sample rate. */
        private const val PeakRate = 48_000
        private const val PeakGridPoints = 64
        private const val PeakLowHz = 20f
        private const val PeakHighHz = 20_000f

        private const val Bands = 5
        private const val Slots = Bands + 2
        private const val BassSlot = 0
        private const val TrebleSlot = Slots - 1
    }
}
