package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.Biquad
import io.github.roggzuay.ondalune.audio.OndaluneEqDsp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The equalizer shows five bands, so all five have to do something. These tests play real sine
 * waves through [OndaluneEqDsp] and measure what comes out, so they check the sound and not just
 * the coefficients: each band moves its own part of the spectrum, flat changes nothing, a boost
 * never clips, and the response curve drawn on screen matches what is actually heard.
 */
class EqDspTest {

    private fun flat() = List(5) { 0f }

    /** Only band [i] raised or cut by [db]. */
    private fun band(i: Int, db: Float) = List(5) { if (it == i) db else 0f }

    /** Interleaved stereo sine at -12 dBFS, the same on both sides. */
    private fun sine(hz: Float, rate: Int, seconds: Float = 2f, amplitude: Double = 10.0.pow(-12.0 / 20.0)): FloatArray {
        val frames = (rate * seconds).toInt()
        val buf = FloatArray(frames * 2)
        for (f in 0 until frames) {
            val v = (amplitude * sin(2.0 * PI * hz * f / rate)).toFloat()
            buf[f * 2] = v
            buf[f * 2 + 1] = v
        }
        return buf
    }

    private fun rmsOfLastHalfSecond(buf: FloatArray, rate: Int): Double {
        val frames = buf.size / 2
        val from = frames - rate / 2
        var sum = 0.0
        for (f in from until frames) sum += buf[f * 2].toDouble().pow(2)
        return sqrt(sum / (frames - from))
    }

    /**
     * Feeds [buf] through [eq] in player-sized buffers. The pre-gain glides over one buffer, so a
     * single two-second call would still be mid-glide when the measuring window starts.
     */
    private fun processInBuffers(eq: OndaluneEqDsp, buf: FloatArray, rate: Int, chunk: Int = 480) {
        val total = buf.size / 2
        var frame = 0
        while (frame < total) {
            val n = minOf(chunk, total - frame)
            val piece = buf.copyOfRange(frame * 2, (frame + n) * 2)
            eq.process(piece, n, rate)
            piece.copyInto(buf, frame * 2)
            frame += n
        }
    }

    /** What the equalizer does to a sine at [hz]: output level against input level, in dB. */
    private fun gainDbAt(eq: OndaluneEqDsp, hz: Float, rate: Int): Float {
        val input = sine(hz, rate)
        val out = input.copyOf()
        processInBuffers(eq, out, rate)
        return (20.0 * log10(rmsOfLastHalfSecond(out, rate) / rmsOfLastHalfSecond(input, rate))).toFloat()
    }

    @Test
    fun eachBandMovesItsOwnCentre() = listOf(44_100, 48_000).forEach { rate ->
        OndaluneEqDsp.CentresHz.forEachIndexed { i, hz ->
            val eq = OndaluneEqDsp().apply { set(band(i, 6f)) }
            // The pre-gain pulls everything down 6 dB, so the boosted centre nets about 0.
            assertEquals("band $i at $rate", 0f, gainDbAt(eq, hz, rate), 0.5f)
        }
    }

    @Test
    fun aBandLeavesFarAwayFrequenciesDown() {
        // The other half of the check above: away from its centre a band only pays the pre-gain.
        val eq = OndaluneEqDsp().apply { set(band(0, 6f)) }
        assertEquals(-6f, gainDbAt(eq, 8_000f, 48_000), 0.5f)
    }

    @Test
    fun bandsTwoAndFourChangeTheSound() {
        // The regression: these two did nothing before. Compare the centre with a point three
        // octaves down (20x the centre would be above Nyquist for the top band).
        for (i in listOf(1, 3)) {
            val eq = OndaluneEqDsp().apply { set(band(i, 6f)) }
            val centre = OndaluneEqDsp.CentresHz[i]
            val lift = gainDbAt(eq, centre, 48_000) - gainDbAt(eq, centre / 8f, 48_000)
            assertTrue("band $i lifts its centre by $lift dB", lift > 5f)
        }
    }

    @Test
    fun flatIsBitTransparent() {
        val eq = OndaluneEqDsp()
        eq.set(flat())
        assertFalse(eq.isActive)
        val input = sine(1_000f, 48_000, seconds = 0.2f)
        val out = input.copyOf()
        eq.process(out, out.size / 2, 48_000)
        assertArrayEquals(input, out, 0f)
    }

