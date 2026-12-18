package io.github.roggzuay.ondalune

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import io.github.roggzuay.ondalune.data.model.PitchCorrectionMode
import io.github.roggzuay.ondalune.data.model.SpeedPitchState
import io.github.roggzuay.ondalune.ui.screens.SpeedPitchStudioModal
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A vivid palette can make the accent and its container one colour; what is on a chosen card must still show. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-mdpi")
class SelectedCardColourTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun theChosenPitchCardReadsWhenTheAccentMatchesItsContainer() {
        val vivid = Color(0xFFE91E63)
        val chosen = PitchCorrectionMode.entries.first()
        compose.setContent {
            MaterialTheme(lightColorScheme(primary = vivid, primaryContainer = vivid, onPrimaryContainer = Color.White, onSurfaceVariant = vivid)) {
                SpeedPitchStudioModal(
                    state = SpeedPitchState(pitchMode = chosen),
                    onSetSpeed = {}, onSetPitchMode = {}, onSetIndependentSemitones = {}, onSetIndependentPitchRatio = {}, onReset = {}, onClose = {}
                )
            }
        }
        val tag = "pitch_mode_${chosen.name.lowercase()}"
        compose.onNode(hasScrollToNodeAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)).performScrollToNode(hasTestTag(tag))
        compose.waitForIdle()
        val card = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        fun bright(area: Rect): Int {
            var n = 0
            for (x in area.left.toInt() until area.right.toInt()) for (y in area.top.toInt() until area.bottom.toInt())
                if (contrast(card[x, y], vivid) >= 2.5f) n++
            return n
        }
        val w = card.width.toFloat(); val h = card.height.toFloat()
        assertTrue("the note on the left", bright(Rect(16f, h / 2 - 12, 40f, h / 2 + 12)) > 40)
        assertTrue("the tick on the right", bright(Rect(w - 40, h / 2 - 12, w - 16, h / 2 + 12)) > 40)
        assertTrue("the description under the name", bright(Rect(52f, h / 2, w - 44, h - 16)) > 40)
    }

    private fun contrast(a: Color, b: Color): Float {
        val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (hi + .05f) / (lo + .05f)
    }
}
