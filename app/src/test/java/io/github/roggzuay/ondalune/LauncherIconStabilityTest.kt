package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.AppIconVariant
import io.github.roggzuay.ondalune.ui.components.LauncherIconGeometry
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A new icon must not lose anyone's chosen one. The saved choice is the enum's name and the
 * launcher shows whichever alias is enabled, so both are pinned to what 2.1.1 shipped.
 */
class LauncherIconStabilityTest {
    private fun file(path: String) = File(path).takeIf { it.isFile } ?: File("app/$path")

    /** Every launcher alias in 2.1.1's manifest, with whether it was on by default. */
    private val aliasesIn211 = linkedMapOf(
        "LauncherAliasDusk" to true,
        "LauncherAliasPaper" to false,
        "LauncherAliasSlate" to false,
        "LauncherAliasGraphite" to false,
        "LauncherAliasTide" to false,
        "LauncherAliasAmethyst" to false,
        "LauncherAliasMoss" to false,
        "LauncherAliasCream" to false,
        "LauncherAliasNight" to false,
        "LauncherAliasPeach" to false,
        "LauncherAliasWine" to false,
    )

    private fun manifestAliases(): Map<String, Boolean> {
        val text = file("src/main/AndroidManifest.xml").readText()
        return Regex("""<activity-alias\s+android:name="\.(\w+)"\s+android:enabled="(true|false)"""")
            .findAll(text).associate { it.groupValues[1] to (it.groupValues[2] == "true") }
    }

    @Test
    fun `every alias from 2_1_1 is still there, with the same default`() {
        val now = manifestAliases()
        aliasesIn211.forEach { (name, enabled) ->
            assertTrue("$name is gone: icons on home screens would vanish", name in now)
            assertEquals("$name changed its default", enabled, now[name])
        }
    }

    @Test
    fun `saved icon choices still name the same variant and alias`() {
        assertEquals(listOf("MOONLIGHT", "PAPER", "SLATE", "GRAPHITE"), AppIconVariant.entries.map { it.name })
        assertEquals(
            listOf("Dusk", "Paper", "Slate", "Graphite").map { "io.github.roggzuay.ondalune.LauncherAlias$it" },
            AppIconVariant.entries.map { it.aliasClassName }
        )
    }

    @Test
    fun `the launch rings and the icon's grooves come from the same numbers`() {
        val bg = file("src/main/res/drawable/ic_launcher_bg_moonlight.xml").readText()
        val radii = Regex("""M([\d.]+),54\.00 A([\d.]+),""").findAll(bg).map { it.groupValues[2].toFloat() }.toList()
        assertEquals(listOf(LauncherIconGeometry.INNER_GROOVE_RADIUS, LauncherIconGeometry.OUTER_GROOVE_RADIUS), radii)
        assertTrue(bg.contains("""android:strokeWidth="${LauncherIconGeometry.GROOVE_STROKE}""""))
        assertTrue(bg.contains("""android:strokeAlpha="${LauncherIconGeometry.GROOVE_ALPHA}""""))
    }

    @Test
    fun `the grooves stay inside the safe zone, so no launcher mask cuts them`() {
        // The adaptive icon's safe zone is a 66-unit circle around the 108-unit viewport's centre.
        assertTrue(LauncherIconGeometry.OUTER_GROOVE_RADIUS + LauncherIconGeometry.GROOVE_STROKE / 2 <= 33f)
        assertTrue(LauncherIconGeometry.INNER_GROOVE_RADIUS - LauncherIconGeometry.GROOVE_STROKE / 2 > LauncherIconGeometry.DISC_RADIUS)
    }

    @Test
    fun `every icon and the themed icon draw the one Lunar O`() {
        val glyphs = listOf("moonlight", "paper", "slate", "graphite").map { "ic_launcher_fg_$it" } + "ic_launcher_monochrome"
        val paths = glyphs.map { name ->
            Regex("""android:pathData="([^"]+)"""").find(file("src/main/res/drawable/$name.xml").readText())!!.groupValues[1]
        }
        assertEquals(1, paths.toSet().size)
    }
}
