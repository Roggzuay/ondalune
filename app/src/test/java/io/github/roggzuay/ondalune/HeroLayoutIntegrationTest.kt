package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import io.github.roggzuay.ondalune.data.model.HeroLayout
import io.github.roggzuay.ondalune.data.model.HeroShapeSet
import io.github.roggzuay.ondalune.data.model.HeroVariety
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.ui.screens.LookActions
import io.github.roggzuay.ondalune.ui.screens.YourMixHero
import io.github.roggzuay.ondalune.ui.screens.hero.HomeHero
import io.github.roggzuay.ondalune.ui.screens.hero.arrangement
import io.github.roggzuay.ondalune.ui.screens.hero.deal
import io.github.roggzuay.ondalune.ui.screens.hero.encode
import io.github.roggzuay.ondalune.ui.screens.hero.resolve
import io.github.roggzuay.ondalune.ui.screens.mixKey
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelves
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** The Your Mix hero drawn from its layouts: the same pieces as ever by default, and any other on request. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp")
class HeroLayoutIntegrationTest {
    @get:Rule val compose = createComposeRule()

    private var shelves by mutableStateOf(mixOf(8))
    private var layout by mutableStateOf(HeroLayout.SCATTER)
    private var shapes by mutableStateOf(HeroShapeSet.CLASSIC)
    private var plays = 0
    private var opened = 0

    private fun show(reduced: Boolean = false, preview: Boolean = false) = compose.setContent {
        CompositionLocalProvider(LocalReducedMotion provides reduced) {
            MaterialTheme {
                YourMixHero(
                    shelves = shelves,
                    onPlay = { plays++; null },
                    onNewMix = {},
                    onMakeAMix = {},
                    onOpenPlayer = { opened++ },
                    layout = layout,
                    shapes = shapes,
                    preview = preview
                )
            }
        }
    }

    private fun pieces(prefix: String = "") = (0..9).takeWhile {
        compose.onAllNodesWithTag("${prefix}hero_piece_$it").fetchSemanticsNodes().isNotEmpty()
    }.size

    private fun bounds(tag: String): DpRect = compose.onNodeWithTag(tag).getBoundsInRoot()

    @Test
    fun everyLayoutDrawsItsPiecesInEveryShapeSet() {
        show()
        HeroLayout.entries.forEach { l ->
            HeroShapeSet.entries.forEach { s ->
                layout = l
                shapes = s
                compose.waitForIdle()
                assertEquals("$l $s", l.pieceCount, pieces())
            }
        }
    }

    @Test
    fun scatterClassicStillFive() {
        show()
        assertEquals(5, pieces())
    }

    /** The hero as it was drawn before it had layouts, piece by piece: x, y, width, height, sway, tilt. */
    private fun assertTodaysBounds(window: Float) {
        show()
        compose.waitForIdle()
        val fullWidth = window - 40f
        val wide = fullWidth >= 600f
        val w = if (wide) minOf(fullWidth * 0.58f, 470f) else fullWidth
        val left = 20f + fullWidth - w
        val rise = if (wide) 200f else 0f
        listOf(
            listOf(left, 250f - rise, 104f, 104f, 1.4f, 0f),
            listOf(left + w * 0.14f, 300f - rise, w * 0.78f, 168f, 0f, -36f),
            listOf(left + w * 0.66f, 236f - rise, 70f, 70f, 2.2f, 0f),
            listOf(left + w - 136f, 404f - rise, 132f, 132f, 3.1f, 0f),
            listOf(left + 4f, 420f - rise, 96f, 96f, 4.4f, 0f)
        ).forEachIndexed { i, (x, y, width, height, sway, tilt) ->
            val angle = Math.toRadians((sin(sway) * 3f + tilt).toDouble())
            val boxWidth = width * abs(cos(angle)) + height * abs(sin(angle))
            val boxHeight = width * abs(sin(angle)) + height * abs(cos(angle))
            val centreX = x + width / 2
            val centreY = y + height / 2 + sin(sway) * 7f
            val actual = bounds("hero_piece_$i")
            assertEquals("left of $i", centreX - boxWidth / 2, actual.left.value.toDouble(), 1.0)
            assertEquals("right of $i", centreX + boxWidth / 2, actual.right.value.toDouble(), 1.0)
            assertEquals("top of $i", centreY - boxHeight / 2, actual.top.value.toDouble(), 1.0)
            assertEquals("bottom of $i", centreY + boxHeight / 2, actual.bottom.value.toDouble(), 1.0)
        }
    }

    private operator fun <T> List<T>.component6() = this[5]

    @Test
    fun scatterClassicMatchesTodaysBounds() = assertTodaysBounds(411f)

    @Test
    @Config(qualifiers = "w900dp-h1000dp")
    fun scatterClassicMatchesTodaysBoundsOnATablet() = assertTodaysBounds(900f)

