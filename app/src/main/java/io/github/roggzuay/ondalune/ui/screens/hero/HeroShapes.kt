package io.github.roggzuay.ondalune.ui.screens.hero

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.RoundedPolygon
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.ui.theme.PolygonShape

private val LongPill = RoundedCornerShape(50)

/** One shape per polygon: an outline is a path, so a new one for every draw would be thrown away. */
private val polygonShapes = HashMap<RoundedPolygon, Shape>()

private fun RoundedPolygon.asShape(): Shape = polygonShapes.getOrPut(this) { PolygonShape(this) }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val mixedPool by lazy {
    with(MaterialShapes) {
        listOf(
            Circle, Flower, Clover4Leaf, Puffy, Sunny, Burst, Pentagon, Diamond, Gem, Arch, Cookie6Sided,
            Cookie9Sided, SoftBurst, Oval, Slanted, Triangle, PixelCircle, VerySunny, Square, Pill
        )
    }
}

/** The ones that still look right stretched to a long piece. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val mixedLong by lazy { listOf(LongPill, MaterialShapes.Oval.asShape(), MaterialShapes.Slanted.asShape(), MaterialShapes.Square.asShape()) }

/** The shape a piece is cut into. MIXED picks by the piece's place and the mix, so one mix keeps its shapes. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun HeroShapeSet.shapeFor(role: HeroRole, variant: Int, index: Int, mixKey: Int): Shape = with(MaterialShapes) {
    fun pick(round: RoundedPolygon, long: RoundedPolygon, accent: RoundedPolygon, big: RoundedPolygon) = when (role) {
        HeroRole.ROUND -> round
        HeroRole.LONG -> long
        HeroRole.ACCENT -> accent
        HeroRole.BIG -> big
    }.asShape()
    when (this@shapeFor) {
        HeroShapeSet.CLASSIC -> when (role) {
            HeroRole.ROUND, HeroRole.BIG -> CircleShape
            HeroRole.LONG -> LongPill
            HeroRole.ACCENT -> (if (variant == 0) Cookie6Sided else Cookie9Sided).asShape()
        }
        HeroShapeSet.PETALS -> pick(Flower, Oval, Clover4Leaf, Puffy)
        HeroShapeSet.SPIKY -> pick(Sunny, Slanted, Burst, VerySunny)
        HeroShapeSet.GEOMETRIC -> pick(Pentagon, Pill, if (variant == 0) Diamond else Triangle, Square)
        HeroShapeSet.PIXEL -> pick(PixelCircle, Square, PixelTriangle, PixelCircle)
        HeroShapeSet.MIXED ->
            if (role == HeroRole.LONG) mixedLong[Math.floorMod(mixKey + index, mixedLong.size)]
            else mixedPool[Math.floorMod(mixKey * 31 + index * 7, mixedPool.size)].asShape()
    }
}

/** The play button at rest, and what it squishes into while pressed. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun HeroShapeSet.buttonMorph(): Pair<RoundedPolygon, RoundedPolygon> = with(MaterialShapes) {
    when (this@buttonMorph) {
        HeroShapeSet.CLASSIC, HeroShapeSet.MIXED -> Circle to Cookie9Sided
        HeroShapeSet.PETALS -> Circle to Flower
        HeroShapeSet.SPIKY -> Circle to SoftBurst
        HeroShapeSet.GEOMETRIC -> Circle to Gem
        HeroShapeSet.PIXEL -> Square to PixelCircle
    }
}
