package io.github.roggzuay.ondalune.ui.components

import androidx.compose.material.icons.filled.TabletAndroid
import io.github.roggzuay.ondalune.data.model.deviceWord
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.isOnDevice
import io.github.roggzuay.ondalune.data.model.isFromYouTube
import io.github.roggzuay.ondalune.ui.theme.cornerShape

data class TrackSourceInfo(val name: String, val kind: SourceType)

val LocalTrackSources = staticCompositionLocalOf<Map<Long, TrackSourceInfo>> { emptyMap() }

/** The device the app runs on: its own music, and what is saved on it. */
internal val deviceIcon: ImageVector get() = if (deviceWord == "tablet") Icons.Filled.TabletAndroid else Icons.Filled.PhoneAndroid

private val SourceType.sourceIcon: ImageVector
    get() = when (this) {
        SourceType.YOUTUBE_MUSIC -> Icons.Filled.SmartDisplay
        SourceType.LOCAL -> deviceIcon
        else -> Icons.Filled.Dns
    }

@Composable
fun TrackSourceIndicator(track: SubsonicTrack, modifier: Modifier = Modifier, iconOnly: Boolean = false) {
    val source = LocalTrackSources.current[track.serverId]
        ?: when {
            track.isOnDevice -> TrackSourceInfo("This $deviceWord", SourceType.LOCAL)
            track.isFromYouTube -> TrackSourceInfo("YouTube Music", SourceType.YOUTUBE_MUSIC)
            else -> return
        }
    val label = if (source.kind == SourceType.YOUTUBE_MUSIC) "YT Music" else source.name
    Surface(
        modifier = modifier.testTag("track_source_indicator").semantics(mergeDescendants = true) {
            contentDescription = "Source: ${source.name} (${source.kind.label})"
        },
        shape = cornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            Modifier.padding(horizontal = if (iconOnly) 3.dp else 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(source.kind.sourceIcon, contentDescription = null, modifier = Modifier.size(14.dp))
            if (!iconOnly) Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Matches the full-width server fields below it; the menu preserves their width. */
@Composable
fun MusicSourcePicker(selected: SourceType, types: List<SourceType>, onSelect: (SourceType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val turn by animateFloatAsState(
        if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "sourceMenuArrow"
    )
    Box(Modifier.fillMaxWidth()) {
        Surface(
            onClick = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth().onSizeChanged { width = it.width }.testTag("server_type_picker")
                .semantics { stateDescription = "${selected.label}, ${if (expanded) "expanded" else "collapsed"}" },
            shape = cornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(selected.sourceIcon, contentDescription = null, modifier = Modifier.size(22.dp))
                AnimatedContent(selected, modifier = Modifier.weight(1f), label = "sourceMenuSelection") { type ->
                    Text(type.label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.rotate(turn))
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(with(density) { width.toDp() })
        ) {
            types.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.label) },
                    leadingIcon = { Icon(type.sourceIcon, contentDescription = null) },
                    trailingIcon = { if (type == selected) Icon(Icons.Filled.Check, contentDescription = null) },
                    modifier = Modifier.testTag("server_type_option_${type.name}").semantics { this.selected = type == selected },
                    onClick = { expanded = false; onSelect(type) }
                )
            }
        }
    }
}
