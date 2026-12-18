package io.github.roggzuay.ondalune.ui.screens.appearance

import io.github.roggzuay.ondalune.ui.components.isTabletDevice
import io.github.roggzuay.ondalune.data.model.deviceWord
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import io.github.roggzuay.ondalune.data.look.PageOptionFields
import io.github.roggzuay.ondalune.data.model.ActionOptions
import io.github.roggzuay.ondalune.data.model.AlbumBackdrop
import io.github.roggzuay.ondalune.data.model.AlbumHeader
import io.github.roggzuay.ondalune.data.model.AlbumPageOptions
import io.github.roggzuay.ondalune.data.model.ArtistPageOptions
import io.github.roggzuay.ondalune.data.model.ArtistPart
import io.github.roggzuay.ondalune.data.model.HomeAction
import io.github.roggzuay.ondalune.data.model.HomeOptions
import io.github.roggzuay.ondalune.data.model.HomeRow
import io.github.roggzuay.ondalune.data.model.HomeSection
import io.github.roggzuay.ondalune.data.model.ItemSize
import io.github.roggzuay.ondalune.data.model.ItemSpacing
import io.github.roggzuay.ondalune.data.model.LibraryOptions
import io.github.roggzuay.ondalune.data.model.LibraryShortcut
import io.github.roggzuay.ondalune.data.model.ListOptions
import io.github.roggzuay.ondalune.data.model.LongPressAction
import io.github.roggzuay.ondalune.data.model.NavLabels
import io.github.roggzuay.ondalune.data.model.NavOptions
import io.github.roggzuay.ondalune.data.model.PageOptions
import io.github.roggzuay.ondalune.data.model.RowDetail
import io.github.roggzuay.ondalune.data.model.StartPage
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.SwipeAction
import io.github.roggzuay.ondalune.data.model.TabletOptions
import io.github.roggzuay.ondalune.data.model.TapAction
import io.github.roggzuay.ondalune.data.model.TitlePlace
import io.github.roggzuay.ondalune.ui.screens.SettingsToggleRow
import io.github.roggzuay.ondalune.ui.screens.TrackExpressiveRow

/** The pages' options and where a change to them goes; the shell provides it, so any page can open its own controls. */
class PageEditor(
    val pages: PageOptions,
    val codecBadges: Boolean,
    /** A song of the user's own, to show a list row with. */
    val sample: SubsonicTrack?,
    val set: ((PageOptions) -> PageOptions) -> Unit,
    val setCodecBadges: (Boolean) -> Unit
)

/** Null outside the app shell, where there is nothing to change. */
val LocalPageEditor = compositionLocalOf<PageEditor?> { null }

