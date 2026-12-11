package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.OndaluneEqDsp
import io.github.roggzuay.ondalune.audio.hardwareBandLevelsMb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phones with a built-in equalizer get the same curve the app's own filters make, so both routes
 * sound alike.
 */
class HardwareEqMappingTest {
    private val centres = intArrayOf(60_000, 230_000, 910_000, 3_600_000, 14_000_000)

    private fun eq(vararg bands: Float) = OndaluneEqDsp().apply { set(bands.toList()) }

    @Test
    fun deviceBandsFollowOurCurve() {
        // +6 dB on one band: the pre-gain is -6, so that band nets about 0 and the rest sit lower.
        val result = hardwareBandLevelsMb(centres, -1500, 1500, eq(0f, 0f, 6f, 0f, 0f))
        assertEquals(5, result.size)
        assertEquals(0f, result[2].toFloat(), 60f)
        for (i in result.indices) if (i != 2) assertTrue("band $i=${result[i]}", result[i] < result[2])
    }

    @Test
    fun clampedToDeviceRange() {
        val result = hardwareBandLevelsMb(centres, -1500, 1500, eq(12f, 12f, 12f, 12f, 12f))
        for (v in result) assertTrue("$v", v in -1500..1500)
        val cut = hardwareBandLevelsMb(centres, -300, 300, eq(-12f, -12f, -12f, -12f, -12f))
        for (v in cut) assertTrue("$v", v in -300..300)
        assertEquals(-300, cut[2].toInt())
    }

    @Test
    fun flatIsAllZero() {
        val result = hardwareBandLevelsMb(centres, -1500, 1500, eq(0f, 0f, 0f, 0f, 0f))
        for (v in result) assertEquals(0, v.toInt())
    }

    @Test
    fun anyNumberOfDeviceBandsGetsAnAnswer() {
        val three = hardwareBandLevelsMb(intArrayOf(60_000, 1_000_000, 10_000_000), -1500, 1500, eq(0f, 0f, 6f, 0f, 0f))
        assertEquals(3, three.size)
        assertEquals(0, hardwareBandLevelsMb(IntArray(0), -1500, 1500, eq(0f, 0f, 6f, 0f, 0f)).size)
    }
}
