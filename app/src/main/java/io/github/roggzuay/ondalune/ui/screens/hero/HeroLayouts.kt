package io.github.roggzuay.ondalune.ui.screens.hero

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.HeroLayout
import kotlin.math.cos
import kotlin.math.sin

/** Which of a shape set's shapes a piece is cut into. */
enum class HeroRole { ROUND, LONG, ACCENT, BIG }

/** A length along the collage: a fraction of its width plus a fixed part, so w - 136 dp is Span(1f, (-136).dp). */
data class Span(val ofWidth: Float = 0f, val plus: Dp = 0.dp) {
    fun at(w: Dp): Dp = w * ofWidth + plus
}

/** One cover in the collage. [x] counts from the collage's left edge and [y] from the hero's top. */
data class HeroPiece(
    val role: HeroRole,
    /** Which of the mix's covers it shows; a short mix starts again from its first. */
    val cover: Int,
    val x: Span,
    val y: Dp,
    val width: Span,
    /** Null is as tall as it is wide. */
    val height: Span? = null,
    val rotation: Float = 0f,
    /** Where in the sway the piece rests: its own small lift and tilt. */
    val sway: Float,
    /** Its turn in the entrance. */
    val order: Int,
    /** Picks between the two shapes some sets have for a role. */
    val variant: Int = 0
)

data class HeroArrangement(val pieces: List<HeroPiece>)

data class PieceRect(val left: Dp, val top: Dp, val width: Dp, val height: Dp, val rotation: Float)

fun HeroPiece.resolve(w: Dp, left: Dp): PieceRect {
    val wide = width.at(w)
    return PieceRect(left + x.at(w), y, wide, height?.at(w) ?: wide, rotation)
}

fun HeroLayout.arrangement(): HeroArrangement = arrangements.getValue(this)

/** A piece placed by its centre, [cx] along the width and [cy] dp down. Without a [height], [width] must be a fixed size. */
private fun centred(
    index: Int,
    role: HeroRole,
    cx: Float,
    cy: Float,
    width: Span,
    height: Dp? = null,
    rotation: Float = 0f,
    variant: Int = 0,
    cover: Int = index
) = HeroPiece(
    role = role,
    cover = cover,
    x = Span(cx - width.ofWidth / 2, -width.plus / 2),
    y = cy.dp - (height ?: width.plus) / 2,
    width = width,
    height = height?.let { Span(plus = it) },
    rotation = rotation,
    sway = 1.1f * index,
    order = index + 1,
    variant = variant
)

/**
 * Every layout stays inside the collage: the content's width, and 227 to 533 dp down. Above that is
 * the title and the play button, and below it the hero ends and touches stop. HeroLayoutsTest holds
 * them to it from a 320 dp phone to a tablet.
 */
private val arrangements: Map<HeroLayout, HeroArrangement> = HeroLayout.entries.associateWith { layout ->
    HeroArrangement(
        when (layout) {
            HeroLayout.SCATTER -> listOf(
                HeroPiece(HeroRole.ROUND, 1, Span(0f), 250.dp, Span(plus = 104.dp), sway = 1.4f, order = 1),
                HeroPiece(HeroRole.LONG, 0, Span(0.14f), 300.dp, Span(0.78f), Span(plus = 168.dp), rotation = -36f, sway = 0f, order = 2),
                HeroPiece(HeroRole.ACCENT, 4, Span(0.66f), 236.dp, Span(plus = 70.dp), sway = 2.2f, order = 3),
                HeroPiece(HeroRole.ROUND, 2, Span(1f, (-136).dp), 404.dp, Span(plus = 132.dp), sway = 3.1f, order = 4),
                HeroPiece(HeroRole.ACCENT, 3, Span(plus = 4.dp), 420.dp, Span(plus = 96.dp), sway = 4.4f, order = 5, variant = 1)
            )
            // A record, with five moons round it that grow as they go.
            HeroLayout.ORBIT -> listOf(centred(0, HeroRole.BIG, 0.46f, 380f, Span(plus = 172.dp))) +
                listOf(200f, 250f, 305f, 10f, 65f).mapIndexed { i, degrees ->
                    val a = Math.toRadians(degrees.toDouble())
                    centred(i + 1, HeroRole.ROUND, 0.46f + 0.35f * cos(a).toFloat(), 378f + 108f * sin(a).toFloat(), Span(plus = (54 + 6 * i).dp))
                }
            // A hand of cards; the first album is the one on top.
            HeroLayout.STACK -> listOf(-14f, -5f, 5f, 14f).mapIndexed { i, tilt ->
                centred(
                    i, HeroRole.LONG, 0.5f + tilt * 0.012f, if (i == 0 || i == 3) 386f else 378f,
                    Span(0.36f, 14.dp), height = 200.dp, rotation = tilt, cover = 3 - i
                )
            }
            // Large and small by turns, three across and two down.
            HeroLayout.MOSAIC -> (0 until 6).map { i ->
                val large = i % 2 == 0
                centred(
                    i, if (large) HeroRole.BIG else HeroRole.ACCENT, listOf(0.19f, 0.5f, 0.81f)[i % 3], if (i < 3) 308f else 452f,
                    Span(plus = if (large) 94.dp else 74.dp), rotation = if (large) -4f else 4f, variant = i / 3
                )
            }
            // Petals round a centre, each turned to face outwards.
            HeroLayout.BLOOM -> (0 until 6).map { i ->
                val a = Math.toRadians(60.0 * i)
                centred(i, HeroRole.ACCENT, 0.5f + 0.27f * cos(a).toFloat(), 380f + 96f * sin(a).toFloat(), Span(plus = 88.dp), rotation = 60f * i)
            }
            // Equaliser bars standing on one line.
            HeroLayout.SKYLINE -> listOf(150, 235, 185, 280, 165).mapIndexed { i, height ->
                centred(i, HeroRole.LONG, 0.12f + 0.19f * i, 526f - height / 2f, Span(0.15f), height = height.dp)
            }
            HeroLayout.DUO -> listOf(
                centred(0, HeroRole.BIG, 0.35f, 350f, Span(plus = 184.dp)),
                centred(1, HeroRole.LONG, 0.64f, 420f, Span(0.36f, 34.dp), height = 120.dp, rotation = -20f)
            )
            HeroLayout.CONFETTI -> listOf(
                centred(0, HeroRole.ROUND, 0.15f, 268f, Span(plus = 56.dp), rotation = -18f),
                centred(1, HeroRole.ACCENT, 0.41f, 280f, Span(plus = 72.dp), rotation = 22f),
                centred(2, HeroRole.LONG, 0.70f, 272f, Span(plus = 78.dp), height = 44.dp, rotation = -35f),
                centred(3, HeroRole.ACCENT, 0.83f, 352f, Span(plus = 64.dp), rotation = 30f, variant = 1),
                centred(4, HeroRole.BIG, 0.22f, 376f, Span(plus = 88.dp), rotation = 14f),
                centred(5, HeroRole.ROUND, 0.56f, 392f, Span(plus = 80.dp), rotation = -12f),
                centred(6, HeroRole.ACCENT, 0.17f, 482f, Span(plus = 60.dp), rotation = 38f),
                centred(7, HeroRole.LONG, 0.72f, 480f, Span(plus = 88.dp), height = 52.dp, rotation = -26f)
            )
        }
    )
}
