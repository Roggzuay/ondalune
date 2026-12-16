@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package io.github.roggzuay.ondalune.ui.screens


import io.github.roggzuay.ondalune.data.model.deviceWord
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ShuffleOn
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.RepeatMode
import io.github.roggzuay.ondalune.data.model.ShuffleMode
import io.github.roggzuay.ondalune.data.model.SleepTimerState
import io.github.roggzuay.ondalune.ui.components.DownloadButton
import io.github.roggzuay.ondalune.ui.components.DownloadPhase
import io.github.roggzuay.ondalune.ui.components.downloadStatusOf
import io.github.roggzuay.ondalune.ui.components.LocalHapticFeedbackManager
import io.github.roggzuay.ondalune.ui.components.rememberHapticFeedbackManager
import io.github.roggzuay.ondalune.ui.viewmodel.NowPlayingSheetTab
import kotlinx.coroutines.launch

/**
 * The player's bottom row.
 *
 * Five controls rest on screen: lyrics, queue, shuffle, repeat and More. The three that are only
 * wanted now and then — the sleep timer, sharing, and this song's download — moved behind More,
 * where they get a word for what they do and for the state they are in. The row used to carry all
 * seven as bare icons, which read as clutter under the artwork.
 *
 * More itself lights up and says so when the timer is running or a download is moving, so nothing
 * that was visible before becomes invisible now.
 */
