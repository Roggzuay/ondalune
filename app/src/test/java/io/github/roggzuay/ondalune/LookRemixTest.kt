package io.github.roggzuay.ondalune

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.look.LookApplier
import io.github.roggzuay.ondalune.data.look.LookCodec
import io.github.roggzuay.ondalune.data.look.LookRemix
import io.github.roggzuay.ondalune.data.look.LookResult
import io.github.roggzuay.ondalune.data.look.LookSection
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.ui.theme.buildOndaluneColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LookRemixTest {
    private val now = PlayerCustomizationSettings()
    private val seeds = 0L until 500L

    @Test fun sameSeedDealsTheSameLookAndSeedsDiffer() {
        assertEquals(LookRemix.roll(now, emptySet(), 7), LookRemix.roll(now, emptySet(), 7))
        assertTrue(seeds.map { LookRemix.roll(now, emptySet(), it).copy(id = "", name = "") }.toSet().size > 490)
        assertEquals(LookRemix.Moods.map { it.name }.toSet(), seeds.map { LookRemix.roll(now, emptySet(), it).name }.toSet())
    }

    @Test fun lockedPartsAreLeftOutAndDoNotChangeTheOthers() {
        for (section in LookRemix.Reels) {
            val free = LookRemix.roll(now, emptySet(), 42)
            val held = LookRemix.roll(now, setOf(section), 42)
            assertEquals(LookRemix.Reels.toSet() - section, held.sections)
            assertEquals(LookApplier.apply(LookApplier.apply(now, free), LookApplier.capture(now, held.id, "x"), setOf(section)), LookApplier.apply(now, held))
        }
        assertTrue(LookRemix.roll(now, LookRemix.Reels.toSet(), 42).sections.isEmpty())
    }

    @Test fun habitsAreNeverDealt() {
        for (seed in seeds) {
            val after = LookApplier.apply(now, LookRemix.roll(now, emptySet(), seed))
            assertEquals(now.themeMode, after.themeMode)
            assertEquals(now.motionStyle, after.motionStyle)
            assertEquals(now.hapticWobbleButtons, after.hapticWobbleButtons)
            assertEquals(now.navigationLayout, after.navigationLayout)
            assertEquals(now.homeSections, after.homeSections)
            assertEquals(now.pages.copy(album = after.pages.album), after.pages)
            assertNull(LookRemix.roll(now, emptySet(), seed).navigation)
        }
    }

    @Test fun aSpinIsAlwaysSeen() {
        for (seed in seeds) {
            val after = LookApplier.apply(now, LookRemix.roll(now, emptySet(), seed))
            assertNotEquals(now.headerFont, after.headerFont)
            assertNotEquals(now.heroLayout, after.heroLayout)
            assertNotEquals(now.playerBackgroundStyle, after.playerBackgroundStyle)
        }
    }

    @Test fun everyDealSurvivesAThemeFile() {
        for (seed in seeds) {
            val look = LookRemix.roll(now, emptySet(), seed)
            val back = LookCodec.decode(LookCodec.encode(look))
            assertTrue("seed $seed: $back", back is LookResult.Ok)
            assertEquals(LookApplier.apply(now, look), LookApplier.apply(now, (back as LookResult.Ok).look))
        }
    }

    @Test fun hueWheelGivesTheRightColours() {
        assertEquals("#FF0000", LookRemix.hex(0, 1f, 0.5f))
        assertEquals("#00FF00", LookRemix.hex(120, 1f, 0.5f))
        assertEquals("#0000FF", LookRemix.hex(240, 1f, 0.5f))
        assertEquals("#FF00FF", LookRemix.hex(300, 1f, 0.5f))
        assertEquals("#FFFFFF", LookRemix.hex(359, 1f, 1f))
    }

    @Test fun textStaysReadableInEveryDealLightAndDark() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        for (seed in seeds) for (dark in listOf(true, false)) {
            val colours = LookRemix.roll(now, emptySet(), seed).colors!!
            val s = buildOndaluneColorScheme(context, colours.seed, dark, false, colours.palette!!, 0.0)
            for ((name, text, on) in listOf(
                Triple("surface", s.onSurface, s.surface), Triple("quiet", s.onSurfaceVariant, s.surface),
                Triple("primary", s.onPrimary, s.primary), Triple("container", s.onPrimaryContainer, s.primaryContainer),
                Triple("secondary", s.onSecondaryContainer, s.secondaryContainer), Triple("tertiary", s.onTertiaryContainer, s.tertiaryContainer)
            )) assertTrue("seed $seed dark=$dark $name ${contrast(text, on)}", contrast(text, on) >= 4.5f)
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val (low, high) = listOf(a.luminance(), b.luminance()).sorted()
        return (high + 0.05f) / (low + 0.05f)
    }
}
