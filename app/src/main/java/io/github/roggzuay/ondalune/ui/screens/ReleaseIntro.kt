package io.github.roggzuay.ondalune.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.AppIconVariant
import io.github.roggzuay.ondalune.ui.components.IntroArt
import io.github.roggzuay.ondalune.ui.components.OndaluneBrandEmblem
import io.github.roggzuay.ondalune.ui.components.ReleaseIntroPage
import io.github.roggzuay.ondalune.ui.components.YouTubeSignInState
import io.github.roggzuay.ondalune.ytm.YouTubeMusic
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion

/**
 * A release's news as full pages, the first time an updated Ondalune opens (never on a fresh
 * install). Same frame as [HomeIntro]: a progress bar, Skip, Back and Continue. A YouTube Music
 * sign-in page offers [signInButton]; its Continue reads Later until [youTube] is signed in.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReleaseIntro(
    version: String,
    pages: List<ReleaseIntroPage>,
    onDone: () -> Unit,
    youTube: YouTubeSignInState = YouTubeSignInState(),
    onYouTubeSignIn: (cookies: String) -> Unit = {},
    signInButton: @Composable (onSignedIn: (cookies: String) -> Unit) -> Unit = { YouTubeMusic.SignInButton(it) }
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val reduced = LocalReducedMotion.current
    val progress by animateFloatAsState((page + 1f) / pages.size, label = "releaseIntroProgress")
    BackHandler { if (page > 0) page-- else onDone() }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            // A Surface already keeps touches from what's behind it. No clickable here: that would
            // merge every page into one button for TalkBack.
            .testTag("release_intro")
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.weight(1f))
                TextButton(onClick = onDone, modifier = Modifier.heightIn(min = 48.dp).testTag("release_intro_skip")) { Text("Skip") }
            }
            Text(
                "New in Ondalune $version",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    if (reduced) fadeIn() togetherWith fadeOut()
                    else {
                        val forward = targetState > initialState
                        (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn())
                            .togetherWith(slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut())
                    }
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
                label = "releaseIntroPage"
            ) { index ->
                // Centred on the screen; long text at the largest font size scrolls instead of clipping.
                BoxWithConstraints(Modifier.fillMaxSize().testTag("release_intro_page_$index")) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.verticalScroll(rememberScrollState()).fillMaxWidth().heightIn(min = maxHeight)
                ) {
                    IntroArtwork(pages[index].art)
                    Spacer(Modifier.height(32.dp))
                    Text(
                        pages[index].title,
                        style = MaterialTheme.typography.headlineLargeEmphasized,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        pages[index].body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                    if (pages[index].youTubeSignIn) {
                        Spacer(Modifier.height(24.dp))
                        YouTubeSignInBlock(youTube, onYouTubeSignIn, signInButton)
                    }
                }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (page > 0) {
                    TextButton(onClick = { page-- }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back") }
                }
                Spacer(Modifier.weight(1f))
                // Not signed in on the sign-in page: the same step, as "leave it for later".
                val later = pages[page].youTubeSignIn && !youTube.signedIn
                Button(
                    onClick = { if (page < pages.lastIndex) page++ else onDone() },
                    shapes = ButtonDefaults.shapes(),
                    colors = if (later) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors(),
                    modifier = Modifier.heightIn(min = 52.dp).testTag("release_intro_continue")
                ) {
                    Text(
                        when {
                            later -> "Later"
                            page < pages.lastIndex -> "Continue"
                            else -> "Done"
                        },
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                }
            }
        }
    }
}

/** Signed in, signing in, or the sign-in button with what went wrong last time. */
@Composable
private fun YouTubeSignInBlock(
    state: YouTubeSignInState,
    onSignIn: (cookies: String) -> Unit,
    signInButton: @Composable (onSignedIn: (cookies: String) -> Unit) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            // The dialog closes and the button goes: TalkBack hears what happened instead.
            .semantics { liveRegion = LiveRegionMode.Polite }
            .testTag("release_intro_ytm_sign_in")
    ) {
        when {
            state.signedIn -> Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics(mergeDescendants = true) {}.testTag("release_intro_ytm_signed_in")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Signed in. Your YouTube Music library is on its way.", style = MaterialTheme.typography.bodyLarge)
            }
            state.signingIn -> Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.semantics(mergeDescendants = true) {}.testTag("release_intro_ytm_signing_in")
            ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                Spacer(Modifier.width(12.dp))
                Text("Signing in…", style = MaterialTheme.typography.bodyLarge)
            }
            else -> {
                signInButton(onSignIn)
                state.error?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("release_intro_ytm_error")
                    )
                }
            }
        }
    }
}

@Composable
private fun IntroArtwork(art: IntroArt) {
    if (art == IntroArt.ICON) {
        OndaluneBrandEmblem(size = 160.dp, variant = AppIconVariant.MOONLIGHT)
        return
    }
    val icon: ImageVector = when (art) {
        IntroArt.YOUTUBE_LIBRARY -> Icons.Filled.SmartDisplay
        IntroArt.CATALOG_SEARCH -> Icons.Filled.TravelExplore
        IntroArt.STREAM_ONLY -> Icons.Filled.CloudOff
        IntroArt.YOUTUBE_SIGN_IN -> Icons.Filled.AccountCircle
        else -> Icons.Filled.BugReport
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(160.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.extraLarge)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(72.dp))
    }
}
