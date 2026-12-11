package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.fx.*
import io.github.roggzuay.ondalune.data.recipe.*
import kotlin.math.*
import org.junit.Assert.*
import org.junit.Test

class EffectStagesTest {
    private val rate = 48_000
    private fun stages(): List<StereoFx> = listOf(FilterFx(), EchoFx(), MovementFx(), AutoPanFx(), WidthFx(), WarmthFx(), LofiFx(), PunchFx())
    private fun activeStages(): List<StereoFx> = listOf(
        FilterFx().apply { set(FilterSettings(FilterMode.LOW_PASS, 1_000f, 0.707f)) },
        EchoFx().apply { set(echo()) },
        MovementFx().apply { set(MovementSettings(MovementKind.CHORUS, 1f, 0.7f, 0.4f, 0f)) },
        AutoPanFx().apply { set(AutoPanSettings(2f, 1f)) },
        WidthFx().apply { set(1.6f) }, WarmthFx().apply { set(1f) },
        LofiFx().apply { set(LofiSettings(4, 4, 1f)) }, PunchFx().apply { set(1f) }
    )
    private fun echo(ms: Float? = 250f, division: EchoDivision? = null, ping: Boolean = false) =
        EchoSettings(ms, division, 0.5f, 1f, ping, 20_000f)
    private fun sine(hz: Double = 440.0, seconds: Double = 1.0, sampleRate: Int = rate, amplitude: Double = 0.3) =
        FloatArray((sampleRate * seconds).toInt() * 2) { (amplitude * sin(2 * PI * hz * (it / 2) / sampleRate)).toFloat() }
    private fun rms(a: FloatArray, start: Int = 0, end: Int = a.size) = sqrt((start until end).sumOf { a[it].toDouble().pow(2) } / (end - start))
    private fun gain(fx: StereoFx, hz: Double, sampleRate: Int = rate): Double {
        val a = sine(hz, sampleRate = sampleRate)
        val before = rms(a, a.size / 2)
        fx.process(a, a.size / 2, sampleRate)
        return 20 * log10(rms(a, a.size / 2) / before)
    }

