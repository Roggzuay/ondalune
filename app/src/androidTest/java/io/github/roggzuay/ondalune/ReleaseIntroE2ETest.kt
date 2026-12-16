package io.github.roggzuay.ondalune

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.roggzuay.ondalune.data.model.AppThemeMode
import io.github.roggzuay.ondalune.ui.components.releaseIntroPages
import io.github.roggzuay.ondalune.ui.screens.ReleaseIntro
import io.github.roggzuay.ondalune.ui.theme.OndaluneExpressiveTheme
import io.github.roggzuay.ondalune.ytm.YouTubeMusic
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The 2.2 pages on a device: every page can be reached, and Done or Skip ends them once. */
@RunWith(AndroidJUnit4::class)
class ReleaseIntroE2ETest {
    @get:Rule val compose = createComposeRule()

    private val pages = releaseIntroPages("2.2")!!

    private fun show(onDone: () -> Unit) = compose.setContent {
        OndaluneExpressiveTheme(seedHex = "#C2410C", themeMode = AppThemeMode.DARK) {
            ReleaseIntro("2.2", pages, onDone)
        }
    }

    @Test
    fun continueWalksEveryPageAndDoneEndsThem() {
        var done = 0
        show { done++ }
        pages.forEachIndexed { i, page ->
            compose.waitForIdle()
            compose.onNodeWithTag("release_intro_page_$i").assertIsDisplayed()
            compose.onNodeWithText(page.title).assertIsDisplayed()
            assertEquals(0, done)
            compose.onNodeWithTag("release_intro_continue").performClick()
        }
        compose.waitForIdle()
        assertEquals(1, done)
    }

    @Test
    fun theGitHubBuildSaysYouTubeSongsAreNotDownloaded() {
        show {}
        if (!YouTubeMusic.AVAILABLE) {
            compose.onNodeWithText("Streamed, never downloaded").assertDoesNotExist()
            return
        }
        repeat(2) { compose.onNodeWithTag("release_intro_continue").performClick(); compose.waitForIdle() }
        compose.onNodeWithText("Streamed, never downloaded").assertIsDisplayed()
    }

    @Test
    fun theGitHubBuildOffersToSignInToYouTubeMusicOrLater() {
        var done = 0
        show { done++ }
        val signInPage = pages.indexOfFirst { it.youTubeSignIn }
        if (!YouTubeMusic.AVAILABLE) {
            assertEquals(-1, signInPage)
            return
        }
        repeat(signInPage) { compose.onNodeWithTag("release_intro_continue").performClick(); compose.waitForIdle() }
        // The real button is only looked at: tapping it would open Google's sign-in.
        compose.onNodeWithTag("ytm_sign_in_button").assertIsDisplayed()
        compose.onNodeWithText("Later").assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("release_intro_page_${signInPage + 1}").assertIsDisplayed()
        assertEquals(0, done)
    }

    @Test
    fun eachPageReadsAsItsOwnTextNotOneBigButton() {
        show {}
        // The title and body are separate nodes TalkBack can step through.
        compose.onNodeWithText(pages[0].title).assertIsDisplayed()
        compose.onNodeWithText(pages[0].body).assertIsDisplayed()
        compose.onNodeWithTag("release_intro").assert(androidx.compose.ui.test.SemanticsMatcher.keyNotDefined(androidx.compose.ui.semantics.SemanticsActions.OnClick))
    }

    @Test
    fun skipEndsThemFromTheFirstPage() {
        var done = 0
        show { done++ }
        compose.onNodeWithTag("release_intro_skip").performClick()
        compose.waitForIdle()
        assertEquals(1, done)
    }

    @Test
    fun the25GuideShowsItsStepsOnEveryPageAndEndsOnce() {
        val guide = releaseIntroPages("2.5")!!
        var done = 0
        compose.setContent {
            OndaluneExpressiveTheme(seedHex = "#C2410C", themeMode = AppThemeMode.DARK) { ReleaseIntro("2.5", guide, { done++ }) }
        }
        // The Ball and Orbits pictures never stop moving, so the clock is passed by hand.
        compose.mainClock.autoAdvance = false
        guide.forEachIndexed { i, page ->
            compose.mainClock.advanceTimeBy(1_000)
            compose.onNodeWithTag("release_intro_page_$i").assertIsDisplayed()
            compose.onNodeWithText(page.title).assertIsDisplayed()
            page.steps.forEach { compose.onNodeWithText(it).assertExists() }
            assertEquals(0, done)
            compose.onNodeWithTag("release_intro_continue").performClick()
            compose.mainClock.advanceTimeBy(1_000)
        }
        compose.waitForIdle()
        assertEquals(1, done)
    }
}
