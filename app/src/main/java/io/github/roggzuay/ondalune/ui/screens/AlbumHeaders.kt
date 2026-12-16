package io.github.roggzuay.ondalune.ui.screens

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import io.github.roggzuay.ondalune.ui.theme.LocalStyleSpec
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.AlbumPageOptions
import io.github.roggzuay.ondalune.data.model.SubsonicAlbum
import io.github.roggzuay.ondalune.data.model.TitlePlace
import io.github.roggzuay.ondalune.ui.components.ExpressiveArtwork

/** Whether the page reaches the edge of the screen at its start and end. The shell says so; a page alone always does. */
internal data class PageEdges(val start: Boolean = true, val end: Boolean = true)
internal val LocalPageEdges = compositionLocalOf { PageEdges() }

/** A record sleeve on the wall: the cover big, its title under it. */
@Composable
internal fun AlbumPosterHeader(album: SubsonicAlbum, page: AlbumPageOptions, onCover: Boolean, onPlay: () -> Unit, onShuffle: () -> Unit) {
    val centred = page.titlePlace == TitlePlace.CENTRE
    BoxWithConstraints(Modifier.fillMaxWidth().testTag("album_header_poster")) {
        val cover = (minOf(maxWidth, 420.dp) * 0.74f * page.coverSize.factor).coerceAtMost(maxWidth)
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start
        ) {
            ExpressiveArtwork(
                seedHex = album.paletteSeedHex,
                accentHex = album.accentHex,
                artStyleIndex = album.artStyleIndex,
                coverArtUrl = album.coverArtUrl,
                modifier = Modifier.size(cover)
            )
            Spacer(Modifier.height(18.dp))
            AlbumHeaderWords(album, page, onCover)
            Spacer(Modifier.height(16.dp))
            AlbumPlayButtons(onPlay, onShuffle, onCover)
        }
    }
}

/**
 * The cover edge to edge from the very top of the screen, behind the status bar and the app's bar,
 * melting into the page where the title stands on it. [coverHaze] is fed the cover for the glass
 * buttons over it.
 */
@Composable
internal fun AlbumBannerHeader(album: SubsonicAlbum, page: AlbumPageOptions, onCover: Boolean, coverHaze: HazeState, onPlay: () -> Unit, onShuffle: () -> Unit) {
    val centred = page.titlePlace == TitlePlace.CENTRE
    val ground = MaterialTheme.colorScheme.background
    // Where the cover has no screen edge to end at (a navigation rail, a side panel, the album's own
    // songs), it melts away there too.
    val edges = pageEdgesLeftToRight()
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            // Out through the page's own side margins.
            .layout { measurable, constraints ->
                val bleed = 16.dp.roundToPx()
                val width = constraints.maxWidth + bleed * 2
                val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                layout(constraints.maxWidth, placeable.height) { placeable.place(-bleed, 0) }
            }
            .testTag("album_header_banner")
    ) {
        val height = minOf(maxWidth, 460.dp) * (1.04f * page.coverSize.factor).coerceAtMost(1.3f)
        Box(
            Modifier
                .fillMaxWidth()
                .height(height)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    // The page's own colour behind the bar's title and icons, so they read on any cover.
                    drawRect(Brush.verticalGradient(0f to ground.copy(alpha = 0.62f), 0.3f to ground.copy(alpha = 0.4f), 0.52f to Color.Transparent))
                    drawRect(Brush.verticalGradient(0.5f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
                    meltAtInnerEdges(edges)
                }
                .hazeSource(coverHaze)
                .testTag("album_banner_cover")
        ) {
            ExpressiveArtwork(
                seedHex = album.paletteSeedHex,
                accentHex = album.accentHex,
                artStyleIndex = album.artStyleIndex,
                coverArtUrl = album.coverArtUrl,
                fullBleed = true,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(Modifier.fillMaxWidth().padding(top = height * 0.62f)) {
            // A ground of the page's own colour behind the words, so any cover can carry them.
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawBehind {
                        drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.35f to ground.copy(alpha = 0.55f), 0.7f to ground.copy(alpha = 0.42f), 1f to Color.Transparent))
                        meltAtInnerEdges(edges)
                    }
            )
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 40.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start
            ) {
                AlbumHeaderWords(album, page, onCover = true)
                AlbumPlayButtons(onPlay, onShuffle, onCover)
            }
        }
    }
}

/** [LocalPageEdges] with start as the left, for drawing, which knows only left and right. */
@Composable
internal fun pageEdgesLeftToRight(): PageEdges =
    LocalPageEdges.current.let { if (LocalLayoutDirection.current == LayoutDirection.Rtl) PageEdges(it.end, it.start) else it }

/** Fades what is drawn so far out towards each side where the page ends before the screen does. */
internal fun DrawScope.meltAtInnerEdges(edges: PageEdges) {
    val reach = 72.dp.toPx()
    if (!edges.start) drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = reach), blendMode = BlendMode.DstIn)
    if (!edges.end) drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - reach, endX = size.width), blendMode = BlendMode.DstIn)
}

/**
 * For a page that runs up behind the app's bar: once its picture has scrolled away, what passes
 * under the bar dissolves there, so song titles never cross the bar's own title.
 */
internal fun Modifier.dissolveUnderBar(list: LazyListState, room: () -> Dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val gone = if (list.firstVisibleItemIndex > 0) 1f else (list.firstVisibleItemScrollOffset / 130.dp.toPx()).coerceIn(0f, 1f)
        val bar = room().toPx()
        if (gone > 0f && bar > 0f) {
            val end = bar + 16.dp.toPx()
            drawRect(
                Brush.verticalGradient(0f to Color.Black.copy(alpha = 1f - gone), 0.72f to Color.Black.copy(alpha = 1f - gone), 1f to Color.Black, endY = end),
                size = Size(size.width, end),
                blendMode = BlendMode.DstIn
            )
        }
    }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AlbumHeaderWords(album: SubsonicAlbum, page: AlbumPageOptions, onCover: Boolean) {
    val centred = page.titlePlace == TitlePlace.CENTRE
    val align = if (centred) TextAlign.Center else TextAlign.Start
    val scheme = MaterialTheme.colorScheme
    Column(horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start) {
        Text(
            text = album.name,
            style = if (page.boldTitle) MaterialTheme.typography.headlineLargeEmphasized else MaterialTheme.typography.headlineLarge,
            color = scheme.onSurface,
            textAlign = align,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        Text(album.artist, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, textAlign = align)
        Text(
            text = listOfNotNull(album.genre.ifBlank { null }, album.year.takeIf { it > 0 }).joinToString(" • "),
            style = MaterialTheme.typography.bodyMedium,
            color = if (onCover) scheme.onSurface.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
            textAlign = align
        )
    }
}
