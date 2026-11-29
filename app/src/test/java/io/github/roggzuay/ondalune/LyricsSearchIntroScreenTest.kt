package io.github.roggzuay.ondalune

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.roggzuay.ondalune.ui.screens.LyricsSearchIntro
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The lyric-search intro: its pages, the switch it offers, and the ways out of it. */
@RunWith(RobolectricTestRunner::class)
// A phone-sized window: Robolectric's default 320x470dp is shorter than any real phone.
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
class LyricsSearchIntroScreenTest {
    @get:Rule val compose = createComposeRule()

    private var done = false
    private var indexing = false

    private fun show() {
        compose.setContent {
            var checked by remember { mutableStateOf(indexing) }
            MaterialTheme {
                LyricsSearchIntro(
                    indexServerLyrics = checked,
                    onIndexServerLyricsChange = { checked = it; indexing = it },
                    onDone = { done = true }
                )
            }
        }
    }

    @Test fun `the last page offers the switch, off until it is tapped`() {
        show()
        compose.onNodeWithText("Search the line, not the title").assertExists()
        compose.onNodeWithTag("lyric_intro_switch").assertDoesNotExist()

        compose.onNodeWithTag("lyric_intro_continue").performClick()
        compose.onNodeWithTag("lyric_intro_continue").performClick()

        compose.onNodeWithText("Collect the rest").assertExists()
        compose.onNodeWithTag("lyric_intro_switch").performScrollTo().assertIsOff()
        compose.onNodeWithTag("lyric_intro_switch").performScrollTo().performClick()
        compose.onNodeWithTag("lyric_intro_switch").assertIsOn()
        assertTrue(indexing)

        assertFalse(done)
        compose.onNodeWithTag("lyric_intro_continue").performClick()
        assertTrue(done)
    }

    @Test fun `skipping leaves without switching anything on`() {
        show()
        compose.onNodeWithTag("lyric_intro_skip").performClick()
        assertTrue(done)
        assertFalse(indexing)
    }

    private val descriptions = listOf(
        "A search for a remembered line, and the song it belongs to appearing under Lyrics",
        "A song's lyrics on the playing screen, the line being sung picked out, labelled with where they came from",
        "The switch for collecting your server's lyrics turning on in Settings"
    )

    @Test fun `every page describes its recording for a screen reader`() {
        show()
        repeat(3) { page ->
            compose.onNodeWithTag("lyric_intro_demo", useUnmergedTree = true).assertExists()
            compose.onNodeWithContentDescription(descriptions[page], useUnmergedTree = true).assertExists()
            if (page < 2) compose.onNodeWithTag("lyric_intro_continue").performClick()
        }
    }
}
