package io.github.roggzuay.ondalune

import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.roggzuay.ondalune.ui.components.YouTubeSignInState
import io.github.roggzuay.ondalune.ui.components.releaseIntroPages
import io.github.roggzuay.ondalune.ui.screens.ReleaseIntro
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The 2.2 intro's YouTube Music page: sign in there, or leave it for later. A stand-in button
 * replaces Google's sign-in, so nothing here ever reaches Google.
 */
@RunWith(RobolectricTestRunner::class)
// A phone's screen: Robolectric's default is shorter than any phone, and the page would scroll.
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class ReleaseIntroSignInTest {
    @get:Rule val compose = createComposeRule()

    private val pages = releaseIntroPages("2.2", youTube = true)!!
    private val signInPage = pages.indexOfFirst { it.youTubeSignIn }
    private val signIns = mutableListOf<String>()
    private var done = 0
    private var state by mutableStateOf(YouTubeSignInState())

    private fun show() {
        compose.setContent {
            MaterialTheme {
                ReleaseIntro(
                    "2.2", pages, onDone = { done++ },
                    youTube = state,
                    onYouTubeSignIn = { signIns += it },
                    signInButton = { onSignedIn ->
                        Button(onClick = { onSignedIn("stand-in cookies") }, modifier = Modifier.testTag("stand_in_sign_in")) {
                            Text("Sign in to YouTube Music")
                        }
                    }
                )
            }
        }
        repeat(signInPage) { compose.onNodeWithTag("release_intro_continue").performClick() }
        compose.waitForIdle()
        compose.onNodeWithTag("release_intro_page_$signInPage").assertIsDisplayed()
    }

    @Test
    fun `the page offers to sign in, with Later instead of Continue`() {
        show()
        compose.onNodeWithTag("stand_in_sign_in").assertIsDisplayed()
        compose.onNodeWithText("Later").assertIsDisplayed()
        compose.onNodeWithText("Settings → Music sources", substring = true).assertIsDisplayed()
    }

    @Test
    fun `Later moves on without signing in`() {
        show()
        compose.onNodeWithText("Later").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("release_intro_page_${signInPage + 1}").assertIsDisplayed()
        assertEquals(emptyList<String>(), signIns)
        assertEquals(0, done)
    }

    @Test
    fun `signing in hands over the cookies and stays on the page`() {
        show()
        compose.onNodeWithTag("stand_in_sign_in").performClick()
        compose.waitForIdle()
        assertEquals(listOf("stand-in cookies"), signIns)
        compose.onNodeWithTag("release_intro_page_$signInPage").assertIsDisplayed()
    }

    @Test
    fun `while signing in it says so, and the button waits`() {
        show()
        state = YouTubeSignInState(signingIn = true)
        compose.waitForIdle()
        compose.onNodeWithTag("release_intro_ytm_signing_in").assertIsDisplayed()
        compose.onNodeWithTag("stand_in_sign_in").assertDoesNotExist()
    }

    @Test
    fun `a failed sign-in shows why and offers the button again`() {
        show()
        state = YouTubeSignInState(error = "Google said no")
        compose.waitForIdle()
        compose.onNodeWithTag("release_intro_ytm_error").assertTextEquals("Google said no")
        compose.onNodeWithTag("stand_in_sign_in").assertIsDisplayed()
        compose.onNodeWithText("Later").assertIsDisplayed()
    }

    @Test
    fun `once signed in it says so and Later becomes Continue`() {
        show()
        state = YouTubeSignInState(signedIn = true)
        compose.waitForIdle()
        compose.onNodeWithTag("release_intro_ytm_signed_in").assertIsDisplayed()
        compose.onNodeWithTag("stand_in_sign_in").assertDoesNotExist()
        compose.onNodeWithText("Later").assertDoesNotExist()
        compose.onNodeWithText("Continue").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("release_intro_page_${signInPage + 1}").assertIsDisplayed()
    }

    @Test
    fun `the other pages keep Continue`() {
        compose.setContent { MaterialTheme { ReleaseIntro("2.2", pages, onDone = {}) } }
        compose.onNodeWithText("Continue").assertIsDisplayed()
        compose.onNodeWithText("Later").assertDoesNotExist()
    }
}
