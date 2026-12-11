package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.audio.OndaluneEqDsp
import kotlin.math.PI
import kotlin.math.sin
import kotlin.system.measureNanoTime
import org.junit.Assert.assertTrue
import org.junit.Test

class EqDspPerformanceTest {
    @Test
    fun allBandsAndShelvesFitTheApprovedAudioBudget() {
        val eq = OndaluneEqDsp().apply { set(listOf(6f, -4f, 3f, -5f, 4f), bassDb = 3f, trebleDb = 2f) }
        val input = FloatArray(48_000 * 2) { i -> (0.1 * sin(2 * PI * 910 * (i / 2) / 48_000)).toFloat() }
        val buffer = input.copyOf()
        // A flat setup would make this a test of doing nothing, so say it is really at work.
        assertTrue("the equalizer should be active", eq.isActive)
        repeat(10) {
            input.copyInto(buffer)
            eq.process(buffer, 48_000, 48_000)
        }
        repeat(5) {
            input.copyInto(buffer)
            val elapsedMs = measureNanoTime { eq.process(buffer, 48_000, 48_000) } / 1_000_000.0
            println("Seven EQ filters: 1 s of 48 kHz stereo, elapsedMs=$elapsedMs budgetMs=50")
            assertTrue("EQ took $elapsedMs ms (full-chain budget 50 ms)", elapsedMs <= 50.0)
            assertTrue(buffer.all { it.isFinite() })
            assertTrue("the EQ should have changed the sound", !buffer.contentEquals(input))
        }
    }
}