@Composable
internal fun PlayerActionRow(
    /** Identifies the song whose download this row shows, so its transient state resets on a change. */
    trackKey: String,
    isPlaying: Boolean,
    /** Lyrics have the height: the transport has folded away, so play/pause belongs in this row. */
    lyricsOpen: Boolean,
    activeTab: NowPlayingSheetTab,
    shuffleEnabled: Boolean,
    shuffleMode: ShuffleMode,
    repeatMode: RepeatMode,
    sleepTimerState: SleepTimerState,
    download: PlayerDownload?,
    onSelectTab: (NowPlayingSheetTab) -> Unit,
    onTogglePlay: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onOpenSleepTimerSheet: () -> Unit,
    onShareSong: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMore by remember { mutableStateOf(false) }
    val downloadStatus = remember(download?.state) { downloadStatusOf(listOf(download?.state)) }

    if (showMore) {
        PlayerMoreSheet(
            trackKey = trackKey,
            sleepTimerState = sleepTimerState,
            download = download,
            onOpenSleepTimerSheet = onOpenSleepTimerSheet,
            onShareSong = onShareSong,
            onDismiss = { showMore = false }
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val haptics = LocalHapticFeedbackManager.current ?: rememberHapticFeedbackManager()
        val queueOpen = activeTab == NowPlayingSheetTab.QUEUE
        // The transport folds away with the lyrics up; play/pause stays reachable here.
        AnimatedVisibility(
            visible = lyricsOpen,
            enter = expandHorizontally(tween(320)) + fadeIn(tween(240, delayMillis = 80)),
            exit = shrinkHorizontally(tween(320)) + fadeOut(tween(160)),
            modifier = Modifier.weight(1f)
        ) {
            FilledIconButton(onClick = onTogglePlay, modifier = Modifier.testTag("lyrics_play_pause")) {
                Icon(
                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play"
                )
            }
        }
        // The tab itself, not lyricsOpen: with lyrics beside the cover the controls stay but it still closes.
        val lyricsTab = activeTab == NowPlayingSheetTab.LYRICS
        PlayerToggle(
            checked = lyricsTab,
            onToggle = { onSelectTab(if (lyricsTab) NowPlayingSheetTab.COVER else NowPlayingSheetTab.LYRICS) },
            icon = Icons.Filled.Lyrics,
            description = "Lyrics",
            tag = "now_playing_tab_lyrics",
            modifier = Modifier.weight(1f)
        )
        PlayerToggle(
            checked = queueOpen,
            onToggle = { onSelectTab(if (queueOpen) NowPlayingSheetTab.COVER else NowPlayingSheetTab.QUEUE) },
            icon = Icons.AutoMirrored.Filled.QueueMusic,
            description = "Queue",
            tag = "now_playing_tab_queue",
            modifier = Modifier.weight(1f)
        )
        PlayerToggle(
            checked = shuffleEnabled,
            onToggle = {
                haptics.performToggleOption(!shuffleEnabled)
                onToggleShuffle()
            },
            icon = if (shuffleMode == ShuffleMode.SMART) Icons.Filled.ShuffleOn else Icons.Filled.Shuffle,
            description = "Shuffle: ${shuffleMode.label}",
            tag = "shuffle_button",
            modifier = Modifier.weight(1f)
        )
        // Three states: the loop dimmed for off, lit for the whole queue, and the "1" loop
        // for this song. Off and all share an icon, told apart by the lit state.
        PlayerToggle(
            checked = repeatMode != RepeatMode.OFF,
            onToggle = {
                haptics.performToggleOption(repeatMode == RepeatMode.OFF)
                onCycleRepeat()
            },
            icon = if (repeatMode == RepeatMode.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
            description = repeatMode.label,
            tag = "repeat_button",
            modifier = Modifier.weight(1f)
        )
        PlayerToggle(
            checked = sleepTimerState.isActive || downloadStatus.transferring,
            onToggle = { showMore = true },
            icon = Icons.Filled.MoreHoriz,
            description = when {
                sleepTimerState.isActive -> "More, sleep timer on"
                downloadStatus.transferring -> "More, downloading"
                else -> "More"
            },
            tag = "player_more_button",
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * What the player's More button opens: the sleep timer, sharing and the download, each with a label
 * and the state it is in.
 *
 * The timer and sharing close this sheet before they run, so the timer's own sheet never has to
 * stack on top of this one, and a second tap during that closing animation is ignored. The download
 * acts in place instead, because its progress and its cancel and remove menus belong on screen
 * while it works.
 */
@Composable
private fun PlayerMoreSheet(
    trackKey: String,
    sleepTimerState: SleepTimerState,
    download: PlayerDownload?,
    onOpenSleepTimerSheet: () -> Unit,
    onShareSong: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var acting by remember { mutableStateOf(false) }

    /** Close first, then act: one action only, and never a sheet on top of this sheet. */
    fun closeThen(action: () -> Unit) {
        if (acting) return
        acting = true
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(modifier = Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            MoreActionRow(
                icon = Icons.Filled.Bedtime,
                label = "Sleep timer",
                state = sleepTimerState.statusBadgeText,
                tag = "open_sleep_timer_pill",
                onClick = { closeThen(onOpenSleepTimerSheet) }
            )
            MoreActionRow(
                icon = Icons.Filled.IosShare,
                label = "Share this song",
                state = "A picture of the song",
                tag = "share_song_pill",
                onClick = { closeThen(onShareSong) }
            )
            download?.let {
                val status = remember(it.state) { downloadStatusOf(listOf(it.state)) }
                // Keyed by the song: DownloadIndicators keeps pending and remove-menu state of its
                // own, and this sheet can stay open while the song changes under it.
                key(trackKey) {
                    MoreActionRow(
                        icon = Icons.Filled.Download,
                        label = "Download",
                        state = when (status.phase) {
                            DownloadPhase.SAVED -> "On this $deviceWord"
                            DownloadPhase.DOWNLOADING -> "Downloading"
                            DownloadPhase.QUEUED -> "Waiting to download"
                            DownloadPhase.PAUSED -> "Paused"
                            DownloadPhase.FAILED -> "Failed — tap to try again"
                            DownloadPhase.IDLE -> "Keep it for offline"
                        },
                        tag = null,
                        onClick = null,
                        trailing = { PlayerDownloadButton(it, Modifier.width(72.dp)) }
                    )
                }
            }
        }
    }
}

/** One labelled line in the More sheet: what it does, the state it is in, and its control. */
@Composable
private fun MoreActionRow(
    icon: ImageVector?,
    label: String,
    state: String,
    tag: String?,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null && tag != null) {
                    Modifier
                        .selectable(selected = false, onClick = onClick)
                        .testTag(tag)
                } else Modifier
            )
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // A line without an icon still keeps its place, so every label starts at the same edge.
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Spacer(Modifier.size(24.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(state, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

@Composable
internal fun playerToggleColors() = IconButtonDefaults.iconToggleButtonColors(
    containerColor = Color.Transparent,
    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer
)

/** One of the icon toggles in the player's bottom row. */
@Composable
internal fun PlayerToggle(
    checked: Boolean,
    onToggle: () -> Unit,
    icon: ImageVector,
    description: String,
    tag: String,
    modifier: Modifier = Modifier
) {
    IconToggleButton(
        checked = checked,
        onCheckedChange = { onToggle() },
        colors = playerToggleColors(),
        shapes = IconButtonDefaults.toggleableShapes(),
        modifier = modifier.height(48.dp).testTag(tag)
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(22.dp))
    }
}

/** The shared [DownloadButton] (cloud, spinner, progress ring, done) as a bare icon toggle. */
@Composable
internal fun PlayerDownloadButton(download: PlayerDownload, modifier: Modifier = Modifier) {
    val status = remember(download.state) { downloadStatusOf(listOf(download.state)) }
    DownloadButton(
        status = status,
        onDownload = download.onDownload,
        onCancel = download.onCancel,
        onResume = download.onResume,
        onRemove = download.onRemove,
        modifier = modifier
    ) { onClick, content ->
        IconToggleButton(
            checked = status.phase == DownloadPhase.SAVED,
            onCheckedChange = { onClick() },
            colors = playerToggleColors(),
            shapes = IconButtonDefaults.toggleableShapes(),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("now_playing_download")
        ) { content() }
    }
}
