package io.github.roggzuay.ondalune.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * One second-order filter section, the building block of the equalizer.
 *
 * The coefficients are the standard "audio EQ cookbook" ones (Robert Bristow-Johnson), so a
 * peaking band, a shelf or a roll-off all come out of the same five-number recipe. The maths runs
 * in Double because a low band (60 Hz at 48 kHz) puts its poles very close to the unit circle, and
 * Float state there turns into audible noise and drifting gain. The audio itself stays Float.
 *
 * Left and right keep their own memory, so one instance filters a whole stereo stream. It is not
 * thread safe: tune it and run it from the same thread (the audio thread), or give each thread its
 * own copy, which is what [OndaluneEqDsp.responseDbAt] does.
 *
 * Until a setter is called it passes the signal through untouched.
 */
class Biquad {

    // Coefficients, already divided by a0.
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0

    // Transposed direct form II memory, one pair per channel.
    private var l1 = 0.0
    private var l2 = 0.0
    private var r1 = 0.0
    private var r2 = 0.0

    /** A bell at [hz], [gainDb] tall (or deep) and [q] wide. 0 dB is a flat line. */
    fun setPeaking(sampleRate: Int, hz: Float, q: Float, gainDb: Float) {
        val w = omega(sampleRate, hz)
        val cosW = cos(w)
        val alpha = sin(w) / (2.0 * q)
        val a = 10.0.pow(gainDb / 40.0)
        set(
            1.0 + alpha * a, -2.0 * cosW, 1.0 - alpha * a,
            1.0 + alpha / a, -2.0 * cosW, 1.0 - alpha / a,
        )
    }

    /** Lifts or cuts everything below [hz], with the gentlest steady slope (shelf slope 1). */
    fun setLowShelf(sampleRate: Int, hz: Float, gainDb: Float) {
        val w = omega(sampleRate, hz)
        val cosW = cos(w)
        val a = 10.0.pow(gainDb / 40.0)
        val twoRootAAlpha = 2.0 * sqrt(a) * shelfAlpha(w)
        set(
            a * ((a + 1.0) - (a - 1.0) * cosW + twoRootAAlpha),
            2.0 * a * ((a - 1.0) - (a + 1.0) * cosW),
            a * ((a + 1.0) - (a - 1.0) * cosW - twoRootAAlpha),
            (a + 1.0) + (a - 1.0) * cosW + twoRootAAlpha,
            -2.0 * ((a - 1.0) + (a + 1.0) * cosW),
            (a + 1.0) + (a - 1.0) * cosW - twoRootAAlpha,
        )
    }

