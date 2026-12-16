package io.github.roggzuay.ondalune.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.SidePanel
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.components.FavouriteHeartIcon

private val SidePanel.icon: ImageVector
    get() = when (this) {
        SidePanel.QUEUE -> Icons.AutoMirrored.Filled.QueueMusic
        SidePanel.LYRICS -> Icons.Filled.Lyrics
        else -> Icons.Filled.Album
    }

/**
 * A tablet's side panel: the playing song, the queue or the lyrics, beside whatever page is open.
 * The icons at its top change which, and the choice stays.
 */
@Composable
internal fun TabletPanel(
    shown: SidePanel,
    onShow: (SidePanel) -> Unit,
    onOpenPlayer: () -> Unit,
    width: Dp,
    ground: Modifier,
    /** It stands at the start of the row, so it clears that edge. */
    onLeft: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable (SidePanel, Modifier) -> Unit
) = Column(
    modifier
        .width(width)
        .fillMaxHeight()
        .windowInsetsPadding(WindowInsets.safeDrawing.only((if (onLeft) WindowInsetsSides.Start else WindowInsetsSides.End) + WindowInsetsSides.Bottom))
        .then(ground)
        .testTag("tablet_panel")
) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        for (choice in SidePanel.entries) if (choice != SidePanel.NONE) {
            val tag = Modifier.semantics { selected = choice == shown }.testTag("panel_${choice.key}")
            if (choice == shown) FilledTonalIconButton({ onShow(choice) }, tag) { Icon(choice.icon, contentDescription = choice.label) }
            else IconButton({ onShow(choice) }, tag) { Icon(choice.icon, contentDescription = choice.label) }
        }
        Spacer(Modifier.weight(1f))
        IconButton(onOpenPlayer, Modifier.testTag("panel_open_player")) { Icon(Icons.Filled.OpenInFull, contentDescription = "Open the player") }
    }
    content(shown, Modifier.weight(1f).fillMaxWidth())
}

/** The playing song in the side panel: what the mini player has, with room for the cover. */
@Composable
internal fun PanelPlayer(
    track: SubsonicTrack,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onToggleStar: () -> Unit,
    onOpenArtist: () -> Unit,
    modifier: Modifier = Modifier,
    progress: @Composable () -> Unit
) = BoxWithConstraints(modifier.padding(horizontal = 20.dp)) {
    val cover = minOf(maxWidth, maxHeight - 236.dp).coerceAtLeast(120.dp)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        TabletCoverCard(track, onSkipNext, onSkipPrevious, Modifier.size(cover))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("panel_title"))
                androidx.compose.material3.TextButton(
                    onOpenArtist, Modifier.testTag("panel_artist"),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) { Text(track.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Start) }
            }
            IconButton(onToggleStar, Modifier.testTag("panel_favourite")) {
                FavouriteHeartIcon(track.starred, if (track.starred) "Remove from favourites" else "Add to favourites", Modifier.size(24.dp))
            }
        }
        progress()
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            FilledTonalIconButton(onSkipPrevious, Modifier.size(56.dp).testTag("panel_previous")) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous") }
            FilledIconButton(onTogglePlay, Modifier.size(72.dp).testTag("panel_play")) {
                Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = if (isPlaying) "Pause" else "Play", modifier = Modifier.size(36.dp))
            }
            FilledTonalIconButton(onSkipNext, Modifier.size(56.dp).testTag("panel_next")) { Icon(Icons.Filled.SkipNext, contentDescription = "Next") }
        }
    }
}
