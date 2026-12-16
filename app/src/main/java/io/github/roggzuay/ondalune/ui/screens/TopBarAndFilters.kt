package io.github.roggzuay.ondalune.ui.screens

import io.github.roggzuay.ondalune.ui.components.deviceIcon
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion
import io.github.roggzuay.ondalune.data.model.countOf
import androidx.compose.material3.LoadingIndicator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import io.github.roggzuay.ondalune.data.model.TabletNavPlace
import io.github.roggzuay.ondalune.ui.components.tabletDesk
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.OfflineDownloadState
import io.github.roggzuay.ondalune.ui.theme.cornerShape
import io.github.roggzuay.ondalune.ui.viewmodel.LibraryFilters
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.ui.viewmodel.LibrarySourceChoice
import io.github.roggzuay.ondalune.data.model.OfflineSummary

/**
 * Minimal app bar: the tab's title on the left, icon actions on the right. Search
 * opens in place of the title, so no search field sits on screen until it's wanted.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OndaluneTopBar(
    title: String,
    searchQuery: String,
    searchOpen: Boolean,
    statusBanner: String?,
    filtersActive: Boolean,
    isSettingsActive: Boolean,
    bannerBusy: Boolean = false,
    onQueryChange: (String) -> Unit,
    onSearchOpenChange: (Boolean) -> Unit,
    /** The keyboard's search key. */
    onSubmitSearch: () -> Unit,
    onOpenFilters: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismissBanner: () -> Unit,
    /** Off when the person took Search off this bar; it is then always on the navigation bar. */
    showSearch: Boolean = true,
    /** Shown as a back arrow before the title, for a page inside a destination. */
    onBack: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 4.dp)
    ) {
        AnimatedContent(
            targetState = searchOpen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "topBarSearch"
        ) { searching ->
            if (searching) {
                SearchRow(
                    query = searchQuery,
                    onQueryChange = onQueryChange,
                    onSubmit = onSubmitSearch,
                    onClose = {
                        onQueryChange("")
                        onSearchOpenChange(false)
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(
                            onClick = onBack,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.offset(x = (-12).dp).testTag("settings_back_button")
                        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (showSearch) IconButton(
                        onClick = { onSearchOpenChange(true) },
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.testTag("top_bar_search_button")
                    ) { Icon(Icons.Filled.Search, contentDescription = "Search") }
                    if (!isSettingsActive) {
                        IconButton(
                            onClick = onOpenFilters,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.testTag("top_bar_filter_button")
                        ) {
                            BadgedBox(badge = { if (filtersActive) Badge() }) {
                                Icon(Icons.Filled.FilterList, contentDescription = "Library filter")
                            }
                        }
                    }
                    // A tablet has Settings in its sidebar, when it has one.
                    if (isTabletWidth() && tabletDesk().navPlace == TabletNavPlace.SIDE) Unit else if (isSettingsActive) {
                        FilledTonalIconButton(
                            onClick = onOpenSettings,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.testTag("top_bar_settings_button")
                        ) { Icon(Icons.Filled.Settings, contentDescription = "Settings") }
                    } else {
                        IconButton(
                            onClick = onOpenSettings,
                            shapes = IconButtonDefaults.shapes(),
                            modifier = Modifier.testTag("top_bar_settings_button")
                        ) { Icon(Icons.Filled.Settings, contentDescription = "Settings") }
                    }
                }
            }
        }

        AnimatedVisibility(visible = !statusBanner.isNullOrBlank()) {
            Surface(
                shape = cornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp, top = 4.dp)
                    .clickable { onDismissBanner() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (bannerBusy) {
                        LoadingIndicator(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                    // A new message fades over the old one instead of swapping in place.
                    AnimatedContent(
                        targetState = statusBanner.orEmpty(),
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "bannerText",
                        modifier = Modifier.weight(1f)
                    ) { message ->
                        Text(
                            text = message,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        Icons.Filled.Clear,
                        contentDescription = "Dismiss",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SearchRow(query: String, onQueryChange: (String) -> Unit, onSubmit: () -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focus.requestFocus() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClose, shapes = IconButtonDefaults.shapes()) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close search")
        }
        TextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Songs, albums, artists, genres", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.testTag("clear_search_query_icon_button")) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSubmit(); keyboard?.hide() }),
            shape = cornerShape(28.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus)
                .testTag("opensubsonic_search_bar")
        )
    }
}

/**
 * Bottom sheet behind the top bar's filter icon: library-wide filters, the active server with a
 * sync action, and shortcuts to switch server or open settings.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryFilterSheet(
    filters: LibraryFilters,
    /** The library's sources; with more than one, the sheet offers to show just one of them. */
    sources: List<LibrarySourceChoice>,
    /** What plays without a connection, for the Downloaded switch. */
    offline: OfflineSummary,
    serverName: String,
    trackCount: Int,
    isSyncing: Boolean,
    onChange: (LibraryFilters) -> Unit,
    onSync: () -> Unit,
    onSwitchServer: () -> Unit,
    onOpenDownloads: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp, bottom = 16.dp)) {
                Icon(Icons.Filled.FilterList, contentDescription = null)
                Spacer(Modifier.width(16.dp))
                Text("Library filter", style = MaterialTheme.typography.headlineSmall)
            }

            if (sources.size > 1) {
                SourcePicker(sources, filters.onlySourceId?.takeIf { id -> sources.any { it.id == id } }) {
                    onChange(filters.copy(onlySourceId = it))
                }
                Spacer(Modifier.height(12.dp))
            }

            Surface(modifier = Modifier.fillMaxWidth().testTag("filter_switches"), shape = cornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Column {
                    FilterSwitchRow(
                        "Downloaded",
                        offline.description?.let { "Plays without a connection: $it" } ?: "Nothing downloaded yet: tap the cloud on a song or album",
                        filters.downloadedOnly
                    ) {
                        onChange(filters.copy(downloadedOnly = it))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                    FilterSwitchRow("Hide short tracks", "Skits, intros and interludes under a minute", filters.hideShortTracks) {
                        onChange(filters.copy(hideShortTracks = it))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceContainer)
                    FilterSwitchRow("Lossless only", "FLAC, ALAC, WAV and other lossless formats", filters.losslessOnly) {
                        onChange(filters.copy(losslessOnly = it))
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Surface(shape = cornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                ListItem(
                    leadingContent = { Icon(Icons.Filled.Cloud, contentDescription = null) },
                    headlineContent = { Text(serverName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { Text(if (isSyncing) "Syncing…" else "${countOf(trackCount, "track")} in library") },
                    trailingContent = {
                        TextButton(onClick = onSync, enabled = !isSyncing, shapes = ButtonDefaults.shapes()) {
                            Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync")
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                )
            }

            Spacer(Modifier.height(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onSwitchServer, shapes = ButtonDefaults.shapes()) {
                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Switch server")
                }
                TextButton(onClick = onOpenDownloads, shapes = ButtonDefaults.shapes(), modifier = Modifier.testTag("filter_sheet_downloads")) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Downloads")
                }
            }
        }
    }
}

/**
 * Which sources the library shows: every one, or just one (only the server, only YouTube Music).
 * Home, Library, search and Playlists all follow it; nothing is removed, and it stays until changed.
 */
@Composable
private fun SourcePicker(sources: List<LibrarySourceChoice>, selected: Long?, onSelect: (Long?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val current = sources.firstOrNull { it.id == selected }
    val name = current?.name ?: "Everything"
    val songs = current?.songCount ?: sources.sumOf { it.songCount }
    val turn by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = if (LocalReducedMotion.current) snap() else MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "librarySourceArrow"
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.fillMaxWidth()) {
            Surface(
                onClick = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth().onSizeChanged { width = it.width }.testTag("filter_source_picker")
                    .semantics { stateDescription = "$name, ${if (expanded) "expanded" else "collapsed"}" },
                shape = cornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    Modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(current?.kind?.icon ?: Icons.Filled.LibraryMusic, contentDescription = null, modifier = Modifier.size(22.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Show music from", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$name · ${countOf(songs, "song")}", style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Filled.ExpandMore, contentDescription = null, modifier = Modifier.rotate(turn))
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.width(with(density) { width.toDp() })
            ) {
                SourceMenuItem("Everything", sources.sumOf { it.songCount }, Icons.Filled.LibraryMusic, selected == null, "all") {
                    expanded = false
                    onSelect(null)
                }
                sources.forEach { source ->
                    SourceMenuItem(source.name, source.songCount, source.kind.icon, selected == source.id, source.id.toString()) {
                        expanded = false
                        onSelect(source.id)
                    }
                }
            }
        }
        Text(
            current?.let { "Home, Library and Playlists show only ${it.name}." }
                ?: "Home, Library and Playlists mix every source.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

private val SourceType.icon: ImageVector
    get() = when (this) {
        SourceType.YOUTUBE_MUSIC -> Icons.Filled.SmartDisplay
        SourceType.LOCAL -> deviceIcon
        else -> Icons.Filled.Dns
    }

@Composable
private fun SourceMenuItem(name: String, songs: Int, icon: ImageVector, selected: Boolean, tag: String, onClick: () -> Unit) {
    DropdownMenuItem(
        onClick = onClick,
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp)) },
        trailingIcon = { if (selected) Icon(Icons.Filled.Check, contentDescription = null) },
        text = {
            Column {
                Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(countOf(songs, "song"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        modifier = Modifier.testTag("filter_source_$tag").semantics { this.selected = selected }
    )
}

@Composable
private fun FilterSwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(subtitle) },
        trailingContent = { Switch(checked = checked, onCheckedChange = onChange) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable { onChange(!checked) }
    )
}

/**
 * Lets go of the search field, and so the keyboard, as soon as a list under it is dragged up or
 * down: the results are what you want to see by then.
 */
@Composable
internal fun Modifier.hideKeyboardOnScroll(): Modifier {
    val focus = LocalFocusManager.current
    val connection = remember(focus) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > abs(available.x)) focus.clearFocus()
                return Offset.Zero
            }
        }
    }
    return nestedScroll(connection)
}

/**
 * What the open search shows before anything is typed: the recent searches, newest first, each
 * one tap from its results. With none yet it says what can be searched; dragging it then closes
 * the search, as there is nothing under the field to look at.
 */
@Composable
fun RecentSearchesPanel(
    searches: List<String>,
    onPick: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
    onClose: () -> Unit
) {
    if (searches.isEmpty()) {
        val latestClose by rememberUpdatedState(onClose)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectVerticalDragGestures { _, _ -> latestClose() } }
                .padding(horizontal = 24.dp, vertical = 16.dp)
                .testTag("recent_searches_empty")
        ) {
            Text("Search your library", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "Songs, albums, artists, genres and folders. What you search for shows up here next time.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .hideKeyboardOnScroll()
            .testTag("recent_searches_list"),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent searches", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = onClearAll, modifier = Modifier.testTag("clear_recent_searches")) { Text("Clear") }
            }
        }
        items(searches, key = { it }) { query ->
            Row(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .clickable { onPick(query) }
                    .padding(start = 24.dp, end = 8.dp)
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(20.dp))
                Text(query, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                IconButton(onClick = { onRemove(query) }) {
                    Icon(Icons.Filled.Close, contentDescription = "Remove $query from recent searches", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