    /** Lifts or cuts everything above [hz], with the gentlest steady slope (shelf slope 1). */
    fun setHighShelf(sampleRate: Int, hz: Float, gainDb: Float) {
        val w = omega(sampleRate, hz)
        val cosW = cos(w)
        val a = 10.0.pow(gainDb / 40.0)
        val twoRootAAlpha = 2.0 * sqrt(a) * shelfAlpha(w)
        set(
            a * ((a + 1.0) + (a - 1.0) * cosW + twoRootAAlpha),
            -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW),
            a * ((a + 1.0) + (a - 1.0) * cosW - twoRootAAlpha),
            (a + 1.0) - (a - 1.0) * cosW + twoRootAAlpha,
            2.0 * ((a - 1.0) - (a + 1.0) * cosW),
            (a + 1.0) - (a - 1.0) * cosW - twoRootAAlpha,
        )
    }

    /** Lets everything below [hz] through and rolls off the rest. */
    fun setLowPass(sampleRate: Int, hz: Float, q: Float) {
        val w = omega(sampleRate, hz)
        val cosW = cos(w)
        val alpha = sin(w) / (2.0 * q)
        set(
            (1.0 - cosW) / 2.0, 1.0 - cosW, (1.0 - cosW) / 2.0,
            1.0 + alpha, -2.0 * cosW, 1.0 - alpha,
        )
    }

    /** Lets everything above [hz] through and rolls off the rest. */
    fun setHighPass(sampleRate: Int, hz: Float, q: Float) {
        val w = omega(sampleRate, hz)
        val cosW = cos(w)
        val alpha = sin(w) / (2.0 * q)
        set(
            (1.0 + cosW) / 2.0, -(1.0 + cosW), (1.0 + cosW) / 2.0,
            1.0 + alpha, -2.0 * cosW, 1.0 - alpha,
        )
    }

    /** Filters [frames] interleaved stereo frames (L, R, L, R...) in place. */
    fun processStereo(samples: FloatArray, frames: Int) {
        var z1l = l1
        var z2l = l2
        var z1r = r1
        var z2r = r2
        var i = 0
        val end = frames * 2
        while (i < end) {
            val xl = samples[i].toDouble()
            val yl = b0 * xl + z1l
            z1l = b1 * xl - a1 * yl + z2l
            z2l = b2 * xl - a2 * yl
            samples[i] = yl.toFloat()

            val xr = samples[i + 1].toDouble()
            val yr = b0 * xr + z1r
            z1r = b1 * xr - a1 * yr + z2r
            z2r = b2 * xr - a2 * yr
            samples[i + 1] = yr.toFloat()

            i += 2
        }
        l1 = z1l
        l2 = z2l
        r1 = z1r
        r2 = z2r
    }

    /** Forgets what it was playing, so the next sound does not inherit a tail from the last. */
    fun reset() {
        l1 = 0.0
        l2 = 0.0
        r1 = 0.0
        r2 = 0.0
    }

    /**
     * How loud this filter makes [hz], in dB, read straight off the coefficients. [sampleRate]
     * must be the rate the filter was set up at.
     */
    fun magnitudeDbAt(hz: Float, sampleRate: Int): Float {
        val w = 2.0 * PI * hz / sampleRate
        val c1 = cos(w)
        val s1 = sin(w)
        val c2 = cos(2.0 * w)
        val s2 = sin(2.0 * w)
        // |b0 + b1 z^-1 + b2 z^-2| over |1 + a1 z^-1 + a2 z^-2|, with z = e^(jw).
        val numRe = b0 + b1 * c1 + b2 * c2
        val numIm = -(b1 * s1 + b2 * s2)
        val denRe = 1.0 + a1 * c1 + a2 * c2
        val denIm = -(a1 * s1 + a2 * s2)
        val num = numRe * numRe + numIm * numIm
        val den = denRe * denRe + denIm * denIm
        // 10 * log10 of the power ratio is 20 * log10 of the amplitude ratio. The floor only keeps
        // a perfect null from becoming minus infinity.
        return (10.0 * log10(maxOf(num, 1e-30) / maxOf(den, 1e-30))).toFloat()
    }

    private fun set(nb0: Double, nb1: Double, nb2: Double, na0: Double, na1: Double, na2: Double) {
        b0 = nb0 / na0
        b1 = nb1 / na0
        b2 = nb2 / na0
        a1 = na1 / na0
        a2 = na2 / na0
    }

    /**
     * The angle the filter's frequency sits at. Held a little under Nyquist so a band the sample
     * rate cannot hold (14 kHz at 22 kHz audio) becomes a harmless filter near the top instead of
     * a broken one.
     */
    private fun omega(sampleRate: Int, hz: Float): Double {
        // minOf/maxOf rather than coerceIn, which throws on a rate too small to hold 1 Hz.
        val safeHz = minOf(maxOf(hz.toDouble(), 1.0), sampleRate * MaxFractionOfRate)
        return 2.0 * PI * safeHz / sampleRate
    }

    /** Shelf slope 1: sin(w) / 2 * sqrt(2). */
    private fun shelfAlpha(w: Double): Double = sin(w) / 2.0 * sqrt(2.0)

    private companion object {
        /** 0.45 of the sample rate: just under Nyquist, where the maths gets ill-conditioned. */
        const val MaxFractionOfRate = 0.45
    }
}
