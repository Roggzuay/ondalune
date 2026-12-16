package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.look.LookApplier
import io.github.roggzuay.ondalune.data.look.LookCodec
import io.github.roggzuay.ondalune.data.look.LookRemix
import io.github.roggzuay.ondalune.data.look.LookResult
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.system.measureNanoTime

@RunWith(RobolectricTestRunner::class)
class RemixPerformanceTest {
    /** Everything a tap on Spin does before the sheet draws. */
    @Test fun aSpinFitsInOneFrame() {
        val now = PlayerCustomizationSettings()
        val times = (0L until 60L).map { seed ->
            measureNanoTime {
                val dealt = LookApplier.apply(now, LookRemix.roll(now, emptySet(), seed))
                assertTrue(LookCodec.decode(LookCodec.encode(LookApplier.capture(dealt, "00000000-0000-4000-8000-000000000000", "Spin"))) is LookResult.Ok)
            } / 1_000_000.0
        }.drop(20).sorted()
        val median = (times[19] + times[20]) / 2
        println("remix spin medianMs=$median budgetMs=16.0")
        assertTrue("remix spin medianMs=$median exceeds 16 ms", median <= 16.0)
    }
}
