package io.github.roggzuay.ondalune.ui.screens

import io.github.roggzuay.ondalune.data.model.deviceWord
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.decode.BitmapFactoryDecoder
import coil.request.ImageRequest
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion

/**
 * One page of the lyric-search intro: what to look at, and what it says.
 *
 * [demo] is a short recording of the feature in Ondalune's own demo library, played in a loop;
 * [spoken] is what it shows, for anyone who can't see it.
 */
private data class LyricIntroPage(
    val title: String,
    val body: String,
    val demo: String,
    val spoken: String,
    val icon: ImageVector
)

private val lyricIntroPages = listOf(
    LyricIntroPage(
        title = "Search the line, not the title",
        body = "Type words you remember from a song and Ondalune brings up the song they belong to, with the line it found underneath.",
        demo = "lyric-search-find.gif",
        spoken = "A search for a remembered line, and the song it belongs to appearing under Lyrics",
        icon = Icons.Filled.Search
    ),
    LyricIntroPage(
        title = "The words it already has",
        body = "Songs stored on this $deviceWord bring their lyrics with them. Songs on your server bring theirs the first time you play them, and they stay for searching and for playing offline.",
        demo = "lyric-search-play.gif",
        spoken = "A song's lyrics on the playing screen, the line being sung picked out, labelled with where they came from",
        icon = Icons.Filled.FormatQuote
    ),
    LyricIntroPage(
        title = "Collect the rest",
        body = "Turn this on and Ondalune asks your server for the words of the songs you haven't played, a song at a time in the background, so search can find any of them. Only your server is asked, and you can stop it whenever you like.",
        demo = "lyric-search-collect.gif",
        spoken = "The switch for collecting your server's lyrics turning on in Settings",
        icon = Icons.Filled.CloudDownload
    )
)

/**
 * "Search the line, not the title", shown once: what lyric search can find, where the words come
 * from, and the switch that goes and gets the rest from your own server. Skip, Back and Continue,
 * with the bar showing how far along it is.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LyricsSearchIntro(
    indexServerLyrics: Boolean,
    onIndexServerLyricsChange: (Boolean) -> Unit,
    onDone: () -> Unit
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val reduced = LocalReducedMotion.current
    val progress by animateFloatAsState((page + 1f) / lyricIntroPages.size, label = "lyricIntroProgress")
    BackHandler { if (page > 0) page-- else onDone() }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            // Swallow touches so nothing behind the intro reacts.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .testTag("lyric_intro")
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.weight(1f))
                TextButton(onClick = onDone, modifier = Modifier.heightIn(min = 48.dp).testTag("lyric_intro_skip")) { Text("Skip") }
            }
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
                label = "lyricIntroPage"
            ) { index ->
                val shown = lyricIntroPages[index]
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    // Scrolls on a short screen or at the largest text sizes, so the switch on the
                    // last page is always reachable.
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                ) {
                    LyricIntroDemo(shown)
                    Spacer(Modifier.height(28.dp))
                    Text(
                        shown.title,
                        style = MaterialTheme.typography.headlineLargeEmphasized,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        shown.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 460.dp)
                    )
                    if (index == lyricIntroPages.lastIndex) {
                        Spacer(Modifier.height(24.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .widthIn(max = 460.dp)
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.large)
                                // One handler for the whole row. A clickable row around a switch
                                // that is also clickable gives the same tap two owners, and which
                                // of them wins is down to timing: the switch went on and straight
                                // back off again on a slower device.
                                .toggleable(
                                    value = indexServerLyrics,
                                    onValueChange = onIndexServerLyricsChange,
                                    role = Role.Switch
                                )
                                .testTag("lyric_intro_switch")
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text(
                                "Collect my server's lyrics",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(checked = indexServerLyrics, onCheckedChange = null)
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (page > 0) {
                    TextButton(onClick = { page-- }, modifier = Modifier.heightIn(min = 48.dp)) { Text("Back") }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { if (page < lyricIntroPages.lastIndex) page++ else onDone() },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.heightIn(min = 52.dp).testTag("lyric_intro_continue")
                ) {
                    Text(
                        if (page < lyricIntroPages.lastIndex) "Continue" else "Done",
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                }
            }
        }
    }
}

/**
 * The page's recording, looping inside a rounded frame. With reduced motion on it is decoded
 * without the GIF decoder, which leaves the first frame standing still. The page's icon fills the
 * frame until the recording is decoded, and stays if it can't be.
 */
@Composable
private fun LyricIntroDemo(page: LyricIntroPage, modifier: Modifier = Modifier) {
    val reduced = LocalReducedMotion.current
    var loaded by remember(page.demo) { mutableStateOf(false) }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            // A phone-shaped frame, sized by height so a wide screen doesn't make it a tower.
            .height(264.dp)
            .aspectRatio(0.62f)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .testTag("lyric_intro_demo")
    ) {
        if (!loaded) {
            Icon(
                page.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(64.dp)
            )
        }
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data("file:///android_asset/intro/${page.demo}")
                .apply { if (reduced) decoderFactory(BitmapFactoryDecoder.Factory()) }
                .build(),
            contentDescription = page.spoken,
            contentScale = ContentScale.Crop,
            onState = { loaded = it is AsyncImagePainter.State.Success },
            modifier = Modifier.fillMaxSize()
        )
    }
}
