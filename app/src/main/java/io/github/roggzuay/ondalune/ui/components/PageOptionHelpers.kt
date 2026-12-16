package io.github.roggzuay.ondalune.ui.components

import io.github.roggzuay.ondalune.data.model.deviceWord
import io.github.roggzuay.ondalune.data.model.isTablet
import android.content.res.Configuration
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import io.github.roggzuay.ondalune.data.model.LibraryOptions
import io.github.roggzuay.ondalune.data.model.LibraryShortcut
import io.github.roggzuay.ondalune.data.model.ListOptions
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.data.model.RowDetail
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.SwipeAction
import io.github.roggzuay.ondalune.data.model.TabletOptions
import io.github.roggzuay.ondalune.data.model.TapAction
import io.github.roggzuay.ondalune.data.model.canDownload
import io.github.roggzuay.ondalune.data.model.countOf
import io.github.roggzuay.ondalune.ui.theme.LocalStyleSpec

/** One fact about a song, or null when the song doesn't say. */
fun SubsonicTrack.fact(detail: RowDetail): String? = when (detail) {
    RowDetail.NONE -> null
    RowDetail.DURATION -> formatDurationSec(durationSec)
    RowDetail.PLAYS -> countOf(playCount, "play")
    RowDetail.YEAR -> year.takeIf { it > 0 }?.toString()
    RowDetail.GENRE -> genre.trim().ifEmpty { null }
    RowDetail.BPM -> bpm.takeIf { it > 0 }?.let { "$it BPM" }
    RowDetail.KEY -> musicalKey.trim().ifEmpty { null }
    RowDetail.TRACK_NUMBER -> trackNumber.takeIf { it > 0 }?.let { "Track $it" }
    RowDetail.ALBUM -> album.trim().ifEmpty { null }
}

/** The third line of a song row: the chosen facts the song has, each once. */
fun SubsonicTrack.facts(options: ListOptions): String =
    listOf(options.detail, options.secondDetail).distinct().mapNotNull(::fact).joinToString(" • ")

/** The second line of a song row. The album leaves it when it's one of the chosen facts below. */
fun SubsonicTrack.byline(options: ListOptions, compact: Boolean): String {
    val albumBelow = options.lines >= 3 && RowDetail.ALBUM in listOf(options.detail, options.secondDetail)
    val second = when {
        compact -> fact(options.detail)
        albumBelow -> null
        else -> fact(RowDetail.ALBUM)
    }
    return listOfNotNull(artist.trim().ifEmpty { null }, second).joinToString(" • ")
}

/** What Library's top row shows: the chosen tabs in order, then any page neither it nor the bar holds. */
fun LibraryOptions.shortcuts(bar: NavigationLayout): List<LibraryShortcut> {
    val lists = if (tabs.any { it.isList }) tabs else listOf(LibraryShortcut.ALBUMS) + tabs
    val homeless = bar.pagesInLibrary().mapNotNull { page -> LibraryShortcut.entries.firstOrNull { it.key == page.id } }
    return (lists + homeless).distinct()
}

@Composable
fun isTabletDevice(): Boolean = LocalConfiguration.current.isTablet

/** The tablet options in force here: the user's on a tablet, Ondalune's own anywhere else. */
@Composable
fun tabletDesk(): TabletOptions = if (isTabletDevice()) LocalStyleSpec.current.pages.tablet else Untouched

private val Untouched = TabletOptions()

/** Tiles side by side at [width]; [most] caps the automatic choice only. */
@Composable
fun tileColumns(width: Dp, most: Int = 6): Int {
    val library = LocalStyleSpec.current.pages.library
    val tablet = tabletDesk()
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val options = library.copy(columnsPortrait = tablet.tiles(false, library), columnsLandscape = tablet.tiles(true, library))
    val asked = if (landscape) options.columnsLandscape else options.columnsPortrait
    return options.columns(width.value, landscape).let { if (asked > 0) it else it.coerceAtMost(most) }
}

fun TapAction.run(track: SubsonicTrack, actions: TrackActions?, play: () -> Unit, options: () -> Unit) {
    when {
        // Previews and pickers have no queue to add to: there a tap always plays.
        actions == null || this == TapAction.PLAY -> play()
        this == TapAction.PLAY_NEXT -> actions.playNext(listOf(track))
        this == TapAction.QUEUE -> actions.addToQueue(listOf(track))
        else -> options()
    }
}

fun SwipeAction.run(track: SubsonicTrack, actions: TrackActions?, saved: Boolean, toggleFavourite: () -> Unit) {
    when (this) {
        SwipeAction.NONE -> Unit
        SwipeAction.FAVOURITE -> toggleFavourite()
        SwipeAction.PLAY_NEXT -> actions?.playNext(listOf(track))
        SwipeAction.QUEUE -> actions?.addToQueue(listOf(track))
        SwipeAction.DOWNLOAD -> if (!saved && track.canDownload) actions?.download(listOf(track))
    }
}

/** What the swipe shows behind the row: says what letting go will do to this song. */
fun SwipeAction.face(starred: Boolean, saved: Boolean): Pair<ImageVector, String> = when (this) {
    SwipeAction.FAVOURITE -> if (starred) Icons.Filled.HeartBroken to "Unfavourite" else Icons.Filled.Favorite to "Favourite"
    SwipeAction.QUEUE -> Icons.AutoMirrored.Filled.QueueMusic to "Add to queue"
    SwipeAction.DOWNLOAD -> if (saved) Icons.Filled.CloudDone to "Already on this $deviceWord" else Icons.Filled.CloudDownload to "Download"
    SwipeAction.PLAY_NEXT, SwipeAction.NONE -> Icons.Filled.PlaylistPlay to "Play next"
}
