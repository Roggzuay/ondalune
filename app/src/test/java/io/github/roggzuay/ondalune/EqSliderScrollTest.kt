package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.ui.components.ThumbSlider
import io.github.roggzuay.ondalune.ui.components.startsOnHandle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Scrolling the EQ sheet must not move the EQ. A scroll that began on a slider's track with a
 * little sideways wobble used to grab the slider and drop it where the thumb landed, which is how
 * Bass kept turning up at +4 dB.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EqSliderScrollTest {
    @get:Rule val compose = createComposeRule()
    private var bass by mutableFloatStateOf(0f)

    private fun sheet() = compose.setContent {
        LazyColumn(Modifier.fillMaxSize().testTag("list")) {
            items(2) { Text("row $it", Modifier.fillMaxWidth().height(120.dp)) }
            item { ThumbSlider(bass, { bass = it }, -12f..12f, Modifier.fillMaxWidth().testTag("bass")) }
            items(10) { Text("after $it", Modifier.fillMaxWidth().height(120.dp)) }
        }
    }

    /** A thumb landing on the right of the track, wobbling sideways, then scrolling up. */
    private fun wobblyScrollFrom(fraction: Float) = compose.onNodeWithTag("bass").performTouchInput {
        down(Offset(width * fraction, centerY))
        moveBy(Offset(12f, -4f))
        moveBy(Offset(8f, -3f))
        repeat(20) { moveBy(Offset(1f, -30f)) }
        up()
    }

    @Test fun `a scroll that starts away from the handle leaves the bass alone`() {
        sheet()
        wobblyScrollFrom(0.75f)
        compose.waitForIdle()
        assertEquals(0f, bass, 0.01f)
    }

    @Test fun `a tap away from the handle leaves the bass alone`() {
        sheet()
        compose.onNodeWithTag("bass").performTouchInput { click(Offset(width * 0.85f, centerY)) }
        compose.waitForIdle()
        assertEquals(0f, bass, 0.01f)
    }

    @Test fun `dragging the handle still sets the bass`() {
        sheet()
        compose.onNodeWithTag("bass").performTouchInput {
            down(Offset(centerX, centerY))
            repeat(10) { moveBy(Offset(width * 0.025f, 0f)) }
            up()
        }
        compose.waitForIdle()
        assertTrue("bass was $bass", bass > 4f)
    }

    @Test fun `a slider moved once still takes the next drag from its new handle`() {
        bass = 6f
        sheet()
        compose.onNodeWithTag("bass").performTouchInput {
            down(Offset(width * 0.75f, centerY))
            repeat(10) { moveBy(Offset(-width * 0.025f, 0f)) }
            up()
        }
        compose.waitForIdle()
        assertTrue("bass was $bass", bass < 3f)
        // And a scroll from where the handle used to be does nothing now.
        val after = bass
        wobblyScrollFrom(0.95f)
        compose.waitForIdle()
        assertEquals(after, bass, 0.01f)
    }

    @Test fun `right to left, the handle is looked for on the mirrored side`() {
        bass = 6f
        compose.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl
            ) {
                ThumbSlider(bass, { bass = it }, -12f..12f, Modifier.fillMaxWidth().testTag("bass"))
            }
        }
        // +6 dB sits a quarter of the way in from the right edge, so a touch there drags it.
        compose.onNodeWithTag("bass").performTouchInput {
            down(Offset(width * 0.25f, centerY))
            repeat(10) { moveBy(Offset(width * 0.025f, 0f)) }
            up()
        }
        compose.waitForIdle()
        assertTrue("bass was $bass", bass < 4f)
    }

    @Test fun `TalkBack can still set it`() {
        sheet()
        compose.onNodeWithTag("bass").performSemanticsAction(SemanticsActions.SetProgress) { it(3f) }
        compose.waitForIdle()
        assertEquals(3f, bass, 0.01f)
    }

    @Test fun `the handle is found where the value puts it`() {
        assertTrue(startsOnHandle(500f, 1000f, 0f, -12f..12f, 28f))
        assertTrue(startsOnHandle(527f, 1000f, 0f, -12f..12f, 28f))
        assertFalse(startsOnHandle(530f, 1000f, 0f, -12f..12f, 28f))
        assertTrue(startsOnHandle(990f, 1000f, 12f, -12f..12f, 28f))
        assertTrue(startsOnHandle(5f, 1000f, -20f, -12f..12f, 28f))
        assertTrue("no size yet", startsOnHandle(5f, 0f, 3f, -12f..12f, 28f))
    }
}
