package io.github.roggzuay.ondalune.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.ui.components.ExpressiveNavItem
import io.github.roggzuay.ondalune.ui.components.NavigationEntries
import io.github.roggzuay.ondalune.ui.components.MotionArtworkInfoSheet
import io.github.roggzuay.ondalune.ui.components.MotionCover
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.IconButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import coil.compose.AsyncImage
import coil.request.ImageRequest
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.ui.components.ExpressiveArtwork
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import io.github.roggzuay.ondalune.data.model.SidebarStyle
import io.github.roggzuay.ondalune.data.model.SubsonicAlbum
import io.github.roggzuay.ondalune.data.model.TabletOptions
import io.github.roggzuay.ondalune.ui.components.barAlpha
import io.github.roggzuay.ondalune.ui.components.barBlur
import io.github.roggzuay.ondalune.ui.theme.LocalStyleSpec
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.layout.layout
import io.github.roggzuay.ondalune.ui.theme.cornerShape

/**
 * Tablet width (a tablet in either orientation, a foldable opened flat): the app gets a labelled
 * sidebar, Settings shows its list beside the open section, and the player and artist pages use
 * layouts made for the room instead of the phone's stretched across it.
 */
@Composable
fun isTabletWidth(): Boolean = LocalConfiguration.current.screenWidthDp >= TabletMinWidthDp

const val TabletMinWidthDp = 840

/**
 * Tablet sidebar: the bar's destinations, in the same order, with their names, the current one held in a filled pill, and
 * Settings apart at the bottom. Replaces the phone's bottom dock and the narrow icon rail.
 * Swiping it towards its edge (or the button at its top) folds it to icons only, giving the page
 * more room; swiping back opens it again. The tabs never disappear.
 */
@Composable
internal fun TabletSidebar(
    entries: List<ExpressiveNavItem<String>>,
    current: String,
    onOpen: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    /** Room for a top bar that is hidden right now, so the tabs never move. */
    topGap: () -> Dp = { 0.dp },
    /** It stands at the end of the row, so it clears that edge and folds towards it. */
    onRight: Boolean = false,
    openWidth: Dp = 232.dp,
    /** The ground it stands on: none, or a floating card of glass, which needs [extraWidth] around it. */
    ground: Modifier = Modifier,
    extraWidth: Dp = 0.dp,
    /** Playlists or albums under the pages. */
    links: List<SidebarLink> = emptyList(),
    currentLink: String? = null,
    onOpenLink: (String) -> Unit = {}
) {
    val width by animateDpAsState(if (expanded) openWidth else TabletOptions.FoldedSidebar.dp, label = "sidebarWidth")
    val threshold = with(LocalDensity.current) { 48.dp.toPx() }
    val setExpanded by rememberUpdatedState(onExpandedChange)
    val isExpanded by rememberUpdatedState(expanded)
    val edge = if (onRight != (LocalLayoutDirection.current == LayoutDirection.Rtl)) 1f else -1f
    Column(
        modifier
            .width(width + extraWidth)
            .fillMaxHeight()
            // Laid out under the top bar, so only the side and bottom insets apply.
            .windowInsetsPadding(WindowInsets.safeDrawing.only((if (onRight) WindowInsetsSides.End else WindowInsetsSides.Start) + WindowInsetsSides.Bottom))
            .layout { measurable, constraints ->
                val gap = topGap().roundToPx()
                val placeable = measurable.measure(constraints.offset(vertical = -gap))
                layout(placeable.width, placeable.height + gap) { placeable.place(0, gap) }
            }
            .then(ground)
            .pointerInput(edge) {
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        if (dragged * edge > threshold && isExpanded) setExpanded(false)
                        if (dragged * edge < -threshold && !isExpanded) setExpanded(true)
                    }
                ) { change, amount ->
                    change.consume()
                    dragged += amount
                }
            }
            .padding(horizontal = 12.dp)
            .testTag("tablet_sidebar"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        IconButton(
            onClick = { onExpandedChange(!expanded) },
            modifier = Modifier.padding(start = 4.dp).testTag("sidebar_toggle")
        ) {
            Icon(
                if (expanded) Icons.AutoMirrored.Filled.MenuOpen else Icons.Filled.Menu,
                contentDescription = if (expanded) "Hide sidebar" else "Show sidebar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        @Composable
        fun row(entry: ExpressiveNavItem<String>) {
            val selected = entry.id == current
            SidebarRow(entry.label, if (selected) entry.selectedIcon else entry.unselectedIcon, selected, expanded, "sidebar_${entry.id}") { onOpen(entry.id) }
        }
        // Settings keeps its place at the foot, whether or not the bar shows it.
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            entries.forEach { if (it.id != NavigationLayout.Settings) row(it) }
            if (links.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                links.forEach { link -> SidebarLinkRow(link, link.id == currentLink, expanded) { onOpenLink(link.id) } }
            }
        }
        row(NavigationEntries.getValue(NavigationLayout.Settings))
        Spacer(Modifier.height(12.dp))
    }
}

