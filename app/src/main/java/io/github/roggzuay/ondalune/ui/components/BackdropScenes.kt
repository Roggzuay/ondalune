package io.github.roggzuay.ondalune.ui.components

import android.graphics.Canvas
import android.graphics.Paint
import android.os.Build
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * The drawn scenes behind the player.
 *
 * One rule holds for all of them: the picture as a whole never slides, zooms or turns. A whole
 * field moving behind still controls is what makes a person dizzy (the first Comic did exactly
 * that). Things move inside the picture, slowly, and the music only nudges them.
 */

/** Scenes that read the music while it plays. */
internal val PlayerBackgroundAnimationStyle.listensToMusic: Boolean
    get() = when (this) {
        PlayerBackgroundAnimationStyle.ARTWORK_REACTIVE,
        PlayerBackgroundAnimationStyle.RIPPLE,
        PlayerBackgroundAnimationStyle.TIDE,
        PlayerBackgroundAnimationStyle.ORBITS,
        PlayerBackgroundAnimationStyle.STARDUST -> true
        PlayerBackgroundAnimationStyle.ARTWORK_GLOW,
        PlayerBackgroundAnimationStyle.MESH_SPIN,
        PlayerBackgroundAnimationStyle.COMIC,
        PlayerBackgroundAnimationStyle.LAVA -> false
    }

/** Scenes that cover the whole screen themselves, so a blurred cover under them is never seen. */
internal val PlayerBackgroundAnimationStyle.paintsItsOwnGround: Boolean
    get() = when (this) {
        PlayerBackgroundAnimationStyle.COMIC,
        PlayerBackgroundAnimationStyle.TIDE,
        PlayerBackgroundAnimationStyle.LAVA,
        PlayerBackgroundAnimationStyle.ORBITS,
        PlayerBackgroundAnimationStyle.STARDUST -> true
        PlayerBackgroundAnimationStyle.ARTWORK_GLOW,
        PlayerBackgroundAnimationStyle.ARTWORK_REACTIVE,
        PlayerBackgroundAnimationStyle.MESH_SPIN,
        PlayerBackgroundAnimationStyle.RIPPLE -> false
    }

/** Scenes that are the picture rather than a wash under one, so they keep more of themselves. */
internal val PlayerBackgroundAnimationStyle.isDrawnScene: Boolean
    get() = paintsItsOwnGround ||
        this == PlayerBackgroundAnimationStyle.RIPPLE ||
        this == PlayerBackgroundAnimationStyle.MESH_SPIN

/** The five colours a scene is painted with, each from its own part of the cover. */
internal class Colors(val c0: Color, val c1: Color, val c2: Color, val c3: Color, val c4: Color)

private const val Tau = (2 * PI).toFloat()

// ---------------------------------------------------------------------------------------------
// A shaded sheet: a lattice of points whose colours run into each other without a seam.
// ---------------------------------------------------------------------------------------------

/**
 * One sheet of points covering the canvas, coloured point by point and blended in between by the
 * graphics chip. Glass and Lava lamp are drawn on it. The arrays are kept and refilled, so a
 * frame allocates nothing.
 */
internal class ShadedSheet(private val cols: Int, private val rows: Int) {
    private val points = (cols + 1) * (rows + 1)
    private val xy = FloatArray(points * 2)
    private val colours = IntArray(points)
    private val corners = ShortArray(cols * rows * 6)
    private val paint = Paint().apply { isAntiAlias = true }

    init {
        var k = 0
        for (j in 0 until rows) for (i in 0 until cols) {
            val a = j * (cols + 1) + i
            val b = a + 1
            val c = a + cols + 1
            val d = c + 1
            for (v in intArrayOf(a, b, c, b, d, c)) corners[k++] = v.toShort()
        }
    }

    /** Fills the canvas, asking [colour] for each point: x and y as 0..1 across and down. */
    fun draw(canvas: Canvas, width: Float, height: Float, colour: (Float, Float) -> Int) {
        var p = 0
        for (j in 0..rows) {
            val v = j / rows.toFloat()
            for (i in 0..cols) {
                val u = i / cols.toFloat()
                xy[p * 2] = u * width
                xy[p * 2 + 1] = v * height
                colours[p] = colour(u, v)
                p++
            }
        }
        canvas.drawVertices(
            Canvas.VertexMode.TRIANGLES, xy.size, xy, 0, null, 0, colours, 0, corners, 0, corners.size, paint
        )
    }

