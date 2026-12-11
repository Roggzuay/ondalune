package io.github.roggzuay.ondalune

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import io.github.roggzuay.ondalune.data.model.EqualizerPreset
import io.github.roggzuay.ondalune.data.model.StreamQuality
import io.github.roggzuay.ondalune.data.recipe.RecipeSound
import io.github.roggzuay.ondalune.ui.screens.SonicLabModalOverlay
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Checks the actual modal's playback-path gate and lazy-list hosting. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EffectsLabHostTest {
    @get:Rule val compose = createComposeRule()

    private fun show(available: Boolean, startAtEffects: Boolean = false) {
        compose.setContent {
            MaterialTheme {
                SonicLabModalOverlay(
                    moodMixes = emptyList(),
                    songAnalysisOn = false,
                    activePreset = EqualizerPreset.FLAT_STUDIO,
                    customBandsDb = List(5) { 0f },
                    streamQuality = StreamQuality("RAW", 0, "Original"),
                    onMobileData = false,
                    onSetStreamQuality = {},
                    onSelectPreset = {},
                    onUpdateBand = { _, _ -> },
                    onPlayMix = {},
                    onEnableSongAnalysis = {},
                    onClose = {},
                    liveSound = RecipeSound(),
                    startAtEffects = startAtEffects,
                    tempoBpm = 120f,
                    effectsAvailable = available,
                    onUpdateLiveSound = {}
                )
            }
        }
    }

    private fun scrollTo(tag: String) {
        compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex) and
            SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performScrollToNode(hasTestTag(tag))
    }

    @Test fun localPlaybackHostsAllEffectsInsteadOfUnavailableNote() {
        show(available = true)
        scrollTo("effect_filter_card")
        compose.onNodeWithTag("effect_filter_card").assertIsDisplayed()
        listOf("echo", "movement", "pan8d", "width", "warmth", "lofi", "punch").forEach {
            compose.onNodeWithTag("effect_${it}_card").assertExists()
        }
        compose.onNodeWithTag("effects_unavailable_note").assertDoesNotExist()
    }

    @Test fun allSoundsEntryStartsAtEffectsWithoutScrolling() {
        show(available = true, startAtEffects = true)
        compose.onNodeWithTag("effect_filter_card").assertIsDisplayed()
    }

    @Test fun unsupportedPlaybackShowsNoteInsteadOfEffects() {
        show(available = false)
        scrollTo("effects_unavailable_note")
        compose.onNodeWithTag("effects_unavailable_note").assertIsDisplayed()
        listOf("filter", "echo", "movement", "pan8d", "width", "warmth", "lofi", "punch").forEach {
            compose.onNodeWithTag("effect_${it}_card").assertDoesNotExist()
        }
    }
}