/** One playlist or album of the sidebar's own list. An album shows its cover, a playlist its first letter. */
internal class SidebarLink(val id: String, val title: String, val album: SubsonicAlbum? = null)

@Composable
private fun SidebarLinkRow(link: SidebarLink, selected: Boolean, showTitle: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = cornerShape(20.dp),
        color = if (selected) scheme.secondaryContainer else Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .semantics { this.selected = selected; role = Role.Tab; contentDescription = link.title }
            .testTag("sidebar_link_${link.id}")
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (link.album != null) ExpressiveArtwork(
                seedHex = link.album.paletteSeedHex,
                accentHex = link.album.accentHex,
                artStyleIndex = link.album.artStyleIndex,
                coverArtUrl = link.album.coverArtUrl,
                modifier = Modifier.size(36.dp)
            ) else Box(
                Modifier.size(36.dp).clip(cornerShape(12.dp)).background(scheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    link.title.trim().take(1).uppercase().ifEmpty { "♪" },
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.primary
                )
            }
            AnimatedVisibility(showTitle, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    link.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }
}

/** What a tablet's sidebar and side panel stand on, so the two always match. */
@Composable
internal fun Modifier.deskGround(style: SidebarStyle, hazeState: HazeState): Modifier {
    if (style == SidebarStyle.PLAIN) return this
    val shape = cornerShape(28.dp)
    val scheme = MaterialTheme.colorScheme
    val clear = LocalStyleSpec.current.pages.nav.transparency
    return padding(horizontal = DeskMargin.dp / 2).padding(bottom = 12.dp)
        .clip(shape)
        .then(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.hazeEffect(
                hazeState,
                HazeStyle(backgroundColor = scheme.surface, tint = HazeTint(scheme.surfaceContainer.copy(alpha = barAlpha(0.55f, clear))), blurRadius = barBlur(18.dp, clear), noiseFactor = 0f)
            ) else Modifier.background(scheme.surfaceContainer)
        )
        .border(1.dp, scheme.onSurface.copy(alpha = 0.08f), shape)
}

/** Dp a floating sidebar or panel keeps free, both sides together. */
internal const val DeskMargin = 16

@Composable
private fun SidebarRow(label: String, icon: ImageVector, selected: Boolean, showLabel: Boolean, tag: String, onClick: () -> Unit) {
    val container by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent, label = "sidebarRow"
    )
    val content = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        shape = cornerShape(28.dp),
        color = container,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .semantics { this.selected = selected; role = Role.Tab; contentDescription = label }
            .testTag(tag)
    ) {
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = content)
            AnimatedVisibility(showLabel, enter = fadeIn(), exit = fadeOut()) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) content else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }
    }
}

/** The server's cover at 1200 px instead of 600: a tablet shows it big enough to need it. */
private fun sharperCoverUrl(url: String): String =
    if ("getCoverArt" in url) url.replace(Regex("([?&]size=)\\d+")) { it.groupValues[1] + "1200" } else url

/**
 * Tablet player cover: a framed card at a size the picture can hold, never stretched across the
 * screen. The usual cover shows first and the sharper copy fades in over it once loaded.
 * Swiping it sideways changes song, as on the phone.
 */
@Composable
internal fun TabletCoverCard(
    track: SubsonicTrack,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shape = cornerShape(22.dp)
    val threshold = with(LocalDensity.current) { 72.dp.toPx() }
    val next by rememberUpdatedState(onSkipNext)
    val previous by rememberUpdatedState(onSkipPrevious)
    var artworkInfo by remember { mutableStateOf(false) }
    if (artworkInfo) MotionArtworkInfoSheet(track, onDismiss = { artworkInfo = false })
    Crossfade(
        targetState = track,
        animationSpec = tween(300),
        modifier = modifier
            .aspectRatio(1f)
            .shadow(28.dp, shape)
            .clip(shape)
            .pointerInput(Unit) {
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        when {
                            dragged < -threshold -> next()
                            dragged > threshold -> previous()
                        }
                    }
                ) { change, amount ->
                    change.consume()
                    dragged += amount
                }
            }
            // Holding the cover tells where its artwork comes from.
            .pointerInput(Unit) { detectTapGestures(onLongPress = { artworkInfo = true }) }
            .testTag("tablet_cover_card"),
        label = "tabletCover"
    ) { shown ->
        // The album's moving artwork, or the cover drifting gently, over the still picture.
        MotionCover(shown, playerOpen = true, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize()) {
                ExpressiveArtwork(
                    seedHex = shown.paletteSeedHex,
                    accentHex = shown.accentHex,
                    artStyleIndex = shown.artStyleIndex,
                    coverArtUrl = shown.coverArtUrl,
                    fullBleed = true,
                    modifier = Modifier.fillMaxSize()
                )
                val sharp = sharperCoverUrl(shown.coverArtUrl)
                if (sharp != shown.coverArtUrl) {
                    AsyncImage(
                        model = remember(sharp) { ImageRequest.Builder(context).data(sharp).crossfade(250).build() },
                        contentDescription = "${shown.album} cover",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
