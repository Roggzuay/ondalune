package io.github.roggzuay.ondalune

import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.HeroLayout
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.ui.screens.hero.arrangement
import io.github.roggzuay.ondalune.ui.screens.hero.resolve
import io.github.roggzuay.ondalune.ui.screens.hero.shapeFor
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.system.measureNanoTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HeroArrangementPerformanceTest {
    /** A new mix under "A new style with each mix" lays the hero out again on the main thread. */
    @Test
    fun confettiArrangementAndShapesWithinBudget() {
        val budgetMs = 4.0
        var placed = 0
        val times = (0 until 30).map { run ->
            measureNanoTime {
                HeroLayout.CONFETTI.arrangement().pieces.forEachIndexed { i, piece ->
                    piece.resolve(371.dp, 0.dp)
                    HeroShapeSet.MIXED.shapeFor(piece.role, piece.variant, i, run)
                    placed++
                }
            } / 1_000_000.0
        }.drop(10).sorted()
        val elapsedMs = (times[9] + times[10]) / 2
        println("hero arrangement elapsedMs=$elapsedMs budgetMs=$budgetMs")
        assertTrue(placed == 240)
        assertTrue("hero arrangement elapsedMs=$elapsedMs budgetMs=$budgetMs", elapsedMs <= budgetMs)
    }
}
