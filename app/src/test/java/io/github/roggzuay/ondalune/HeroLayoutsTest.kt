package io.github.roggzuay.ondalune

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.HeroLayout
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.ui.screens.hero.HeroPiece
import io.github.roggzuay.ondalune.ui.screens.hero.HeroRole
import io.github.roggzuay.ondalune.ui.screens.hero.Span
import io.github.roggzuay.ondalune.ui.screens.hero.arrangement
import io.github.roggzuay.ondalune.ui.screens.hero.buttonMorph
import io.github.roggzuay.ondalune.ui.screens.hero.resolve
import io.github.roggzuay.ondalune.ui.screens.hero.shapeFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Where the Your Mix covers sit in each layout, and the shapes each set cuts them into. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HeroLayoutsTest {

    @Test
    fun scatterReproducesToday() {
        assertEquals(
            listOf(
                HeroPiece(HeroRole.ROUND, 1, Span(0f), 250.dp, Span(plus = 104.dp), sway = 1.4f, order = 1),
                HeroPiece(HeroRole.LONG, 0, Span(0.14f), 300.dp, Span(0.78f), Span(plus = 168.dp), rotation = -36f, sway = 0f, order = 2),
                HeroPiece(HeroRole.ACCENT, 4, Span(0.66f), 236.dp, Span(plus = 70.dp), sway = 2.2f, order = 3),
                HeroPiece(HeroRole.ROUND, 2, Span(1f, (-136).dp), 404.dp, Span(plus = 132.dp), sway = 3.1f, order = 4),
                HeroPiece(HeroRole.ACCENT, 3, Span(plus = 4.dp), 420.dp, Span(plus = 96.dp), sway = 4.4f, order = 5, variant = 1)
            ),
            HeroLayout.SCATTER.arrangement().pieces
        )
    }

    @Test
    fun pieceCountsMatchLayouts() = HeroLayout.entries.forEach {
        assertEquals(it.name, it.pieceCount, it.arrangement().pieces.size)
    }

    /**
     * Touch stops at the hero's edge and the title ends above it, so a piece outside the collage is
     * clipped, covered or dead. Scatter is today's layout and is pinned exactly above instead.
     */
    @Test
    fun everyPieceInsideCollageBox() {
        val problems = mutableListOf<String>()
        for (layout in HeroLayout.entries - HeroLayout.SCATTER) for (w in listOf(280, 320, 348, 371, 470, 520, 559)) {
            layout.arrangement().pieces.forEachIndexed { i, piece ->
                val r = piece.resolve(w.dp, 0.dp)
                val cx = r.left.value + r.width.value / 2
                val cy = r.top.value + r.height.value / 2
                // Each piece rests at its own tilt of up to 3 degrees, and up to 7 dp off its place.
                val (halfW, halfH) = listOf(-3f, 0f, 3f).map { half(r.width.value, r.height.value, r.rotation + it) }
                    .let { halves -> halves.maxOf { it.first } to halves.maxOf { it.second } }
                if (cx - halfW < 0f || cx + halfW > w || cy - halfH < 227f || cy + halfH > 533f) {
                    problems += "$layout[$i] at $w: x ${cx - halfW}..${cx + halfW}, y ${cy - halfH}..${cy + halfH}"
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    private fun half(w: Float, h: Float, degrees: Float): Pair<Float, Float> {
        val a = Math.toRadians(degrees.toDouble())
        val c = abs(cos(a)).toFloat()
        val s = abs(sin(a)).toFloat()
        return (w * c + h * s) / 2 to (w * s + h * c) / 2
    }

    /** The play button ends at 214 dp, above every piece, so a cover never hides its centre. */
    @Test
    fun noPieceCoversButtonCentre() = (HeroLayout.entries - HeroLayout.SCATTER).forEach { layout ->
        layout.arrangement().pieces.forEach { piece ->
            val r = piece.resolve(371.dp, 0.dp)
            val top = r.top.value + r.height.value / 2 - half(r.width.value, r.height.value, r.rotation).second
            assertTrue("$layout", top > 150f)
        }
    }

    @Test
    fun everySetResolvesEveryRole() = HeroShapeSet.entries.forEach { set ->
        HeroRole.entries.forEach { role ->
            for (variant in 0..1) {
                assertSame("$set $role", set.shapeFor(role, variant, 2, 77), set.shapeFor(role, variant, 2, 77))
            }
        }
    }

    @Test
    fun mixedIsStablePerMix() {
        fun shapes(mixKey: Int) = (0 until 8).map { HeroShapeSet.MIXED.shapeFor(HeroRole.ROUND, 0, it, mixKey) }
        shapes(5).zip(shapes(5)).forEach { (a, b) -> assertSame(a, b) }
        assertTrue(shapes(5).zip(shapes(6)).count { (a, b) -> a !== b } >= 3)
        // A mix's key is a hash, so it can be negative or at either end.
        listOf(-1, Int.MIN_VALUE, Int.MAX_VALUE).forEach { key ->
            HeroRole.entries.forEach { HeroShapeSet.MIXED.shapeFor(it, 0, 7, key) }
        }
    }

    @Test
    fun classicButtonMorphIsToday() =
        assertEquals(MaterialShapes.Circle to MaterialShapes.Cookie9Sided, HeroShapeSet.CLASSIC.buttonMorph())
}
