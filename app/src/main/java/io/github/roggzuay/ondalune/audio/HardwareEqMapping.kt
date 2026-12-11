package io.github.roggzuay.ondalune.audio

import kotlin.math.roundToInt

/**
 * What to tell a phone's built-in equalizer so it follows the same curve as [OndaluneEqDsp].
 *
 * Each device band sits at its own centre frequency (in milliHertz, the way Android reports it).
 * It is set to what our curve does at that frequency, pre-gain included, in millibels (hundredths
 * of a dB), and held to the range the device allows.
 */
fun hardwareBandLevelsMb(
    centresMilliHz: IntArray,
    minMb: Int,
    maxMb: Int,
    eq: OndaluneEqDsp
): ShortArray = ShortArray(centresMilliHz.size) { band ->
    val hz = centresMilliHz[band] / 1000f
    (eq.responseDbAt(hz) * 100f).roundToInt().coerceIn(minMb, maxOf(minMb, maxMb)).toShort()
}