    @Test
    fun anyNonZeroSettingMakesItActive() {
        val eq = OndaluneEqDsp()
        assertFalse(eq.isActive)
        eq.set(band(2, -3f))
        assertTrue(eq.isActive)
        eq.set(flat(), bassDb = 2f)
        assertTrue(eq.isActive)
        eq.set(flat(), trebleDb = -2f)
        assertTrue(eq.isActive)
        eq.set(flat())
        assertFalse(eq.isActive)
    }

    @Test
    fun settingsClampAtTwelve() {
        val eq = OndaluneEqDsp().apply { set(listOf(20f, 0f, 0f, 0f, 0f)) }
        // The pre-gain moves both points equally, so the gap is the band's own height.
        val lift = eq.responseDbAt(60f) - eq.responseDbAt(1_000f)
        assertEquals(12f, lift, 0.5f)

        val cut = OndaluneEqDsp().apply { set(listOf(-30f, 0f, 0f, 0f, 0f)) }
        assertEquals(-12f, cut.responseDbAt(60f) - cut.responseDbAt(1_000f), 0.5f)
    }

    @Test
    fun missingBadAndExtraValuesAreTolerated() {
        val eq = OndaluneEqDsp()
        eq.set(listOf(Float.NaN, 3f), bassDb = Float.NaN)
        // The NaN counts as 0 dB, the short list is padded with 0 dB, and nothing is NaN.
        val db = eq.responseDbAt(230f)
        assertFalse(db.isNaN())
        eq.set(List(9) { 4f })
        assertTrue(eq.isActive)
    }

    @Test
    fun boostNeverClips() {
        val eq = OndaluneEqDsp().apply { set(band(0, 12f)) }
        val rate = 48_000
        val buf = sine(60f, rate, seconds = 1f, amplitude = 1.0)
        // The first buffer starts already turned down, so the ceiling holds from the first sample.
        processInBuffers(eq, buf, rate)
        val peak = buf.maxOf { abs(it) }
        assertTrue("peak was $peak", peak <= 1.0f)
    }

    @Test
    fun firstBufferOfABoostStaysUnderFullScale() {
        for (index in 0 until 5) {
            val eq = OndaluneEqDsp().apply { set(band(index, 12f)) }
            val buf = sine(OndaluneEqDsp.CentresHz[index], 48_000, seconds = 0.01f, amplitude = 1.0)
            eq.process(buf, buf.size / 2, 48_000)
            val peak = buf.maxOf { abs(it) }
            assertTrue("band $index first-buffer peak was $peak", peak <= 1f)
        }
    }

    @Test
    fun aBoostAfterResetStartsWithItsHeadroomApplied() {
        val eq = OndaluneEqDsp()
        eq.process(sine(60f, 48_000, seconds = 0.01f), 480, 48_000)
        eq.set(band(0, 12f))
        eq.reset()
        val buf = sine(60f, 48_000, seconds = 0.01f, amplitude = 1.0)
        eq.process(buf, 480, 48_000)
        assertTrue("peak was ${buf.maxOf { abs(it) }}", buf.all { abs(it) <= 1f })
    }

    @Test
    fun cutsAloneNeedNoPreGain() {
        val eq = OndaluneEqDsp().apply { set(band(2, -6f)) }
        // Away from the cut, nothing is turned down.
        assertEquals(0f, gainDbAt(eq, 8_000f, 48_000), 0.3f)
        assertEquals(-6f, gainDbAt(eq, OndaluneEqDsp.CentresHz[2], 48_000), 0.5f)
    }

    @Test
    fun shelvesLiftTheirEnds() {
        val rate = 48_000
        val bass = OndaluneEqDsp().apply { set(flat(), bassDb = 6f) }
        assertTrue(gainDbAt(bass, 20f, rate) - gainDbAt(bass, 1_000f, rate) > 4.5f)

        val treble = OndaluneEqDsp().apply { set(flat(), trebleDb = 6f) }
        assertTrue(gainDbAt(treble, 20_000f, rate) - gainDbAt(treble, 1_000f, rate) > 4.5f)
    }

    @Test
    fun bandCentresHoldAt96k() {
        val eq = OndaluneEqDsp().apply { set(band(3, 6f)) }
        // The same instance moves from CD rate to 96 kHz, as it does when the next song differs.
        assertEquals(0f, gainDbAt(eq, OndaluneEqDsp.CentresHz[3], 44_100), 0.5f)
        OndaluneEqDsp.CentresHz.forEachIndexed { i, hz ->
            eq.set(band(i, 6f))
            assertEquals("band $i at 96k", 0f, gainDbAt(eq, hz, 96_000), 0.5f)
        }
    }

