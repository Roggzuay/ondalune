package io.github.roggzuay.ondalune.ui.screens.hero

import io.github.roggzuay.ondalune.data.model.HeroLayout
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.data.model.HeroVariety
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings

/** The hero style one mix was given, kept so the mix still looks the same after a restart. */
data class HeroDeal(val mixKey: Int, val layout: HeroLayout, val shapes: HeroShapeSet)

fun HeroDeal.encode(): String = "$mixKey:$layout:$shapes"

/** The stored deal, or null when it isn't one this version can read. */
fun decodeHeroDeal(text: String?): HeroDeal? {
    val parts = text?.split(':')?.takeIf { it.size == 3 } ?: return null
    return HeroDeal(
        mixKey = parts[0].toIntOrNull() ?: return null,
        layout = HeroLayout.entries.find { it.name == parts[1] } ?: return null,
        shapes = HeroShapeSet.entries.find { it.name == parts[2] } ?: return null
    )
}

/** The style for [mixKey]: [last] while the mix is the same, otherwise one that differs from it. */
fun deal(mixKey: Int, last: HeroDeal?): HeroDeal {
    if (last?.mixKey == mixKey) return last
    val sets = HeroShapeSet.entries
    val count = HeroLayout.entries.size * sets.size
    fun pair(i: Int) = HeroDeal(mixKey, HeroLayout.entries[i / sets.size], sets[i % sets.size])
    val index = Math.floorMod(mixKey, count)
    val first = pair(index)
    return if (first.layout == last?.layout && first.shapes == last.shapes) pair((index + 1) % count) else first
}

/**
 * The style to draw for the mix named [mixKey]: the chosen one, or the one that mix was given.
 * [hasMix] is false until Home's songs load; nothing is given out then, so it keeps the last look.
 */
fun heroStyle(settings: PlayerCustomizationSettings, mixKey: Int, hasMix: Boolean): HeroDeal {
    val chosen = HeroDeal(mixKey, settings.heroLayout, settings.heroShapes)
    if (settings.heroVariety == HeroVariety.FIXED) return chosen
    val last = decodeHeroDeal(settings.heroLast)
    return if (hasMix) deal(mixKey, last) else last ?: chosen
}