    @Test fun allNeutralStagesAreBitTransparent() {
        for (fx in stages()) {
            assertTrue(fx.isNeutral)
            val a = floatArrayOf(-0f, 0f, -1f, 1f, Float.MIN_VALUE, -0.32f)
            val bits = a.map { it.toRawBits() }
            fx.process(a, 3, rate)
            assertEquals(fx.javaClass.simpleName, bits, a.map { it.toRawBits() })
        }
    }
    @Test fun explicitNeutralSettingsBypass() {
        val effects = listOf(
            FilterFx().apply { set(FilterSettings(FilterMode.OFF, 1_000f, 1f)) },
            EchoFx().apply { set(echo().copy(mix = 0f)) },
            MovementFx().apply { set(MovementSettings(MovementKind.OFF, 1f, 1f, 1f, 0f)) },
            AutoPanFx().apply { set(AutoPanSettings(2f, 0f)) }, WidthFx().apply { set(1f) },
            WarmthFx().apply { set(0f) }, LofiFx().apply { set(LofiSettings(4, 1, 0f)) }, PunchFx().apply { set(0f) }
        )
        effects.forEach { assertTrue(it.isNeutral) }
    }
    @Test fun lowPassCutsAboveCutoff() = assertTrue(gain(FilterFx().apply { set(FilterSettings(FilterMode.LOW_PASS, 1_000f, 0.707f)) }, 8_000.0) < -20)
    @Test fun highPassCutsBelowCutoff() = assertTrue(gain(FilterFx().apply { set(FilterSettings(FilterMode.HIGH_PASS, 1_000f, 0.707f)) }, 100.0) < -20)
    @Test fun filterReconfiguresAtNewSampleRate() {
        val fx = FilterFx().apply { set(FilterSettings(FilterMode.LOW_PASS, 1_000f, 0.707f)) }
        gain(fx, 1_000.0, 44_100)
        assertEquals(-3.01, gain(fx, 1_000.0, 96_000), 0.15)
    }
    private fun echoImpulse(settings: EchoSettings, tempo: Float? = null): FloatArray {
        val a = FloatArray(rate * 2 * 2).apply { this[0] = 1f }
        EchoFx().apply { set(settings, tempo); process(a, a.size / 2, rate) }
        return a
    }
    private fun peakFrame(a: FloatArray, start: Int, end: Int, channel: Int = 0) =
        (start until end).maxBy { abs(a[2 * it + channel]) }
    @Test fun echoRepeatsAfterDelay() = assertTrue(abs(12_000 - peakFrame(echoImpulse(echo()), 1, 20_000)) <= 48)
    @Test fun echoDivisionFollowsTempo() = assertTrue(abs(24_000 - peakFrame(echoImpulse(echo(null, EchoDivision.QUARTER), 120f), 1, 30_000)) <= 48)
    @Test fun echoFallsBackToMillisecondsWithoutTempo() = assertTrue(abs(12_000 - peakFrame(echoImpulse(echo(250f, EchoDivision.QUARTER)), 1, 20_000)) <= 48)
    @Test fun divisionWithoutAnyTimingIsNeutral() = assertTrue(EchoFx().apply { set(echo(null, EchoDivision.QUARTER)) }.isNeutral)
    @Test fun echoChannelsRemainIndependentAndPingPongAlternates() {
        val straight = echoImpulse(echo())
        assertTrue((straight.indices step 2).any { abs(straight[it]) > 0.1f })
        assertTrue((1 until straight.size step 2).all { straight[it] == 0f })
        val ping = echoImpulse(echo(ping = true))
        assertTrue(abs(ping[12_000 * 2]) > 0.1f)
        assertTrue(abs(ping[24_000 * 2 + 1]) > 0.1f)
        assertEquals(0f, ping[24_000 * 2], 0.0001f)
    }
    @Test fun widthZeroIsMonoAndTwoPreservesMid() {
        val a = floatArrayOf(0.8f, -0.2f, 0.1f, 0.3f)
        WidthFx().apply { set(0f); process(a, 2, rate) }
        assertArrayEquals(floatArrayOf(0.3f, 0.3f, 0.2f, 0.2f), a, 0.00001f)
        val b = floatArrayOf(0.8f, -0.2f)
        WidthFx().apply { set(2f); process(b, 1, rate) }
        assertEquals(0.6f, b.sum(), 0.00001f)
        assertTrue(b[0] - b[1] > 1f)
    }
    @Test fun autoPanMovesEnergyBetweenSides() {
        val a = sine(seconds = 2.0)
        AutoPanFx().apply { set(AutoPanSettings(2f, 1f)); process(a, a.size / 2, rate) }
        fun energy(start: Int, end: Int, ch: Int) = (start until end).sumOf { a[it * 2 + ch].toDouble().pow(2) }
        val first = energy(0, rate, 0) / energy(0, rate, 1)
        val second = energy(rate, rate * 2, 0) / energy(rate, rate * 2, 1)
        assertTrue((first - 1) * (second - 1) < 0)
    }
    @Test fun lofiFourBitsQuantises() {
        val a = FloatArray(4096) { (it / 2047.5f - 1f) }
        LofiFx().apply { set(LofiSettings(4, 1, 1f)); process(a, a.size / 2, rate) }
        assertTrue(a.toSet().size <= 16)
    }
    @Test fun lofiHoldsEachChannelIndependently() {
        val a = floatArrayOf(0.2f, -0.6f, 0.5f, 0.1f, -0.2f, 0.8f, 0.6f, 0.3f)
        LofiFx().apply { set(LofiSettings(8, 4, 1f)); process(a, 4, rate) }
        for (frame in 1..3) { assertEquals(a[0], a[2 * frame], 0f); assertEquals(a[1], a[2 * frame + 1], 0f) }
        assertTrue(a[0] != a[1])
    }
    @Test fun warmthIsLevelCompensated() {
        val fx = WarmthFx().apply { set(1f) }
        assertTrue(abs(gain(fx, 440.0)) < 1.0)
        val a = sine(amplitude = 0.8)
        val before = rms(a)
        fx.process(a, a.size / 2, rate)
        assertTrue(abs(20 * log10(rms(a) / before)) < 1.0)
    }
    @Test fun punchReducesPeaks() {
        val a = sine(seconds = 3.0, amplitude = 0.08)
        for (frame in 0 until a.size / 2) if (frame % 12_000 < 1_200) {
            a[frame * 2] *= 10f; a[frame * 2 + 1] *= 10f
        }
        fun crest(x: FloatArray) = 20 * log10(x.maxOf { abs(it) }.toDouble() / rms(x))
        val before = crest(a)
        PunchFx().apply { set(1f); process(a, a.size / 2, rate) }
        assertTrue("crest reduction ${before - crest(a)}", before - crest(a) >= 3)
    }
    @Test fun chorusAndFlangerChangeSpectrumWithoutLargeLevelChange() {
        for (kind in listOf(MovementKind.CHORUS, MovementKind.FLANGER)) {
            val a = sine(seconds = 2.0)
            val original = a.copyOf()
            MovementFx().apply { set(MovementSettings(kind, 0.8f, 0.7f, 0.35f, 0.2f)); process(a, a.size / 2, rate) }
            assertFalse(a.contentEquals(original))
            assertTrue("$kind level", abs(20 * log10(rms(a) / rms(original))) < 1.5)
        }
    }
    @Test fun stagesRespectFrameBoundsAndOddTrailingSample() {
        for (fx in activeStages()) {
            val a = floatArrayOf(0.3f, -0.2f, 0.17f)
            fx.process(a, Int.MAX_VALUE, rate)
            assertEquals(0.17f, a.last(), 0f)
            val before = a.copyOf()
            fx.process(a, -1, rate)
            assertArrayEquals(before, a, 0f)
            fx.process(FloatArray(0), 10, rate)
        }
    }
    @Test fun resetReproducesFreshStateAndNoAudioLeaksAcrossChannels() {
        for (fx in activeStages()) {
            val input = sine(seconds = 0.15)
            val first = input.copyOf(); fx.process(first, first.size / 2, rate)
            fx.reset()
            val second = input.copyOf(); fx.process(second, second.size / 2, rate)
            assertArrayEquals(fx.javaClass.simpleName, first, second, 0.000001f)
        }
        for (fx in activeStages().filterNot { it is WidthFx }) {
            val a = sine(seconds = 0.3)
            for (i in 1 until a.size step 2) a[i] = 0f
            fx.process(a, a.size / 2, rate)
            assertTrue(fx.javaClass.simpleName, (1 until a.size step 2).all { a[it] == 0f })
        }
    }
    @Test fun nullDisablesAndClearsEchoTail() {
        val fx = EchoFx().apply { set(echo()) }
        fx.process(FloatArray(100).apply { this[0] = 1f }, 50, rate)
        fx.set(null); assertTrue(fx.isNeutral); fx.set(echo())
        val a = FloatArray(rate * 2)
        fx.process(a, rate, rate)
        assertTrue(a.all { it == 0f })
    }
    @Test fun allStagesStayFiniteAcrossRateChangesAndLongFeedback() {
        val effects = activeStages() + EchoFx().apply { set(echo().copy(feedback = 0.9f)) } +
            MovementFx().apply { set(MovementSettings(MovementKind.FLANGER, 8f, 1f, 1f, 0.9f)) }
        for (fx in effects) for (sr in listOf(44_100, 96_000, 48_000)) {
            val a = sine(seconds = 0.2, sampleRate = sr)
            fx.process(a, a.size / 2, sr)
            assertTrue(fx.javaClass.simpleName, a.all { it.isFinite() })
        }
    }
}