    @Test
    fun responseMatchesMeasurement() {
        val rate = 48_000
        val eq = OndaluneEqDsp().apply { set(listOf(4f, -3f, 5f, -6f, 3f), bassDb = 2f, trebleDb = -2f) }
        // Nine frequencies, evenly spaced on a log axis from 30 Hz to 16 kHz. Rounded to even Hz so
        // the half-second measuring window holds whole cycles.
        val ratio = (16_000.0 / 30.0).pow(1.0 / 8.0)
        for (n in 0 until 9) {
            val hz = (round(30.0 * ratio.pow(n) / 2.0) * 2.0).toFloat()
            val heard = gainDbAt(eq, hz, rate)
            val drawn = eq.responseDbAt(hz, rate)
            assertTrue("$hz Hz: drawn $drawn, heard $heard", abs(drawn - heard) < 0.5f)
        }
    }

    @Test
    fun overlappingBoostsNeverClip() {
        // The bass shelf and the 60 Hz band both lift 60 Hz, so together they stack to about +11.
        val eq = OndaluneEqDsp().apply { set(band(0, 6f), bassDb = 6f) }
        assertTrue("response at 60 Hz was ${eq.responseDbAt(60f)}", eq.responseDbAt(60f) <= 0.1f)
        val rate = 48_000
        val buf = sine(60f, rate, seconds = 1f, amplitude = 0.9)
        eq.process(FloatArray(2), 1, rate)
        processInBuffers(eq, buf, rate)
        val peak = buf.maxOf { abs(it) }
        assertTrue("peak was $peak", peak <= 1.0f)
    }

    @Test
    fun theSampleRateAloneRetunesTheFilters() {
        val centre = OndaluneEqDsp.CentresHz[4]
        val eq = OndaluneEqDsp().apply { set(band(4, 6f)) }
        assertEquals(0f, gainDbAt(eq, centre, 44_100), 0.5f)
        // No set() in between: only the rate changed, and the band must follow it.
        assertEquals(0f, gainDbAt(eq, centre, 96_000), 0.5f)
        val mid = OndaluneEqDsp().apply { set(band(3, 6f)) }
        gainDbAt(mid, OndaluneEqDsp.CentresHz[3], 44_100)
        assertEquals(0f, gainDbAt(mid, OndaluneEqDsp.CentresHz[3], 96_000), 0.5f)
    }

    @Test
    fun movingASliderDoesNotClick() {
        val rate = 48_000
        val hz = 910f
        val amplitude = 10.0.pow(-12.0 / 20.0)
        val chunkFrames = 512
        // One continuous sine, cut into two buffers.
        val all = sine(hz, rate, seconds = 0.1f)
        val first = all.copyOfRange(0, chunkFrames * 2)
        val second = all.copyOfRange(chunkFrames * 2, chunkFrames * 4)

        val eq = OndaluneEqDsp()
        eq.set(flat())
        eq.process(first, chunkFrames, rate)
        eq.set(band(2, 12f))
        eq.process(second, chunkFrames, rate)

        val largestStep = amplitude * 2.0 * PI * hz / rate
        val jump = abs(second[0] - first[chunkFrames * 2 - 2])
        assertTrue("jump $jump, the sine's own largest step $largestStep", jump <= largestStep + 0.02)
    }

    @Test
    fun aRateOfZeroLeavesTheAudioAlone() {
        val eq = OndaluneEqDsp().apply { set(band(1, 6f), bassDb = 4f) }
        val input = sine(500f, 48_000, seconds = 0.1f)
        val out = input.copyOf()
        eq.process(out, out.size / 2, 0)
        eq.process(out, out.size / 2, -1)
        assertArrayEquals(input, out, 0f)
        assertEquals(0f, eq.responseDbAt(500f, 0), 0f)
    }

    @Test
    fun chunkingDoesNotChangeTheSound() {
        val rate = 48_000
        val settings = listOf(5f, -4f, 3f, 0f, 6f)
        val whole = sine(440f, rate, seconds = 0.5f)
        val pieces = whole.copyOf()

        // A first one-frame buffer of silence lets the pre-gain glide finish, so what is compared
        // is the filtering itself and not where the glide happened to fall.
        OndaluneEqDsp().apply {
            set(settings, bassDb = 3f)
            process(FloatArray(2), 1, rate)
        }.process(whole, whole.size / 2, rate)

        val eq = OndaluneEqDsp().apply {
            set(settings, bassDb = 3f)
            process(FloatArray(2), 1, rate)
        }
        var frame = 0
        val total = pieces.size / 2
        while (frame < total) {
            val n = minOf(333, total - frame)
            val chunk = pieces.copyOfRange(frame * 2, (frame + n) * 2)
            eq.process(chunk, n, rate)
            chunk.copyInto(pieces, frame * 2)
            frame += n
        }
        assertArrayEquals(whole, pieces, 0f)
    }