/** The pages that can be customized from the page itself. Home has its own sheet, with its rows. */
enum class CustomPage(val title: String, val hint: String) {
    LIBRARY("Customize Library", "Changes show behind this sheet as you make them."),
    ALBUM("Customize album pages", "Every album page follows these."),
    ARTIST("Customize artist pages", "Every artist page follows these.")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizePageSheet(page: CustomPage, onDismiss: () -> Unit) {
    val editor = LocalPageEditor.current ?: return
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Half height first: the page stays in sight above it while it changes.
        sheetState = rememberModalBottomSheetState(),
        scrimColor = Color.Transparent,
        // No room made for the status bar as the sheet nears it. That room grows with where the sheet
        // is, so a sheet this tall changed size while it was dragged, and the drag never let go:
        // every tap after that moved the sheet instead of pressing what was under the finger.
        contentWindowInsets = { WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom) }
    ) {
        Column(
            Modifier
                .heightIn(max = sheetBodyLimit())
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("customize_${page.name.lowercase()}_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(page.title, style = MaterialTheme.typography.headlineSmall)
                Text(page.hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when (page) {
                CustomPage.LIBRARY -> {
                    LibraryPageControls(editor)
                    Text("Song rows", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    SongRowControls(editor)
                }
                CustomPage.ALBUM -> AlbumPageControls(editor)
                CustomPage.ARTIST -> ArtistPageControls(editor)
            }
        }
    }
}

/** The drag handle above a sheet's body: Material's handle and the space around it. */
private val SheetHandleRoom = 48.dp

/**
 * How tall a sheet's body may be so the sheet stops a little under the status bar. Taller bodies
 * scroll inside it.
 */
@Composable
internal fun sheetBodyLimit(): Dp {
    val density = LocalDensity.current
    return sheetBodyLimit(
        windowPx = LocalWindowInfo.current.containerSize.height,
        topPx = WindowInsets.safeDrawing.getTop(density),
        bottomPx = WindowInsets.safeDrawing.getBottom(density),
        density = density
    )
}

/** The same limit from the window's height and the bars at its edges, in pixels. No limit while the window has no height yet. */
internal fun sheetBodyLimit(windowPx: Int, topPx: Int, bottomPx: Int, density: Density): Dp {
    if (windowPx <= 0) return Dp.Infinity
    return (with(density) { (windowPx - topPx - bottomPx).toDp() } - SheetHandleRoom - 8.dp).coerceAtLeast(0.dp)
}

@Composable
private fun ResetButton(label: String, changed: Boolean, tag: String, onReset: () -> Unit) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
    TextButton(onClick = onReset, enabled = changed, modifier = Modifier.testTag(tag)) { Text(label) }
}

@Composable
internal fun NavigationControls(editor: PageEditor) {
    val nav = editor.pages.nav
    fun set(change: NavOptions) = editor.set { it.copy(nav = change) }
    ChoiceChips("Names under the icons", NavLabels.entries, nav.labels, "nav_labels") { set(nav.copy(labels = it)) }
    NumberSlider("See-through", nav.transparency, 0..100, "nav_transparency", { if (it == 0) "Solid" else "$it%" }) { set(nav.copy(transparency = it)) }
    SettingsToggleRow("Search button at the top", "Always there when Search isn't on the bar", nav.searchButton, { set(nav.copy(searchButton = it)) }, "toggle_nav_search")
    SettingsToggleRow("Side bar on the right", "Where the bar stands on a tablet or a phone held sideways", nav.railOnRight, { set(nav.copy(railOnRight = it)) }, "toggle_rail_right")
    ResetButton("Reset the bar's look", nav != NavOptions(), "reset_nav") { set(NavOptions()) }
}

@Composable
internal fun LibraryPageControls(editor: PageEditor) {
    val library = editor.pages.library
    fun set(change: LibraryOptions) = editor.set { it.copy(library = change) }
    OrderedSwitches("Row at the top", LibraryShortcut.entries, library.tabs, "library_tabs", needs = PageOptionFields.LibraryTabs.needs) { set(library.copy(tabs = it)) }
    Text(
        "Artists, Playlists and Favourites also show here whenever the navigation bar leaves them out.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    TileSliders(editor, "library")
    ChoiceChips("Space between items", ItemSpacing.entries, library.spacing, "library_spacing") { set(library.copy(spacing = it)) }
    val tablet = isTabletDevice()
    val desk = editor.pages.tablet
    ResetButton("Reset Library", library != LibraryOptions() || (tablet && (desk.columnsPortrait != 0 || desk.columnsLandscape != 0)), "reset_library") {
        editor.set { it.copy(library = LibraryOptions(), tablet = if (tablet) it.tablet.copy(columnsPortrait = 0, columnsLandscape = 0) else it.tablet) }
    }
}

/**
 * How many tiles stand side by side. A tablet has numbers of its own, so that a look shared with a
 * phone suits both; until they are set it goes by the phone's.
 */
@Composable
internal fun TileSliders(editor: PageEditor, tag: String) {
    val library = editor.pages.library
    val desk = editor.pages.tablet
    val across = { n: Int -> if (n == 0) "Automatic" else "$n across" }
    if (isTabletDevice()) {
        // Automatic has to be said aloud where the phone has a number, or that would show through.
        fun chosen(n: Int, phone: Int) = if (n == 0 && phone > 0) TabletOptions.AutomaticTiles else n
        NumberSlider("Tiles, tablet upright", desk.tiles(false, library), 0..10, "${tag}_columns_portrait", across) { n ->
            editor.set { it.copy(tablet = it.tablet.copy(columnsPortrait = chosen(n, it.library.columnsPortrait))) }
        }
        NumberSlider("Tiles, tablet sideways", desk.tiles(true, library), 0..14, "${tag}_columns_landscape", across) { n ->
            editor.set { it.copy(tablet = it.tablet.copy(columnsLandscape = chosen(n, it.library.columnsLandscape))) }
        }
    } else {
        NumberSlider("Tiles, phone upright", library.columnsPortrait, 0..6, "${tag}_columns_portrait", across) { n -> editor.set { it.copy(library = it.library.copy(columnsPortrait = n)) } }
        NumberSlider("Tiles, phone sideways", library.columnsLandscape, 0..10, "${tag}_columns_landscape", across) { n -> editor.set { it.copy(library = it.library.copy(columnsLandscape = n)) } }
    }
}

@Composable
internal fun SongRowControls(editor: PageEditor) {
    val lists = editor.pages.lists
    fun set(change: ListOptions) = editor.set { it.copy(lists = change) }
    editor.sample?.let { song ->
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.surface)
                .testTag("song_row_preview")
        ) { TrackExpressiveRow(track = song, isCurrent = false, isPlaying = false, onPlay = {}, onToggleStar = {}) }
    }
    NumberSlider("Lines of text", lists.lines, 1..3, "list_lines", { if (it == 1) "Title only" else if (it == 2) "Title and artist" else "With details" }) { set(lists.copy(lines = it)) }
    if (lists.lines == 3) {
        ChoiceChips("First detail", RowDetail.entries, lists.detail, "list_detail") { set(lists.copy(detail = it)) }
        ChoiceChips("Second detail", RowDetail.entries, lists.secondDetail, "list_second_detail") { set(lists.copy(secondDetail = it)) }
        SettingsToggleRow("File type", "FLAC 24/96k, MP3 320k and so on", editor.codecBadges, editor.setCodecBadges, "toggle_codec_badges")
        SettingsToggleRow("On this $deviceWord mark", "A small sign on songs that play without a connection", lists.offlineBadge, { set(lists.copy(offlineBadge = it)) }, "toggle_offline_badge")
    }
    ChoiceChips("Cover size", ItemSize.entries, lists.coverSize, "list_cover") { set(lists.copy(coverSize = it)) }
    SettingsToggleRow("Heart button", "Without it, a swipe or the ⋮ menu still does it", lists.heart, { set(lists.copy(heart = it)) }, "toggle_row_heart")
    SettingsToggleRow("Centre names under tiles", "Album and playlist tiles and cards", lists.centreTiles, { set(lists.copy(centreTiles = it)) }, "toggle_centre_tiles")
    SettingsToggleRow("Song counts", "How many songs an album, playlist or genre holds", lists.counts, { set(lists.copy(counts = it)) }, "toggle_counts")
    ResetButton("Reset song rows", lists != ListOptions() || !editor.codecBadges, "reset_lists") { set(ListOptions()); editor.setCodecBadges(true) }
}

