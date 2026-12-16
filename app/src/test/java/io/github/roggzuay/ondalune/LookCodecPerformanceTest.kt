package io.github.roggzuay.ondalune
import io.github.roggzuay.ondalune.data.look.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.system.measureNanoTime
@RunWith(RobolectricTestRunner::class)
class LookCodecPerformanceTest {
    @Test fun decodeSixteenKbWithinBudget() {
        val full = File("../themes/schema/fixtures/valid/full.json").readText()
        val text = full + " ".repeat(LookCodec.MaxBytes - full.toByteArray().size)
        val times = (0 until 40).map { measureNanoTime { assertTrue(LookCodec.decode(text) is LookResult.Ok) } / 1_000_000.0 }.drop(20).sorted()
        val median = (times[9] + times[10]) / 2
        println("theme parse medianMs=$median budgetMs=16.0")
        assertTrue("theme parse medianMs=$median exceeds 16 ms", median <= 16.0)
    }
}