    @Test
    fun biquadStartsOutTransparent() {
        val f = Biquad()
        assertEquals(0f, f.magnitudeDbAt(1_000f, 48_000), 0.001f)
        val input = sine(1_000f, 48_000, seconds = 0.1f)
        val out = input.copyOf()
        f.processStereo(out, out.size / 2)
        assertArrayEquals(input, out, 0f)
    }

    @Test
    fun lowPassAndHighPassCutTheirSide() {
        val low = Biquad().apply { setLowPass(48_000, 1_000f, 0.707f) }
        assertEquals(0f, low.magnitudeDbAt(50f, 48_000), 0.2f)
        assertTrue(low.magnitudeDbAt(10_000f, 48_000) < -30f)
        assertEquals(-3f, low.magnitudeDbAt(1_000f, 48_000), 0.2f)

        val high = Biquad().apply { setHighPass(48_000, 1_000f, 0.707f) }
        assertEquals(0f, high.magnitudeDbAt(15_000f, 48_000), 0.2f)
        assertTrue(high.magnitudeDbAt(50f, 48_000) < -30f)
    }

    @Test
    fun peakingHitsItsGainAtTheCentreAndIsFlatWhenAskedForNothing() {
        val bell = Biquad().apply { setPeaking(48_000, 1_000f, 1.1f, 9f) }
        assertEquals(9f, bell.magnitudeDbAt(1_000f, 48_000), 0.01f)
        val nothing = Biquad().apply { setPeaking(48_000, 1_000f, 1.1f, 0f) }
        assertEquals(0f, nothing.magnitudeDbAt(333f, 48_000), 0.001f)
    }

    @Test
    fun biquadKeepsLeftAndRightApart() {
        val f = Biquad().apply { setLowPass(48_000, 500f, 0.707f) }
        // Tone on the left only: the right must stay silent, not borrow the left's memory.
        val buf = FloatArray(2 * 4_800)
        for (n in 0 until 4_800) buf[n * 2] = (0.5 * sin(2.0 * PI * 200.0 * n / 48_000)).toFloat()
        f.processStereo(buf, 4_800)
        for (n in 0 until 4_800) assertEquals(0f, buf[n * 2 + 1], 0f)
        assertTrue(buf.indices.any { it % 2 == 0 && abs(buf[it]) > 0.1f })
    }

    @Test
    fun resetClearsTheTail() {
        val f = Biquad().apply { setLowPass(48_000, 200f, 2f) }
        val burst = sine(200f, 48_000, seconds = 0.1f)
        f.processStereo(burst, burst.size / 2)
        f.reset()
        val silence = FloatArray(2 * 100)
        f.processStereo(silence, 100)
        assertTrue(silence.all { it == 0f })
    }

    @Test
    fun aBandAboveNyquistStaysStable() {
        // 14 kHz cannot exist in 22.05 kHz audio. It must not blow up or produce NaN.
        val eq = OndaluneEqDsp().apply { set(band(4, 12f)) }
        val buf = sine(1_000f, 16_000, seconds = 0.5f)
        eq.process(buf, buf.size / 2, 16_000)
        assertTrue(buf.all { !it.isNaN() && abs(it) < 2f })
    }

    @Test
    fun resetForgetsTheTailOfThePreviousSong() {
        val eq = OndaluneEqDsp().apply { set(band(2, 12f)) }
        val loud = sine(910f, 48_000, seconds = 0.2f)
        eq.process(loud, loud.size / 2, 48_000)
        eq.reset()
        // Silence in, silence out: nothing of the old song rings on after the reset.
        val silence = FloatArray(2 * 256)
        eq.process(silence, 256, 48_000)
        assertTrue(silence.all { it == 0f })
    }

    @Test
    fun withoutResetTheTailRingsOn() {
        val eq = OndaluneEqDsp().apply { set(band(2, 12f)) }
        val loud = sine(910f, 48_000, seconds = 0.2f)
        eq.process(loud, loud.size / 2, 48_000)
        val silence = FloatArray(2 * 256)
        eq.process(silence, 256, 48_000)
        assertTrue(silence.any { it != 0f })
    }
}
