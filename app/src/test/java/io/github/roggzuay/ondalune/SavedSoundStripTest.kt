package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.roggzuay.ondalune.data.model.SoundSnapshot
import io.github.roggzuay.ondalune.data.model.SpeedPitchState
import io.github.roggzuay.ondalune.ui.screens.SavedSoundStrip
import io.github.roggzuay.ondalune.ui.viewmodel.SoundOffer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The "Apply last audio profile?" strip. The question used to vanish after fifteen seconds that
 * started counting while the song was still loading, so it was often gone before anyone saw it.
 * It now stays for the whole song until it is tapped; only the "playing" confirmation fades.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SavedSoundStripTest {
    @get:Rule val compose = createComposeRule()

    private val slowed = SoundSnapshot(speedPitch = SpeedPitchState(speed = 0.80f))
    private var dismissed = 0
    private var applied = 0
    private val glide = mutableFloatStateOf(0f)

    private fun show(initial: SoundOffer) {
        var offer by mutableStateOf<SoundOffer?>(initial)
        compose.setContent {
            MaterialTheme {
                Column {
                    SavedSoundStrip(
                        offer = offer,
                        glide = glide,
                        onApply = { applied++; offer = offer?.copy(applied = true) },
                        onDismiss = { dismissed++; offer = null }
                    )
                }
            }
        }
    }

    @Test
    fun questionStaysForTheWholeSong() {
        show(SoundOffer("t1", slowed, applied = false))
        // Ten minutes: longer than any loading delay and longer than most songs.
        compose.mainClock.advanceTimeBy(600_000L)
        compose.onNodeWithText("Apply last audio profile?").assertIsDisplayed()
        assertEquals(0, dismissed)
    }

    @Test
    fun tappingTheQuestionAppliesTheSound() {
        show(SoundOffer("t1", slowed, applied = false))
        compose.mainClock.advanceTimeBy(60_000L)
        compose.onNodeWithTag("saved_sound_strip").performClick()
        assertEquals(1, applied)
    }

    @Test
    fun confirmationStillFadesAfterFourSeconds() {
        show(SoundOffer("t1", slowed, applied = true))
        compose.mainClock.advanceTimeBy(3_000L)
        assertEquals(0, dismissed)
        compose.mainClock.advanceTimeBy(1_500L)
        compose.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun confirmationAfterATapFadesButTheQuestionBeforeItDidNot() {
        show(SoundOffer("t1", slowed, applied = false))
        compose.mainClock.advanceTimeBy(120_000L)
        assertEquals(0, dismissed)
        compose.onNodeWithTag("saved_sound_strip").performClick()
        // Let the tap's recomposition restart the timer before the clock moves.
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(4_500L)
        compose.waitForIdle()
        assertEquals(1, dismissed)
    }

    @Test
    fun confirmationWaitsForASlideToFinish() {
        glide.floatValue = 0.5f
        show(SoundOffer("t1", slowed, applied = true))
        compose.mainClock.advanceTimeBy(10_000L)
        assertEquals(0, dismissed)
        glide.floatValue = 0f
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(3_000L)
        assertEquals(0, dismissed)
        compose.mainClock.advanceTimeBy(1_500L)
        compose.waitForIdle()
        assertEquals(1, dismissed)
    }
}