@Composable
internal fun AlbumPageControls(editor: PageEditor) {
    val album = editor.pages.album
    fun set(change: AlbumPageOptions) = editor.set { it.copy(album = change) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AlbumHeader.entries.forEach { header -> HeaderTile(header, header == album.header, Modifier.weight(1f)) { set(album.with(header)) } }
    }
    Text(album.header.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    ChoiceChips("Cover size", ItemSize.entries, album.coverSize, "album_cover") { set(album.copy(coverSize = it)) }
    ChoiceChips("Title", TitlePlace.entries, album.titlePlace, "album_title") { set(album.copy(titlePlace = it)) }
    SettingsToggleRow("Bold title", "Heavier letters for the album's name", album.boldTitle, { set(album.copy(boldTitle = it)) }, "toggle_album_bold")
    ChoiceChips("Behind the page", AlbumBackdrop.entries, album.backdrop, "album_backdrop") { set(album.copy(backdrop = it)) }
    if (album.backdrop != AlbumBackdrop.PLAIN) NumberSlider("Dim the cover", album.dim, 0..100, "album_dim", { "$it%" }) { set(album.copy(dim = it)) }
    SettingsToggleRow("Favourite button", "One heart for every song on the album", album.favouriteButton, { set(album.copy(favouriteButton = it)) }, "toggle_album_favourite")
    SettingsToggleRow("Track numbers", "Off, each song shows the cover instead", album.numbers, { set(album.copy(numbers = it)) }, "toggle_album_numbers")
    ResetButton("Reset album pages", album != AlbumPageOptions(), "reset_album") { set(AlbumPageOptions()) }
}

/** A header drawn small: where the cover sits, and where the words do. */
@Composable
private fun HeaderTile(header: AlbumHeader, selected: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val ink = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) scheme.primaryContainer else scheme.surfaceContainerHighest)
            .selectable(selected, role = Role.RadioButton, onClick = onPick)
            .padding(10.dp)
            .testTag("album_header_tile_${header.key}")
    ) {
        val cover = Brush.linearGradient(listOf(scheme.primary, scheme.tertiary))
        @Composable fun line(width: Int, modifier: Modifier = Modifier) = Box(modifier.width(width.dp).height(4.dp).background(ink, RoundedCornerShape(2.dp)))
        Box(Modifier.fillMaxWidth().height(72.dp).clip(RoundedCornerShape(10.dp)).background(scheme.surface)) {
            when (header) {
                AlbumHeader.CARD -> Row(Modifier.fillMaxSize().padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) { line(30); line(20) }
                    Box(Modifier.size(30.dp).background(cover, RoundedCornerShape(8.dp)))
                }
                AlbumHeader.POSTER -> Column(Modifier.fillMaxSize().padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.size(40.dp).background(cover, RoundedCornerShape(8.dp)))
                    line(34); line(22)
                }
                AlbumHeader.BANNER -> Box(Modifier.fillMaxSize()) {
                    Box(Modifier.fillMaxSize().background(cover))
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to scheme.surface)))
                    Column(Modifier.align(Alignment.BottomStart).padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) { line(40); line(26) }
                }
            }
        }
        Text(header.label, style = MaterialTheme.typography.labelLarge, color = ink)
    }
}

