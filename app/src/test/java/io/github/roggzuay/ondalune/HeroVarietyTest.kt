package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.HeroLayout
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.ui.screens.hero.heroStyle
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.data.model.HeroVariety
import io.github.roggzuay.ondalune.ui.screens.hero.HeroDeal
import io.github.roggzuay.ondalune.ui.screens.hero.deal
import io.github.roggzuay.ondalune.ui.screens.hero.decodeHeroDeal
import io.github.roggzuay.ondalune.ui.screens.hero.encode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** "A new style with each mix": the same mix keeps its style, the next one always looks different. */
class HeroVarietyTest {
    private val HeroDeal.style get() = layout to shapes

    @Test
    fun sameMixSameStyle() = listOf(0, 47, -9, Int.MIN_VALUE).forEach { key ->
        val first = deal(key, null)
        assertEquals(first, deal(key, first))
    }

    @Test
    fun collisionStepsToNextPair() = listOf(0 to 48, 5 to 53, -1 to 47).forEach { (before, after) ->
        val first = deal(before, null)
        assertEquals("these two keys land on one pair", first.style, deal(after, null).style)
        assertNotEquals(first.style, deal(after, first).style)
    }

    /** A restart reads the stored deal back, so a stepped style is not dealt again as the first one. */
    @Test
    fun aSteppedStyleSurvivesARestart() {
        val stepped = deal(48, deal(0, null))
        assertEquals(stepped, deal(48, decodeHeroDeal(stepped.encode())))
    }

    @Test
    fun everyPairCanBeDealt() =
        assertEquals(48, (0 until 48).map { deal(it, null).style }.toSet().size)

    @Test
    fun encodeDecodeRoundTrip() {
        val deal = HeroDeal(-123456, HeroLayout.BLOOM, HeroShapeSet.PIXEL)
        assertEquals("-123456:BLOOM:PIXEL", deal.encode())
        assertEquals(deal, decodeHeroDeal(deal.encode()))
    }

    @Test
    fun corruptStoredValueIsIgnored() =
        listOf(null, "", "junk", "1:SPIRAL:CLASSIC", "1:ORBIT:NOPE", "x:ORBIT:PIXEL", "1:ORBIT:PIXEL:2", "99999999999:ORBIT:PIXEL")
            .forEach { assertNull(it, decodeHeroDeal(it)) }

    private val eachMix = PlayerCustomizationSettings(heroVariety = HeroVariety.EACH_MIX)

    @Test
    fun aFixedStyleIgnoresTheStoredDeal() {
        val settings = PlayerCustomizationSettings(
            heroLayout = HeroLayout.STACK, heroShapes = HeroShapeSet.SPIKY, heroLast = "7:BLOOM:PIXEL"
        )
        assertEquals(HeroDeal(7, HeroLayout.STACK, HeroShapeSet.SPIKY), heroStyle(settings, 7, hasMix = true))
    }

    @Test
    fun eachMixDealsAndKeepsTheStoredOne() {
        assertEquals(deal(9, null), heroStyle(eachMix, 9, hasMix = true))
        val kept = HeroDeal(9, HeroLayout.BLOOM, HeroShapeSet.PIXEL)
        assertEquals(kept, heroStyle(eachMix.copy(heroLast = kept.encode()), 9, hasMix = true))
    }

    /** Home shows before its songs load, with an empty mix that must not be given a style. */
    @Test
    fun noMixYetKeepsTheLastLook() {
        val last = HeroDeal(9, HeroLayout.BLOOM, HeroShapeSet.PIXEL)
        assertEquals(last, heroStyle(eachMix.copy(heroLast = last.encode()), 1, hasMix = false))
        assertEquals(HeroDeal(1, HeroLayout.SCATTER, HeroShapeSet.CLASSIC), heroStyle(eachMix, 1, hasMix = false))
    }
}