    companion object {
        /** Coloured sheets are drawn by the graphics chip from Android 10; older ones get blobs. */
        val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    }
}

private fun argb(a: Float, r: Float, g: Float, b: Float): Int =
    ((a.coerceIn(0f, 1f) * 255f + 0.5f).toInt() shl 24) or
        ((r.coerceIn(0f, 1f) * 255f + 0.5f).toInt() shl 16) or
        ((g.coerceIn(0f, 1f) * 255f + 0.5f).toInt() shl 8) or
        (b.coerceIn(0f, 1f) * 255f + 0.5f).toInt()

private fun smooth(from: Float, to: Float, v: Float): Float {
    val x = ((v - from) / (to - from)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

// ---------------------------------------------------------------------------------------------
// Glass
// ---------------------------------------------------------------------------------------------

/**
 * The slope of the glass at a point: how far it leans across ([out] 0) and down ([out] 1).
 *
 * The surface is a few slow swells laid over one another and folded a little by the first of
 * them, which is what makes it look poured rather than corrugated. It is one function of the
 * place, so neighbouring points always agree and there is no edge anywhere on the sheet.
 */
internal fun glassSlope(x: Float, y: Float, t: Float, out: FloatArray) {
    val foldX = 0.34f * sin(y * 2.3f + t * 0.17f) + 0.16f * sin(x * 3.1f - t * 0.13f)
    val foldY = 0.30f * cos(x * 2.7f - t * 0.15f) + 0.14f * sin(y * 3.7f + t * 0.11f)
    val px = x + foldX
    val py = y + foldY
    val a = cos(px * 4.2f + py * 1.9f + t * 0.21f)
    val b = cos(px * -2.6f + py * 4.6f - t * 0.18f)
    val c = cos(px * 6.4f - py * 5.2f + t * 0.14f)
    out[0] = a * 0.52f - b * 0.34f + c * 0.26f
    out[1] = a * 0.26f + b * 0.54f - c * 0.22f
}

/**
 * Glass: one poured sheet of it over the cover. Light rolls along its swells, the cover's colours
 * run together inside it, and nothing has an outline. The first version was separate panes with
 * drawn edges, which read as a broken window.
 */
internal fun DrawScope.liquidGlass(c: Colors, t: Float, overCover: Boolean, sheet: ShadedSheet, slope: FloatArray) {
    if (!overCover) drawRect(Brush.linearGradient(listOf(c.c0, c.c3, c.c1)))
    if (!ShadedSheet.supported) {
        mesh(c, t, alpha = 0.5f, amplitude = 0.14f)
        sheen(t, c.c4)
        return
    }
    val aspect = size.height / size.width
    val body = if (overCover) 0.46f else 0.78f
    drawIntoCanvas { canvas ->
        sheet.draw(canvas.nativeCanvas, size.width, size.height) { u, v ->
            val y = v * aspect
            glassSlope(u, y, t, slope)
            val sx = slope[0]
            val sy = slope[1]
            // Looking through a slope bends what is behind it: the colour comes from a little
            // further along the way the glass leans.
            val bu = (u + sx * 0.30f).coerceIn(0f, 1f)
            val bv = (v + sy * 0.22f).coerceIn(0f, 1f)
            val w0 = (1f - bu) * (1f - bv)
            val w1 = bu * (1f - bv)
            val w2 = (1f - bu) * bv
            val w3 = bu * bv
            // Lit from the top left.
            val n = 1f / sqrt(1f + 1.7f * (sx * sx + sy * sy))
            val facing = ((-sx * 0.55f - sy * 0.68f) * 1.3f + 0.62f) * n
            val glint = facing.coerceIn(0f, 1f).let { g -> val g2 = g * g; val g4 = g2 * g2; g4 * g4 * g2 }
            val shade = 0.80f + 0.42f * (facing - 0.45f)
            // The far side of a swell catches a little of the fifth colour, like a rim light.
            val rim = (1f - facing).coerceIn(0f, 1f).let { it * it } * 0.34f
            val keep = 1f - rim
            val r = (c.c0.red * w0 + c.c1.red * w1 + c.c2.red * w2 + c.c3.red * w3) * keep + c.c4.red * rim
            val g = (c.c0.green * w0 + c.c1.green * w1 + c.c2.green * w2 + c.c3.green * w3) * keep + c.c4.green * rim
            val b = (c.c0.blue * w0 + c.c1.blue * w1 + c.c2.blue * w2 + c.c3.blue * w3) * keep + c.c4.blue * rim
            val light = glint * 0.58f
            argb(
                body + light * 0.4f,
                r * shade + (1f - r * shade) * light,
                g * shade + (1f - g * shade) * light,
                b * shade + (1f - b * shade) * light
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Comic
// ---------------------------------------------------------------------------------------------

/** Dots across the narrow side of a printed page. */
internal const val ComicDotsAcross = 12f

/**
 * Where a printed dot sits. It takes no time and no music: the dots are printed on the page and
 * stay there. Odd rows are set half a step in, the way a halftone screen is.
 */
internal fun comicDotCentre(col: Int, row: Int, step: Float): Offset =
    Offset((col + if (row and 1 == 1) 0.5f else 0f) * step, row * step * 0.5f)

/** How much ink a dot holds, 0..1: the page's own shading, breathing very slowly where it stands. */
internal fun comicInk(u: Float, v: Float, t: Float): Float {
    // The printed shade: heavier towards the bottom right, like the corner of a comic panel.
    val printed = (u * 0.42f + v * 0.72f).coerceIn(0f, 1f)
    // Two patterns fading in and out in place. Neither travels, so the eye has nothing to follow.
    val breath = sin(u * 4.1f + v * 2.2f) * cos(t * 0.30f) + sin(u * 2.3f - v * 5.1f + 1.2f) * sin(t * 0.23f)
    return (0.12f + printed * 0.62f + breath * 0.15f).coerceIn(0f, 1f)
}

/**
 * Comic: a printed page in the cover's colours. The dots never move; only how much ink each one
 * holds changes, over many seconds.
 */
internal fun DrawScope.comicPage(c: Colors, t: Float) {
    drawRect(
        Brush.linearGradient(
            listOf(lerp(c.c0, Color.White, 0.12f), c.c0, c.c3),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
    )
    val step = size.minDimension / ComicDotsAcross
    val cols = (size.width / step).toInt() + 1
    val rows = (size.height / (step * 0.5f)).toInt() + 1
    for (row in 0..rows) for (col in -1..cols) {
        val at = comicDotCentre(col, row, step)
        val ink = comicInk(at.x / size.width, at.y / size.height, t)
        drawCircle(
            color = lerp(c.c1, c.c2, at.y / size.height),
            radius = step * (0.07f + 0.36f * ink),
            center = at,
            alpha = 0.88f
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Tide
// ---------------------------------------------------------------------------------------------

internal const val TideWaves = 5

/**
 * The height of wave [index]'s edge at [x] (0..1 across), as a share of the screen's height.
 * It rocks where it stands instead of travelling, and [swell] (0..1) lifts it a little.
 */
internal fun tideEdge(index: Int, x: Float, t: Float, swell: Float): Float {
    val rest = 0.50f + index * 0.105f
    val phase = index * 1.7f
    val rock = sin(x * (3.4f + index * 0.45f) + phase) * cos(t * (0.42f - index * 0.03f) + phase) +
        0.55f * sin(x * (6.1f - index * 0.4f) + phase * 2f) * sin(t * (0.31f + index * 0.02f) + phase)
    return rest + rock * 0.024f * (1f + swell * 0.5f) - swell * 0.012f
}

/** Tide: a moon low over the sea, the waves rocking in front of it and the bass lifting them. */
internal fun DrawScope.tide(c: Colors, base: Color, t: Float, bass: Float, high: Float, wave: Path, crest: Stroke) {
    val night = lerp(c.c0, base, 0.45f)
    drawRect(Brush.verticalGradient(0f to lerp(night, base, 0.35f), 0.55f to lerp(c.c1, night, 0.35f), 1f to c.c3))
    val moon = Offset(size.width * 0.72f, size.height * 0.45f)
    val moonR = size.minDimension * 0.20f
    val pale = lerp(c.c4, Color.White, 0.62f)
    drawCircle(
        Brush.radialGradient(
            0f to pale.copy(alpha = 0.42f + high * 0.10f),
            0.4f to pale.copy(alpha = 0.14f),
            1f to pale.copy(alpha = 0f),
            center = moon,
            radius = moonR * 3.2f
        ),
        radius = moonR * 3.2f,
        center = moon
    )
    drawCircle(Brush.verticalGradient(listOf(pale, lerp(pale, c.c4, 0.5f)), moon.y - moonR, moon.y + moonR), moonR, moon)
    val tones = arrayOf(c.c1, c.c0, c.c2, c.c3, c.c0)
    for (i in 0 until TideWaves) {
        wave.rewind()
        wave.moveTo(0f, tideEdge(i, 0f, t, bass) * size.height)
        for (s in 1..TideSteps) {
            val x = s / TideSteps.toFloat()
            wave.lineTo(x * size.width, tideEdge(i, x, t, bass) * size.height)
        }
        // The lit crest, before the body is closed off.
        drawPath(wave, pale, alpha = 0.34f - i * 0.045f, style = crest)
        wave.lineTo(size.width, size.height)
        wave.lineTo(0f, size.height)
        wave.close()
        val tone = lerp(tones[i], base, 0.10f + i * 0.09f)
        val top = (0.46f + i * 0.105f) * size.height
        drawPath(
            wave,
            Brush.verticalGradient(listOf(lerp(tone, pale, 0.16f), tone), startY = top, endY = top + size.height * 0.16f),
            alpha = 0.90f
        )
    }
}

private const val TideSteps = 36
// ---------------------------------------------------------------------------------------------
// Lava lamp
// ---------------------------------------------------------------------------------------------

internal const val LavaBlobs = 8

/** Blob [i] at [t]: across, down (both 0..1 of the width and height) and its radius in widths. */
internal fun lavaBlob(i: Int, t: Float, out: FloatArray) {
    val h = fract(sin(i * 12.9898f) * 43758.547f)
    val g = fract(sin(i * 39.3468f + 4f) * 24634.633f)
    // Up and down in its own column, each in its own time: about half a minute for a round.
    val rise = sin(t * (0.14f + h * 0.10f) + g * Tau)
    out[0] = (i + 0.5f) / LavaBlobs * 0.92f + 0.04f + 0.07f * sin(t * (0.11f + g * 0.09f) + h * Tau)
    out[1] = 0.52f + rise * (0.30f + 0.20f * h)
    out[2] = 0.15f + 0.11f * g
}

/** Lava lamp: soft wax rising and sinking, joining where two pieces meet and parting again. */
internal fun DrawScope.lavaLamp(c: Colors, base: Color, t: Float, sheet: ShadedSheet, blobs: FloatArray, scratch: FloatArray) {
    val top = lerp(c.c3, base, 0.50f)
    val bottom = lerp(c.c0, base, 0.22f)
    drawRect(Brush.verticalGradient(listOf(top, bottom)))
    if (!ShadedSheet.supported) {
        mesh(c, t, alpha = 0.6f, amplitude = 0.26f)
        return
    }
    val aspect = size.height / size.width
    for (i in 0 until LavaBlobs) {
        lavaBlob(i, t, scratch)
        blobs[i * 3] = scratch[0]
        blobs[i * 3 + 1] = scratch[1] * aspect
        blobs[i * 3 + 2] = scratch[2] * scratch[2]
    }
    drawIntoCanvas { canvas ->
        sheet.draw(canvas.nativeCanvas, size.width, size.height) { u, v ->
            val y = v * aspect
            var field = 0f
            var gx = 0f
            var gy = 0f
            var warm = 0f
            for (i in 0 until LavaBlobs) {
                val dx = u - blobs[i * 3]
                val dy = y - blobs[i * 3 + 1]
                val d2 = dx * dx + dy * dy + 0.002f
                val f = blobs[i * 3 + 2] / d2
                field += f
                gx += dx * f / d2
                gy += dy * f / d2
                if (i and 1 == 0) warm += f
            }
            val wax = smooth(0.86f, 1.16f, field)
            // A glow just outside the wax, as a lamp lights the water round it.
            val glow = smooth(0.30f, 1f, field) * 0.34f
            val mix = warm / field
            val len = sqrt(gx * gx + gy * gy) + 0.0001f
            // Rounded: lit on the upper left of every piece, deeper towards its middle.
            val edge = 1f - smooth(1f, 2.6f, field)
            val lit = ((-gx * 0.55f - gy * 0.8f) / len).coerceIn(-1f, 1f) * edge
            val r = c.c1.red * (1f - mix) + c.c4.red * mix
            val g = c.c1.green * (1f - mix) + c.c4.green * mix
            val b = c.c1.blue * (1f - mix) + c.c4.blue * mix
            val up = lit.coerceAtLeast(0f) * 0.42f
            val down = 1f + lit.coerceAtMost(0f) * 0.30f
            argb(
                wax * 0.96f + (1f - wax) * glow,
                (r + (1f - r) * up) * down,
                (g + (1f - g) * up) * down,
                (b + (1f - b) * up) * down
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Orbits
// ---------------------------------------------------------------------------------------------

/** The paths round the middle, each with one ball on it. */
internal const val OrbitCount = OrbitBallCount - 1

/** Where orbit [i]'s ball is round its path, in radians. Never faster than a turn in 11 s. */
internal fun orbitAngle(i: Int, t: Float): Float =
    i * 2.4f + t * orbitWay(i) * (0.56f - i * 0.11f)

private fun orbitWay(i: Int): Float = if (i and 1 == 0) 1f else -1f
private fun orbitTilt(i: Int): Float = 24f + i * 43f

/** Half the width and height of path [i], as shares of the scene's shorter side. */
internal fun orbitReach(i: Int): Size = if (i == 0) Size(0.45f, 0.29f) else Size(0.70f, 0.40f)

/** The radius of ball [i] as a share of the scene's shorter side: 0 is the one in the middle. */
internal fun orbitBallRadius(i: Int): Float = when (i) { 0 -> 0.17f; 1 -> 0.082f; 2 -> 0.068f; else -> 0f }

/** Where ball [i] is at [t], as an offset from the middle in shares of the shorter side. */
internal fun orbitBallPlace(i: Int, t: Float): Offset {
    if (i == 0) return Offset.Zero
    // One past the last waits where the last one is, so a new ball grows out of its own place.
    val path = (i - 1).coerceAtMost(OrbitCount - 1)
    val reach = orbitReach(path)
    val angle = orbitAngle(path, t)
    val x = reach.width * cos(angle)
    val y = reach.height * sin(angle)
    val tilt = orbitTilt(path) * PI.toFloat() / 180f
    return Offset(x * cos(tilt) - y * sin(tilt), x * sin(tilt) + y * cos(tilt))
}

/**
 * Orbits: the next song's cover is the ball in the middle, and the two after it circle round it,
 * each drawing a comet's tail. When the song changes every ball moves up one place.
 */
internal fun DrawScope.orbits(
    c: Colors,
    base: Color,
    t: Float,
    bass: Float,
    thin: Stroke,
    path: Path,
    balls: OrbitBalls
) {
    val centre = Offset(size.width * 0.5f, size.height * 0.5f)
    drawRect(lerp(c.c0, base, 0.62f))
    drawCircle(
        Brush.radialGradient(
            listOf(lerp(c.c3, base, 0.15f), lerp(c.c0, base, 0.62f)),
            center = centre,
            radius = size.maxDimension * 0.62f
        ),
        radius = size.maxDimension * 0.62f,
        center = centre
    )
    val ground = lerp(c.c3, base, 0.35f)
    val ink = againstGround(c, ground)
    val across = size.minDimension
    val shift = balls.shift
    for (i in 0 until OrbitCount) {
        val reach = orbitReach(i)
        val rx = across * reach.width
        val ry = across * reach.height
        rotate(orbitTilt(i), centre) {
            drawOval(ink, Offset(centre.x - rx, centre.y - ry), Size(rx * 2, ry * 2), alpha = 0.22f, style = thin)
            // A ball on its way to a new place leaves its tail behind: it fades in as it arrives.
            cometTail(path, centre, rx, ry, orbitAngle(i, t), orbitWay(i), 1.9f, across * orbitBallRadius(i + 1) * 0.86f, ink, 1f - shift)
        }
    }
    // The middle ball stays where it is, so its tail runs round its own edge.
    val middle = across * orbitBallRadius(0) * (1f + bass * 0.08f)
    val rim = middle * 1.06f
    cometTail(path, centre, rim, rim, t * 0.9f, 1f, 3.6f, middle * 0.13f, ink, 1f - shift)
    drawCircle(ink, middle * 0.13f, Offset(centre.x + rim * cos(t * 0.9f), centre.y + rim * sin(t * 0.9f)), alpha = 0.86f * (1f - shift))
    // Far to near: the middle one is drawn last, over a ball that is still on its way into it.
    for (i in OrbitBallCount - 1 downTo 0) {
        val at = lerp(orbitBallPlace(i, t), orbitBallPlace(i + 1, t), shift)
        val swell = if (i == 0) 1f + bass * 0.08f else 1f
        val radius = across * swell * (orbitBallRadius(i) + (orbitBallRadius(i + 1) - orbitBallRadius(i)) * shift)
        if (radius < 1f) continue
        val tone = when (i) { 0 -> lerp(c.c1, c.c4, 0.5f); 1 -> c.c4; else -> c.c1 }
        val spot = centre + at * across
        when (val cover = balls.cover(i)) {
            null -> ball(tone, spot, radius)
            else -> coverBall(cover, ink, spot, radius, thin)
        }
    }
}

/**
 * A comet's tail along an ellipse: widest at [head], pointed at the far end. A few ribbons of
 * falling length lie over each other, so it fades along its way without a colour of its own per step.
 */
private fun DrawScope.cometTail(
    path: Path,
    centre: Offset,
    rx: Float,
    ry: Float,
    head: Float,
    way: Float,
    length: Float,
    halfWidth: Float,
    ink: Color,
    strength: Float
) {
    if (strength <= 0.01f) return
    for (layer in 0 until TailLayers) {
        val reach = length * (1f - layer * 0.19f)
        path.reset()
        for (k in 0..TailSteps * 2 + 1) {
            val outward = k <= TailSteps
            val along = (if (outward) k else TailSteps * 2 + 1 - k) / TailSteps.toFloat()
            val angle = head - way * reach * along
            val across = halfWidth * (1f - along) * (1f - layer * 0.1f) * if (outward) 1f else -1f
            // Square to the path, so the tail keeps its width where the ellipse bends.
            val nx = cos(angle) * ry
            val ny = sin(angle) * rx
            val n = sqrt(nx * nx + ny * ny).coerceAtLeast(0.001f)
            val x = centre.x + rx * cos(angle) + nx / n * across
            val y = centre.y + ry * sin(angle) + ny / n * across
            if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, ink, alpha = 0.17f * strength)
    }
}

private const val TailLayers = 5
private const val TailSteps = 22

/** A cover on a glass ball: the picture, a light from the upper left, and the shade of its edge. */
private fun DrawScope.coverBall(cover: OrbitCover, ink: Color, at: Offset, radius: Float, rim: Stroke) {
    val scale = radius / cover.radius
    withTransform({
        translate(at.x - cover.centre.x * scale, at.y - cover.centre.y * scale)
        scale(scale, scale, Offset.Zero)
    }) {
        drawCircle(cover.brush, cover.radius, cover.centre)
    }
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = 0.42f),
            0.36f to Color.White.copy(alpha = 0f),
            0.66f to Color.Black.copy(alpha = 0f),
            1f to Color.Black.copy(alpha = 0.46f),
            center = Offset(at.x - radius * 0.36f, at.y - radius * 0.4f),
            radius = radius * 1.56f
        ),
        radius,
        at
    )
    drawCircle(ink, radius, at, alpha = 0.55f, style = rim)
}

/** A glossy ball, lit from the upper left. */
private fun DrawScope.ball(tone: Color, at: Offset, radius: Float) {
    drawCircle(
        Brush.radialGradient(
            0f to lerp(tone, Color.White, 0.78f),
            0.45f to tone,
            1f to lerp(tone, Color.Black, 0.34f),
            center = Offset(at.x - radius * 0.34f, at.y - radius * 0.36f),
            radius = radius * 1.5f
        ),
        radius,
        at
    )
}

// ---------------------------------------------------------------------------------------------
// Stardust
// ---------------------------------------------------------------------------------------------

internal const val Stars = 54

/** Star [i]'s fixed place (0..1 across and down). It takes no time: stars twinkle, never travel. */
internal fun starPlace(i: Int): Offset {
    // The golden ratio spreads them evenly without a grid showing through.
    val x = fract(i * 0.61803f + 0.13f)
    val y = fract(i * 0.75488f + 0.41f)
    return Offset(x, y)
}

/** Star [i]'s brightness at [t], 0..1, with the treble ([high]) lifting it. */
internal fun starLight(i: Int, t: Float, high: Float): Float {
    val h = fract(sin(i * 78.233f) * 43758.547f)
    val own = sin(t * (0.35f + h * 0.55f) + h * Tau) * 0.5f + 0.5f
    return (0.18f + own * own * 0.66f + high * 0.22f * h).coerceIn(0f, 1f)
}

/** Stardust: four-pointed stars over soft clouds of the cover's colour, twinkling with the treble. */
internal fun DrawScope.stardust(c: Colors, base: Color, t: Float, high: Float, star: Path) {
    drawRect(Brush.verticalGradient(listOf(lerp(c.c0, base, 0.66f), lerp(c.c3, base, 0.42f), lerp(c.c1, base, 0.60f))))
    val r = size.maxDimension * 0.42f
    blob(c.c1, 0.16f, 0.30f, r, 0.34f + 0.08f * sin(t * 0.17f))
    blob(c.c2, 0.90f, 0.56f, r, 0.36f + 0.08f * sin(t * 0.14f + 2f))
    blob(c.c4, 0.34f, 0.88f, r * 0.8f, 0.30f + 0.08f * sin(t * 0.19f + 4f))
    val light = if (lerp(c.c3, base, 0.42f).luminanceIsLow()) lerp(c.c4, Color.White, 0.72f) else lerp(c.c4, Color.Black, 0.55f)
    for (i in 0 until Stars) {
        val place = starPlace(i)
        val h = fract(sin(i * 39.3468f) * 24634.633f)
        val glow = starLight(i, t, high)
        val x = place.x * size.width
        val y = place.y * size.height
        // Mostly specks; one in four is a proper four-pointed star.
        if (i % 4 != 0) {
            drawCircle(light, size.minDimension * (0.0035f + 0.0035f * h), Offset(x, y), alpha = glow)
            continue
        }
        val reach = size.minDimension * (0.026f + 0.044f * h) * (0.78f + 0.22f * glow)
        drawCircle(
            Brush.radialGradient(listOf(light.copy(alpha = glow * 0.30f), light.copy(alpha = 0f)), Offset(x, y), reach * 1.2f),
            reach * 1.2f,
            Offset(x, y)
        )
        val pinch = reach * 0.10f
        star.rewind()
        star.moveTo(x, y - reach)
        star.quadraticTo(x + pinch, y - pinch, x + reach, y)
        star.quadraticTo(x + pinch, y + pinch, x, y + reach)
        star.quadraticTo(x - pinch, y + pinch, x - reach, y)
        star.quadraticTo(x - pinch, y - pinch, x, y - reach)
        star.close()
        drawPath(star, light, alpha = glow)
    }
}

private fun Color.luminanceIsLow(): Boolean =
    androidx.core.graphics.ColorUtils.calculateLuminance(toArgb()) < 0.5

/** What a scene keeps between frames, so drawing one allocates nothing it can avoid. */
internal class SceneBuffers {
    val glass by lazy(LazyThreadSafetyMode.NONE) { ShadedSheet(30, 60) }
    val lava by lazy(LazyThreadSafetyMode.NONE) { ShadedSheet(44, 92) }
    val blobs = FloatArray(LavaBlobs * 3)
    val scratch = FloatArray(3)
    val path = Path()
    private var strokeDensity = 0f
    private var thinStroke = Stroke()
    private var trailStroke = Stroke()

    private fun strokesFor(density: Float) {
        if (density == strokeDensity) return
        strokeDensity = density
        thinStroke = Stroke(width = 1.4f * density)
        trailStroke = Stroke(width = 3f * density, cap = androidx.compose.ui.graphics.StrokeCap.Round)
    }

    fun thin(density: Float): Stroke { strokesFor(density); return thinStroke }
    fun trail(density: Float): Stroke { strokesFor(density); return trailStroke }
}