    @Test
    @Config(qualifiers = "w360dp-h800dp")
    fun orbitBoundsInsideHeroBox() {
        layout = HeroLayout.ORBIT
        shapes = HeroShapeSet.PETALS
        show()
        compose.waitForIdle()
        val hero = bounds("home_your_mix")
        repeat(6) {
            val piece = bounds("hero_piece_$it")
            assertTrue("$it: $piece in $hero", piece.left >= hero.left && piece.right <= hero.right)
            assertTrue("$it: $piece in $hero", piece.top >= hero.top && piece.bottom <= hero.bottom)
        }
    }

    @Test
    fun fewerCoversThanPiecesRepeats() {
        shelves = mixOf(3)
        layout = HeroLayout.CONFETTI
        show()
        assertEquals(8, pieces())
    }

    /** A layout with more pieces than today's five must still finish its entrance, down to the last one. */
    @Test
    fun everyPieceArrivesAtFullSize() {
        show()
        HeroLayout.entries.filter { it != HeroLayout.SCATTER }.forEach { l ->
            layout = l
            compose.waitForIdle()
            l.arrangement().pieces.forEachIndexed { i, piece ->
                val rect = piece.resolve(371.dp, 20.dp)
                val angle = Math.toRadians((sin(piece.sway) * 3f + rect.rotation).toDouble())
                val least = rect.width.value * abs(cos(angle)) + rect.height.value * abs(sin(angle))
                assertTrue("$l piece $i", bounds("hero_piece_$i").width.value >= least - 1f)
            }
        }
    }

    @Test
    fun noCoversAtAllStillDraws() {
        shelves = HomeShelves()
        layout = HeroLayout.MOSAIC
        show()
        assertEquals(6, pieces())
    }

    /** The entrance grows each piece from 0.6 of its size, so a small piece is one that is popping in. */
    private fun assertReplays(tag: String, replay: () -> Unit, expected: Boolean) {
        compose.waitForIdle()
        val settled = bounds(tag).width
        compose.mainClock.autoAdvance = false
        replay()
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(48)
        val during = bounds(tag).width
        if (expected) assertTrue("$during of $settled", during < settled * 0.9f)
        else assertEquals(settled.value, during.value, 0.5f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(settled.value, bounds(tag).width.value, 0.5f)
    }

    @Test
    fun newMixReplaysEntrance() {
        show()
        assertReplays("hero_piece_0", { shelves = mixOf(8, "b") }, expected = true)
    }

    @Test
    fun theRestOfHomeChangingDoesNotReplay() {
        show()
        assertReplays("hero_piece_0", { shelves = shelves.copy(mostPlayed = mixOf(2, "m").yourMix) }, expected = false)
    }

    @Test
    fun reducedMotionNoReplay() {
        show(reduced = true)
        assertReplays("hero_piece_0", { shelves = mixOf(8, "b") }, expected = false)
    }

    @Test
    fun tapOnAPieceStillPlays() {
        show()
        compose.onNodeWithTag("hero_piece_0").performClick()
        compose.waitForIdle()
        assertEquals(1 to 1, plays to opened)
    }

    @Test
    fun tapOnTheButtonStillPlays() {
        show()
        compose.onNodeWithTag("home_your_mix_play").performClick()
        compose.waitForIdle()
        assertEquals(1 to 1, plays to opened)
    }

    @Test
    fun previewNeverLaunches() {
        show(preview = true)
        assertReplays(
            "preview_hero_piece_0",
            { compose.onNodeWithTag("preview_your_mix_play").performClick() },
            expected = true
        )
        compose.onNodeWithTag("preview_hero_piece_0").performClick()
        compose.waitForIdle()
        assertEquals(0 to 0, plays to opened)
        compose.onAllNodesWithTag("your_mix_new_mix").assertCountEquals(0)
        assertEquals(0, pieces())
    }

    @Test
    fun eachMixSavesOncePerMixAndNeverForNone() {
        val saved = mutableListOf<String>()
        var settings by mutableStateOf(PlayerCustomizationSettings(heroVariety = HeroVariety.EACH_MIX))
        shelves = HomeShelves()
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    HomeHero(
                        settings = settings,
                        look = LookActions(setHeroLast = { saved += it; settings = settings.copy(heroLast = it) }),
                        shelves = shelves, onPlay = { null }, onNewMix = {}, onMakeAMix = {}, onOpenPlayer = {}
                    )
                }
            }
        }
        compose.waitForIdle()
        assertEquals(emptyList<String>(), saved)

        shelves = mixOf(8, "a")
        compose.waitForIdle()
        val first = deal(shelves.mixKey, null)
        assertEquals(listOf(first.encode()), saved)
        assertEquals(first.layout.pieceCount, pieces())

        shelves = shelves.copy(mostPlayed = mixOf(2, "m").yourMix)
        compose.waitForIdle()
        shelves = mixOf(8, "b")
        compose.waitForIdle()
        assertEquals(listOf(first.encode(), deal(shelves.mixKey, first).encode()), saved)
        compose.onNodeWithTag("home_your_mix").assertIsDisplayed()
    }
}