@Composable
internal fun ArtistPageControls(editor: PageEditor) {
    val artist = editor.pages.artist
    fun set(change: ArtistPageOptions) = editor.set { it.copy(artist = change) }
    NumberSlider("Portrait height", artist.headerHeight, 60..130, "artist_height", { "$it%" }) { set(artist.copy(headerHeight = it)) }
    ChoiceChips("Name", TitlePlace.entries, artist.titlePlace, "artist_title") { set(artist.copy(titlePlace = it)) }
    SettingsToggleRow("Bold name", "Heavier letters for the artist's name", artist.boldTitle, { set(artist.copy(boldTitle = it)) }, "toggle_artist_bold")
    OrderedSwitches("On the page", ArtistPart.entries, artist.parts, "artist_parts") { set(artist.copy(parts = it)) }
    ResetButton("Reset artist pages", artist != ArtistPageOptions(), "reset_artist") { set(ArtistPageOptions()) }
}

@Composable
internal fun GestureControls(editor: PageEditor) {
    val actions = editor.pages.actions
    fun set(change: ActionOptions) = editor.set { it.copy(actions = change) }
    ChoiceChips("Tap a song", TapAction.entries, actions.tap, "action_tap") { set(actions.copy(tap = it)) }
    ChoiceChips("Hold a song", LongPressAction.entries, actions.longPress, "action_hold") { set(actions.copy(longPress = it)) }
    ChoiceChips("Swipe right", SwipeAction.entries, actions.swipeRight, "action_swipe_right") { set(actions.copy(swipeRight = it)) }
    ChoiceChips("Swipe left", SwipeAction.entries, actions.swipeLeft, "action_swipe_left") { set(actions.copy(swipeLeft = it)) }
    SettingsToggleRow("Open the player on play", "Starting a song or an album brings up the full player", actions.expandPlayer, { set(actions.copy(expandPlayer = it)) }, "toggle_expand_player")
    ChoiceChips("Open Ondalune on", StartPage.entries, actions.startPage, "action_start") { set(actions.copy(startPage = it)) }
    ResetButton("Reset taps and swipes", actions != ActionOptions(), "reset_actions") { set(ActionOptions()) }
}

/** Whether [section] has anything of its own to change. */
internal fun HomeSection.hasOptions() = this == HomeSection.QUICK_ACTIONS || this in HomeRow.Sections

/** What one row of Home can change, opened from the gear on it. */
@Composable
internal fun HomeRowControls(section: HomeSection, editor: PageEditor) {
    val home = editor.pages.home
    fun set(change: HomeOptions) = editor.set { it.copy(home = change) }
    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (section == HomeSection.QUICK_ACTIONS) {
            OrderedSwitches("Shortcuts, up to ${PageOptionFields.QuickActions.count.last}", HomeAction.entries, home.quickActions, "quick_actions", PageOptionFields.QuickActions.count.last) {
                set(home.copy(quickActions = it))
            }
        } else {
            val row = home.row(section)
            val tag = "home_row_${section.name.lowercase()}"
            // The library decides how many mixes there are.
            if (section != HomeSection.MIXES) NumberSlider("Up to", row.items, HomeRow.Items, "${tag}_items", { "$it items" }) { set(home.with(section, row.copy(items = it))) }
            ChoiceChips("Size", ItemSize.entries, row.size, "${tag}_size") { set(home.with(section, row.copy(size = it))) }
        }
    }
}
