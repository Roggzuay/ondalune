@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package io.github.roggzuay.ondalune.ui.screens

import io.github.roggzuay.ondalune.ui.components.deviceIcon
import io.github.roggzuay.ondalune.data.model.deviceWord
import io.github.roggzuay.ondalune.ui.components.belowTopBar
import io.github.roggzuay.ondalune.ui.components.underTopBar
import io.github.roggzuay.ondalune.ui.components.LocalTopBarRoom
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import io.github.roggzuay.ondalune.data.model.HomeRow
import io.github.roggzuay.ondalune.data.model.ItemSize
import io.github.roggzuay.ondalune.data.model.AlbumPageOptions
import io.github.roggzuay.ondalune.data.model.AlbumBackdrop
import io.github.roggzuay.ondalune.data.model.AlbumHeader
import io.github.roggzuay.ondalune.data.model.TitlePlace
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.filled.Tune
import io.github.roggzuay.ondalune.ui.screens.appearance.LocalPageEditor
import io.github.roggzuay.ondalune.ui.screens.appearance.CustomizePageSheet
import io.github.roggzuay.ondalune.ui.screens.appearance.CustomPage
import io.github.roggzuay.ondalune.data.model.ActionOptions
import io.github.roggzuay.ondalune.data.model.LibraryOptions
import io.github.roggzuay.ondalune.data.model.LibraryShortcut
import io.github.roggzuay.ondalune.data.model.LongPressAction
import io.github.roggzuay.ondalune.data.model.SwipeAction
import io.github.roggzuay.ondalune.data.model.TapAction
import io.github.roggzuay.ondalune.ui.components.NavigationEntries
import io.github.roggzuay.ondalune.ui.components.byline
import io.github.roggzuay.ondalune.ui.components.face
import io.github.roggzuay.ondalune.ui.components.facts
import io.github.roggzuay.ondalune.ui.components.run
import io.github.roggzuay.ondalune.ui.components.tileColumns
import io.github.roggzuay.ondalune.ui.components.ExpressiveNavItem
import io.github.roggzuay.ondalune.ui.components.TrackSourceIndicator
import io.github.roggzuay.ondalune.ui.components.BlurredCoverPage
import io.github.roggzuay.ondalune.ui.components.LocalPageBackdrop
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.luminance
import android.os.Build
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.roggzuay.ondalune.ui.components.LocalHold
import io.github.roggzuay.ondalune.ui.components.HoldTarget
import io.github.roggzuay.ondalune.data.model.countOf
import io.github.roggzuay.ondalune.data.model.isOnDevice
import io.github.roggzuay.ondalune.data.model.canDownload
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.rememberUpdatedState
import io.github.roggzuay.ondalune.data.model.hasGenre
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.SwipeToDismissBox
import io.github.roggzuay.ondalune.ui.components.SelectedBadge
import io.github.roggzuay.ondalune.data.model.genreList
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.FilledTonalButton
import io.github.roggzuay.ondalune.data.model.HomeSection
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.ui.screens.hero.HomeHero
import io.github.roggzuay.ondalune.data.model.PlayedSound
import io.github.roggzuay.ondalune.data.model.LibraryMix
import io.github.roggzuay.ondalune.ui.theme.LocalStyleSpec
import io.github.roggzuay.ondalune.ui.theme.LocalSongScheme
import io.github.roggzuay.ondalune.ui.components.ViewModeMenuButton
import io.github.roggzuay.ondalune.ui.components.collectionEntries
import io.github.roggzuay.ondalune.ui.components.CollectionEntry
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.IconButton
import io.github.roggzuay.ondalune.ui.components.TrackOptionsSheet
import io.github.roggzuay.ondalune.ui.components.UpdateBanner
import io.github.roggzuay.ondalune.data.network.AppUpdate
import io.github.roggzuay.ondalune.ui.components.LocalDownloads
import io.github.roggzuay.ondalune.ui.components.DownloadButton
import io.github.roggzuay.ondalune.ui.components.downloadStatusOf
import io.github.roggzuay.ondalune.ui.components.LocalTrackSelection
import io.github.roggzuay.ondalune.ui.components.SelectableTracks
import io.github.roggzuay.ondalune.ui.components.TrackSelection
import io.github.roggzuay.ondalune.ui.components.LocalTrackActions
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelfKind
import io.github.roggzuay.ondalune.ui.theme.colors
import io.github.roggzuay.ondalune.ui.theme.cornerShape
import io.github.roggzuay.ondalune.ui.theme.monoLabelSmall
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelves
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.lerp
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.roggzuay.ondalune.ui.components.tabletDesk
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.AlbumListType
import io.github.roggzuay.ondalune.data.model.ArtworkShapeMode
import io.github.roggzuay.ondalune.data.model.EqualizerPreset
import io.github.roggzuay.ondalune.data.model.LibrarySortOption
import io.github.roggzuay.ondalune.data.model.LibraryViewMode
import io.github.roggzuay.ondalune.data.model.OfflineDownloadState
import io.github.roggzuay.ondalune.data.model.ShuffleMode
import io.github.roggzuay.ondalune.data.model.SubsonicAlbum
import io.github.roggzuay.ondalune.data.model.SubsonicArtist
import io.github.roggzuay.ondalune.data.model.SubsonicDownloadEntity
import io.github.roggzuay.ondalune.data.model.SubsonicFolder
import io.github.roggzuay.ondalune.data.model.SubsonicGenre
import io.github.roggzuay.ondalune.data.model.SubsonicPlaylist
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TabDisplayPreference
import io.github.roggzuay.ondalune.ui.components.AnimatedAudioBarsIndicator
import io.github.roggzuay.ondalune.ui.components.ExpressiveArtwork
import io.github.roggzuay.ondalune.ui.components.ExpressiveBounceIconButton
import io.github.roggzuay.ondalune.ui.components.FavouriteHeartIcon
import io.github.roggzuay.ondalune.ui.components.LocalHapticFeedbackManager
import io.github.roggzuay.ondalune.ui.components.SpringPressableSurface
import io.github.roggzuay.ondalune.ui.components.formatDurationSec
import io.github.roggzuay.ondalune.ui.viewmodel.LibraryFilterTab
import io.github.roggzuay.ondalune.ui.viewmodel.LibraryQueries
import kotlinx.coroutines.Job
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.filled.Refresh
import io.github.roggzuay.ondalune.ui.components.DownloadsHint
import io.github.roggzuay.ondalune.data.model.compactQuality
import io.github.roggzuay.ondalune.ui.components.UpdateIndicator

/**
 * Home ("Listen Now") Screen with Pull-Down Quick Sync (popping a Material 3 Expressive morphing
 * icon from the top-center camera cutout), Material You Dynamic Hero Card, Plump Category Filter
 * Boxes, Album Carousel and the Home sections in the user's order.
 */
@Composable
fun ListenNowHomeScreen(
    albums: List<SubsonicAlbum>,
    tracks: List<SubsonicTrack>,
    selectedListType: AlbumListType,
    activeEqPreset: EqualizerPreset,
    currentTrackId: String?,
    isPlaying: Boolean,
    shuffleMode: ShuffleMode = ShuffleMode.OFF,
    selectedAlbumId: String? = null,
    onSelectListType: (AlbumListType) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onCloseAlbumDetail: () -> Unit = {},
    onPlayAlbum: (String, Boolean) -> Unit,
    onPlayTrack: (SubsonicTrack) -> Unit,
    onToggleStarTrack: (SubsonicTrack) -> Unit,
    onOpenSonicLab: () -> Unit,
    onStartSmartShuffle: (startAfter: Job?) -> Job? = { null },
    onNewYourMix: () -> Unit = {},
    onOpenPlayerFromMix: () -> Unit = {},
    onPullProgressChange: (Float) -> Unit = {},
    onQuickSync: () -> Unit = {},
    shelves: HomeShelves = HomeShelves(),
    openShelf: HomeShelfKind? = null,
    scrollToTopSignal: Int = 0,
    onOpenShelf: (HomeShelfKind?) -> Unit = {},
    onPlayTrackFrom: (SubsonicTrack, List<SubsonicTrack>) -> Unit = { track, _ -> onPlayTrack(track) },
    homeSections: List<HomeSection> = emptyList(),
    /** Recent plays that changed the sound, for the Sound Profiles card. */
    soundPlays: List<PlayedSound> = emptyList(),
    /** Play a song again with the sound it had that time. */
    onPlaySound: (PlayedSound) -> Unit = {},
    onOpenSoundProfiles: () -> Unit = {},
    onSetHomeSections: (List<HomeSection>) -> Unit = {},
    onResetHomeSections: () -> Unit = {},
    availableUpdate: AppUpdate? = null,
    onViewUpdate: () -> Unit = {},
    onLaterUpdate: () -> Unit = {},
    /** "Later" was pressed: the update shows as a small indicator instead of the banner. */
    updateFolded: Boolean = false,
    showDownloadsHint: Boolean = false,
    onShowDownloads: () -> Unit = {},
    onDismissDownloadsHint: () -> Unit = {},
    /** Pass a state held above the tab's content to come back to the same scroll position. */
    listState: LazyListState = rememberLazyListState(),
    onPlayMix: (LibraryMix) -> Unit = {},
    /**
     * Opens the sheet where a mix is made to order. No default: a callback that silently does
     * nothing is how this feature shipped unreachable in the first place, with the build green.
     */
    onMakeAMix: () -> Unit,
    /** Your Mix launch, read by the shell to draw the zoom over its bars too. */
    heroLaunch: HeroLaunch = remember { HeroLaunch() },
    /** The hero's style, and where a change to it goes. */
    settings: PlayerCustomizationSettings = PlayerCustomizationSettings(),
    look: LookActions = LookActions()
) {
    var showLayoutEditor by remember { mutableStateOf(false) }
    val sections = homeSections.ifEmpty { LocalStyleSpec.current.defaultHome }
    val home = LocalStyleSpec.current.pages.home
    // If an album was opened from the Home screen, render AlbumDetailSubScreen right here
    // so pressing Back returns directly to the Home screen!
    val detailAlbum = albums.find { it.id == selectedAlbumId }
    if (detailAlbum != null) {
        BackHandler { onCloseAlbumDetail() }
        val albumTracks = tracks.filter { it.albumId == detailAlbum.id }
        AlbumDetailSubScreen(
            album = detailAlbum,
            tracks = albumTracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = onCloseAlbumDetail,
            onPlayAll = { onPlayAlbum(detailAlbum.id, false) },
            onShuffleAll = { onPlayAlbum(detailAlbum.id, true) },
            onPlayTrack = { onPlayTrackFrom(it, albumTracks) },
            onToggleStar = onToggleStarTrack
        )
        return
    }

    // A shelf's "More" page: the complete list behind that Home row.
    if (openShelf != null) {
        BackHandler { onOpenShelf(null) }
        val shelfTracks = shelves.tracksFor(openShelf)
        if (shelfTracks != null) {
            GenreOrFolderDetailSubScreen(
                title = openShelf.title,
                subtitle = "${countOf(shelfTracks.size, "track")}",
                tracks = shelfTracks,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                onBack = { onOpenShelf(null) },
                onPlayAll = { shelfTracks.firstOrNull()?.let { onPlayTrackFrom(it, shelfTracks) } },
                onPlayTrack = { onPlayTrackFrom(it, shelfTracks) },
                onToggleStar = onToggleStarTrack
            )
        } else {
            AlbumGridSubScreen(
                title = openShelf.title,
                albums = shelves.albumsFor(openShelf),
                onBack = { onOpenShelf(null) },
                onOpenAlbum = onOpenAlbum,
                onPlayAlbum = onPlayAlbum
            )
        }
        return
    }

    val featuredAlbum = albums.firstOrNull()
    ScrollToTopOnSignal(listState, scrollToTopSignal)
    val hapticManager = LocalHapticFeedbackManager.current
    var pullDistancePx by remember { mutableFloatStateOf(0f) }
    val syncTriggerThresholdPx = 140f

    val pullSyncConnection = remember(listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (pullDistancePx > 0f && available.y < 0f) {
                    val consumed = available.y.coerceAtLeast(-pullDistancePx)
                    pullDistancePx = (pullDistancePx + consumed).coerceAtLeast(0f)
                    onPullProgressChange((pullDistancePx / syncTriggerThresholdPx).coerceIn(0f, 1f))
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                if (source == NestedScrollSource.UserInput && atTop && available.y > 0f) {
                    val prev = pullDistancePx
                    pullDistancePx = (pullDistancePx + available.y * 0.65f).coerceAtMost(syncTriggerThresholdPx * 1.35f)
                    if (prev < syncTriggerThresholdPx && pullDistancePx >= syncTriggerThresholdPx) {
                        hapticManager?.performSubtleTick()
                    }
                    onPullProgressChange((pullDistancePx / syncTriggerThresholdPx).coerceIn(0f, 1f))
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullDistancePx >= syncTriggerThresholdPx * 0.85f) {
                    hapticManager?.performPlayPauseTransition(isStartingPlay = true)
                    onQuickSync()
                }
                pullDistancePx = 0f
                onPullProgressChange(0f)
                return Velocity.Zero
            }
        }
    }

    // The banner can arrive after Home is drawn. A list keeps its first item in place when rows are
    // inserted above it, which would hide the banner just off the top, so near the top show it
    // instead. Only when it first arrives: coming back to Home keeps your scroll position.
    var bannerVersion by remember { mutableStateOf(availableUpdate?.version) }
    LaunchedEffect(availableUpdate?.version) {
        val arrived = availableUpdate?.version
        if (arrived != null && bannerVersion == null && listState.firstVisibleItemIndex <= 1) {
            listState.requestScrollToItem(0)
        }
        bannerVersion = arrived
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(pullSyncConnection)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("listen_now_home_list"),
            contentPadding = PaddingValues(bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
        if (availableUpdate != null) item(key = "update") {
            if (updateFolded) {
                Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    UpdateIndicator(availableUpdate, onClick = onViewUpdate)
                }
            } else UpdateBanner(
                availableUpdate,
                onView = onViewUpdate,
                onLater = onLaterUpdate,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
        if (showDownloadsHint) item(key = "downloads_hint") {
            DownloadsHint(onShow = onShowDownloads, onDismiss = onDismissDownloadsHint, modifier = Modifier.padding(horizontal = 12.dp))
        }
        sections.forEach { section ->
            when (section) {
                HomeSection.YOUR_MIX -> item(key = "your_mix") {
                    HomeHero(
                        settings = settings,
                        look = look,
                        shelves = shelves,
                        onPlay = onStartSmartShuffle,
                        onNewMix = onNewYourMix,
                        onMakeAMix = onMakeAMix,
                        onOpenPlayer = onOpenPlayerFromMix,
                        heroLaunch = heroLaunch
                    )
                }
                HomeSection.MIXES -> if (shelves.mixes.isNotEmpty()) item(key = "mixes") {
                    Box(Modifier.launchArrival(x = (-80).dp, y = 100.dp, order = 3)) {
                    MixesShelf(shelves.mixes, onPlayMix, onMakeAMix, home.row(HomeSection.MIXES).size)
                    }
                }
                HomeSection.QUICK_ACTIONS -> item(key = "quick_actions") {
                    HomeQuickActions(
                        onOpenShelf = onOpenShelf,
                        onShuffle = { onStartSmartShuffle(null) },
                        onMakeAMix = onMakeAMix,
                        chosen = home.quickActions
                    )
                }
                HomeSection.FEATURED -> if (featuredAlbum != null) item(key = "featured") {
                    FeaturedAlbumHeroCard(
                        album = featuredAlbum,
                        onOpenAlbum = { onOpenAlbum(featuredAlbum.id) },
                        onPlayAlbum = { onPlayAlbum(featuredAlbum.id, false) },
                        onShuffleAlbum = { onPlayAlbum(featuredAlbum.id, true) }
                    )
                }
                HomeSection.JUMP_BACK_IN -> if (shelves.jumpBackIn.isNotEmpty()) item(key = "shelf_jump") {
                    TrackShelf(HomeShelfKind.JUMP_BACK_IN.title, shelves.jumpBackIn, currentTrackId, onPlayTrackFrom, home.row(HomeSection.JUMP_BACK_IN)) { onOpenShelf(HomeShelfKind.JUMP_BACK_IN) }
                }
                HomeSection.RECENTLY_ADDED -> if (shelves.recentlyAdded.isNotEmpty()) item(key = "shelf_added") {
                    Box(Modifier.launchArrival(x = 80.dp, y = 100.dp, order = 4)) {
                    AlbumShelf(HomeShelfKind.RECENTLY_ADDED.title, shelves.recentlyAdded, onOpenAlbum, onPlayAlbum, home.row(HomeSection.RECENTLY_ADDED)) { onOpenShelf(HomeShelfKind.RECENTLY_ADDED) }
                    }
                }
                HomeSection.FAVOURITE_TRACKS -> if (shelves.favouriteTracks.isNotEmpty()) item(key = "shelf_fav") {
                    TrackShelf(HomeShelfKind.FAVOURITE_TRACKS.title, shelves.favouriteTracks, currentTrackId, onPlayTrackFrom, home.row(HomeSection.FAVOURITE_TRACKS)) { onOpenShelf(HomeShelfKind.FAVOURITE_TRACKS) }
                }
                HomeSection.MOST_PLAYED -> if (shelves.mostPlayed.isNotEmpty()) item(key = "shelf_most") {
                    TrackShelf(HomeShelfKind.MOST_PLAYED.title, shelves.mostPlayed, currentTrackId, onPlayTrackFrom, home.row(HomeSection.MOST_PLAYED)) { onOpenShelf(HomeShelfKind.MOST_PLAYED) }
                }
                HomeSection.TOP_ARTISTS -> item(key = "top_artists") {
                    TopArtistsShelf(shelves, home.row(HomeSection.TOP_ARTISTS)) { ShelfHeader("Top artists", onMore = null) }
                }
                HomeSection.RECENTLY_PLAYED -> if (shelves.recentlyPlayed.isNotEmpty()) item(key = "shelf_recent") {
                    AlbumShelf(HomeShelfKind.RECENTLY_PLAYED.title, shelves.recentlyPlayed, onOpenAlbum, onPlayAlbum, home.row(HomeSection.RECENTLY_PLAYED)) { onOpenShelf(HomeShelfKind.RECENTLY_PLAYED) }
                }
                HomeSection.REDISCOVER -> if (shelves.rediscover.isNotEmpty()) item(key = "shelf_rediscover") {
                    AlbumShelf(HomeShelfKind.REDISCOVER.title, shelves.rediscover, onOpenAlbum, onPlayAlbum, home.row(HomeSection.REDISCOVER)) { onOpenShelf(HomeShelfKind.REDISCOVER) }
                }
                HomeSection.SOUND_PROFILES -> if (soundPlays.isNotEmpty()) item(key = "shelf_sound_profiles") {
                    SoundProfilesShelf(soundPlays, currentTrackId, onPlaySound, onOpenSoundProfiles, home.row(HomeSection.SOUND_PROFILES))
                }
            }
        }
        item(key = "customize_home") { CustomizeHomeButton { showLayoutEditor = true } }
        }
    }
    if (showLayoutEditor) {
        HomeLayoutSheet(
            customSections = homeSections,
            onChange = onSetHomeSections,
            onReset = onResetHomeSections,
            onDismiss = { showLayoutEditor = false }
        )
    }
}

/**
 * Glass over an album page's cover: darkening on a dark page, milky on a light one, so the words
 * keep their contrast whatever colour the cover is.
 */
@Composable
private fun glassTint(): Color {
    val surface = MaterialTheme.colorScheme.surface
    return surface.copy(alpha = if (surface.luminance() < 0.5f) 0.34f else 0.5f)
}

/** The glass's hairline rim, catching the light along the top edge and fading down the sides. */
@Composable
private fun glassRim(): BorderStroke {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return BorderStroke(
        1.dp,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = if (dark) 0.24f else 0.7f), Color.White.copy(alpha = if (dark) 0.05f else 0.25f))
        )
    )
}

/** Play and shuffle, as every album header shows them. [frosted]: over a cover, where a solid disc reads as a hole. */
@Composable
internal fun AlbumPlayButtons(onPlayAlbum: () -> Unit, onShuffleAlbum: () -> Unit, frosted: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SpringPressableSurface(
            onClick = onPlayAlbum,
            color = MaterialTheme.colorScheme.primary,
            cornerRadius = 18.dp,
            modifier = Modifier
                .height(46.dp)
                .testTag("hero_play_album_button")
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .height(46.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Play",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        }

        ExpressiveBounceIconButton(
            onClick = onShuffleAlbum,
            size = 46.dp,
            // On glass a solid button reads as a hole; a faint pane of its own does not.
            containerColor = if (frosted) scheme.onSurface.copy(alpha = 0.12f) else scheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Icon(
                imageVector = Icons.Filled.Shuffle,
                contentDescription = "Shuffle Album",
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun FeaturedAlbumHeroCard(
    album: SubsonicAlbum,
    featured: Boolean = true,
    onOpenAlbum: () -> Unit,
    onPlayAlbum: () -> Unit,
    onShuffleAlbum: () -> Unit,
    /**
     * The page's blurred cover, when the card sits on one: the card turns to frosted glass that
     * shows the cover behind it, blurred again and tinted, with a light rim. Before Android 12,
     * which has no blur, the card stays solid.
     */
    glass: HazeState? = null,
    /** How an album's own page wants its header. */
    page: AlbumPageOptions = AlbumPageOptions()
) {
    val centred = page.titlePlace == TitlePlace.CENTRE
    val spec = LocalStyleSpec.current
    val standard = !spec.artBorder
    val hold = LocalHold.current
    val scheme = MaterialTheme.colorScheme
    val frosted = glass != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dark = scheme.surface.luminance() < 0.5f
    val glassTint = glassTint()

    SpringPressableSurface(
        onClick = onOpenAlbum,
        onLongClick = hold?.let { { it(HoldTarget.Album(album)) } },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag(if (frosted) "album_hero_glass" else "album_hero_card"),
        cornerRadius = 28.dp,
        color = if (frosted) glassTint else scheme.surfaceContainerHigh,
        border = if (frosted) glassRim() else null
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (frosted && glass != null) Modifier
                        .hazeEffect(
                            glass,
                            HazeStyle(backgroundColor = scheme.background, tint = HazeTint(glassTint), blurRadius = 28.dp, noiseFactor = 0.04f)
                        )
                        // The sheen glass throws back from the top corner.
                        .background(
                            Brush.linearGradient(
                                0f to Color.White.copy(alpha = if (dark) 0.10f else 0.22f),
                                0.55f to Color.Transparent
                            )
                        )
                    else Modifier
                )
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = if (centred) Alignment.CenterHorizontally else Alignment.Start
                ) {
                    // On the album's own page the card is its header, so "Featured" would say nothing.
                    if (featured) {
                        Text(
                            text = if (spec.eyebrows) "FEATURED FOR YOU" else "Featured album",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = album.name,
                        style = if (page.boldTitle) MaterialTheme.typography.headlineMediumEmphasized else MaterialTheme.typography.headlineMedium,
                        textAlign = if (centred) TextAlign.Center else null,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Plain text: artist names link only from the full-screen player.
                    Text(
                        text = album.artist,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = listOfNotNull(album.genre.ifBlank { null }, album.year.takeIf { it > 0 }).joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        // The theme's muted grey sinks into a bright cover through the glass.
                        color = if (frosted) scheme.onSurface.copy(alpha = 0.8f) else scheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    AlbumPlayButtons(onPlayAlbum, onShuffleAlbum, frosted)
                }

                Spacer(modifier = Modifier.width(16.dp))

                ExpressiveArtwork(
                    seedHex = album.paletteSeedHex,
                    accentHex = album.accentHex,
                    artStyleIndex = album.artStyleIndex,
                    coverArtUrl = album.coverArtUrl,
                    shapeMode = if (standard) ArtworkShapeMode.SQUIRCLE else ArtworkShapeMode.COOKIE,
                    isSpinning = false,
                    modifier = Modifier.size(116.dp * page.coverSize.factor)
                )
            }
        }
    }
}

/** Scrolls [state] back to the top each time [signal] changes (tab tapped again). */
@Composable
internal fun ScrollToTopOnSignal(state: LazyListState, signal: Int) {
    var seen by remember { mutableIntStateOf(signal) }
    LaunchedEffect(signal) {
        if (signal != seen) {
            seen = signal
            state.animateScrollToItem(0)
        }
    }
}

@Composable
internal fun ShelfHeader(
    title: String,
    onMore: (() -> Unit)?,
    onPlayAll: (() -> Unit)? = null,
    /** Overrides "See all" where the link does something else, like opening the mix dials. */
    moreLabel: String? = null
) {
    val spec = LocalStyleSpec.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 6.dp)
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = if (spec.standardShapes) MaterialTheme.typography.titleLarge
            else MaterialTheme.typography.headlineSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        // A play pill beside the title when the style asks for one; otherwise the quiet link.
        if (onPlayAll != null && spec.shelfPlayButtons) {
            FilledTonalButton(
                onClick = onPlayAll,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("shelf_play_${title.lowercase().replace(' ', '_')}")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Play")
            }
        }
        if (onMore != null) TextButton(
            onClick = onMore,
            shapes = ButtonDefaults.shapes(),
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
            modifier = Modifier.testTag("shelf_more_${title.lowercase().replace(' ', '_')}")
        ) { Text(moreLabel ?: if (spec.eyebrows) "See all" else "More") }
    }
}

// Shelf rows are not keyed on purpose. A keyed LazyRow keeps its first visible item in place when
// items arrive in front of it, so albums a sync added (or the song just played) landed off-screen
// to the left until Home was rebuilt. Unkeyed rows hold their index: at the start, new items show.

@Composable
private fun AlbumShelf(
    title: String,
    albums: List<SubsonicAlbum>,
    onOpenAlbum: (String) -> Unit,
    onPlayAlbum: (String, Boolean) -> Unit,
    row: HomeRow = HomeRow(),
    onMore: () -> Unit
) {
    Column {
        ShelfHeader(title, onMore, onPlayAll = albums.firstOrNull()?.let { first -> { onPlayAlbum(first.id, false) } })
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(albums.take(row.items)) { album ->
                AlbumExpressiveCard(
                    album = album,
                    onClick = { onOpenAlbum(album.id) },
                    onPlayClick = { onPlayAlbum(album.id, false) },
                    size = row.size
                )
            }
        }
    }
}

@Composable
private fun TrackShelf(
    title: String,
    tracks: List<SubsonicTrack>,
    currentTrackId: String?,
    onPlayTrack: (SubsonicTrack, List<SubsonicTrack>) -> Unit,
    row: HomeRow = HomeRow(),
    onMore: () -> Unit
) {
    val hold = LocalHold.current
    Column {
        ShelfHeader(title, onMore, onPlayAll = tracks.firstOrNull()?.let { first -> { onPlayTrack(first, tracks) } })
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(tracks.take(row.items)) { track ->
                val isCurrent = track.id == currentTrackId
                SpringPressableSurface(
                    onClick = { onPlayTrack(track, tracks) },
                    onLongClick = hold?.let { { it(HoldTarget.Song(track)) } },
                    color = Color.Transparent,
                    modifier = Modifier
                        .width(132.dp * row.size.factor)
                        .testTag("shelf_track_${track.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(contentAlignment = Alignment.BottomEnd) {
                            ExpressiveArtwork(
                                seedHex = track.paletteSeedHex,
                                accentHex = track.accentHex,
                                artStyleIndex = track.artStyleIndex,
                                coverArtUrl = track.coverArtUrl,
                                // Shape changes belong to the player; the shelf keeps one cut.
                                modifier = Modifier.size(132.dp * row.size.factor)
                            )
                            TrackSourceIndicator(track, Modifier.align(Alignment.BottomStart).padding(6.dp).widthIn(max = 120.dp))
                        }
                        Text(
                            text = track.title,
                            modifier = Modifier.padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = if (isCurrent) (LocalSongScheme.current ?: MaterialTheme.colorScheme).primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.artist,
                            modifier = Modifier.padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sound Profiles: songs you played with the speed, pitch or reverb changed. Each cover wears a
 * tag saying what was done to it, and tapping one plays the song that way again — whether or not
 * the sound was ever saved.
 */
@Composable
private fun SoundProfilesShelf(
    plays: List<PlayedSound>,
    currentTrackId: String?,
    onPlaySound: (PlayedSound) -> Unit,
    onOpenAll: () -> Unit,
    row: HomeRow = HomeRow()
) {
    val hold = LocalHold.current
    Column {
        ShelfHeader(
            title = HomeSection.SOUND_PROFILES.label,
            onMore = onOpenAll,
            onPlayAll = plays.firstOrNull()?.let { first -> { onPlaySound(first) } }
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(plays.take(row.items)) { played ->
                val track = played.track
                val isCurrent = track.id == currentTrackId
                SpringPressableSurface(
                    onClick = { onPlaySound(played) },
                    onLongClick = hold?.let { { it(HoldTarget.Song(track)) } },
                    color = Color.Transparent,
                    modifier = Modifier
                        .width(132.dp * row.size.factor)
                        .testTag("sound_profile_play_${track.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(contentAlignment = Alignment.BottomStart) {
                            ExpressiveArtwork(
                                seedHex = track.paletteSeedHex,
                                accentHex = track.accentHex,
                                artStyleIndex = track.artStyleIndex,
                                coverArtUrl = track.coverArtUrl,
                                modifier = Modifier.size(132.dp * row.size.factor)
                            )
                            played.ribbon?.let { SoundRibbon(it, played.hadProfile) }
                        }
                        Text(
                            text = track.title,
                            modifier = Modifier.padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = if (isCurrent) (LocalSongScheme.current ?: MaterialTheme.colorScheme).primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = played.snapshot.summary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * The tag across the corner of a cover: what was done to the sound that time. A saved profile
 * wears the app's primary colour; a one-off play wears the quieter tertiary one, so the two read
 * apart at a glance.
 */
@Composable
private fun SoundRibbon(text: String, saved: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        color = if (saved) scheme.primary else scheme.tertiaryContainer,
        contentColor = if (saved) scheme.onPrimary else scheme.onTertiaryContainer,
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp, bottomStart = 4.dp),
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(Icons.Filled.GraphicEq, contentDescription = null, modifier = Modifier.size(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AlbumExpressiveCard(
    album: SubsonicAlbum,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    fillWidth: Boolean = false,
    size: ItemSize = ItemSize.NORMAL
) {
    val standard = !LocalStyleSpec.current.cardTiles
    val hold = LocalHold.current
    SpringPressableSurface(
        onClick = onClick,
        onLongClick = hold?.let { { it(HoldTarget.Album(album)) } },
        color = if (standard) Color.Transparent else MaterialTheme.colorScheme.surfaceContainer,
        cornerRadius = 26.dp,
        modifier = Modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier.width((if (standard) 144.dp else 168.dp) * size.factor))
            .testTag("album_card_${album.id}")
    ) {
        Column(modifier = Modifier.padding(if (standard) 0.dp else 12.dp)) {
            Box(contentAlignment = Alignment.BottomEnd) {
                ExpressiveArtwork(
                    seedHex = album.paletteSeedHex,
                    accentHex = album.accentHex,
                    artStyleIndex = album.artStyleIndex,
                    coverArtUrl = album.coverArtUrl,
                    shapeMode = ArtworkShapeMode.SQUIRCLE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (fillWidth) Modifier.aspectRatio(1f) else Modifier.height(144.dp * size.factor))
                )
                ExpressiveBounceIconButton(
                    onClick = onPlayClick,
                    size = 42.dp,
                    containerColor = Color.Black.copy(alpha = 0.45f),
                    contentColor = Color.White,
                    modifier = Modifier.padding(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play ${album.name}",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = album.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            // Plain text: the whole card opens the album.
            Text(
                text = album.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!standard) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = listOfNotNull("${countOf(album.songCount, "track")}", album.year.takeIf { it > 0 }).joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Lets one swipe do its action once, and only when the finger lifts: dragging back first calls it off. */
private class OneSwipe {
    private var down = false
    private var spent = true

    fun take(): Boolean = (!down && !spent).also { if (it) spent = true }

    val watch = Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            down = true
            spent = false
            // The first pass reaches the row before its own drag does, so the lift is known by then.
            try {
                do { val event = awaitPointerEvent(PointerEventPass.Initial) } while (event.changes.any { it.pressed })
            } finally { down = false }
        }
    }
}

/**
 * Track row used by every list. Until changed, swipe left = play next, swipe right = favourite,
 * long-press = options sheet (or toggle while multi-selecting). A thin progress bar appears while the track
 * downloads.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackExpressiveRow(
    track: SubsonicTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    onToggleStar: () -> Unit,
    downloadEntry: SubsonicDownloadEntity? = null,
    @Suppress("UNUSED_PARAMETER") onDownloadTrack: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onRemoveDownload: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onPlayNext: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onAddToQueue: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    /** Dense one-line row: smaller art, no badges, no heart button. */
    compact: Boolean = false,
    /** On an album's own page every row has the same cover, so the row shows its number instead. */
    trackNumber: Int? = null
) {
    val actions = LocalTrackActions.current
    val selection = LocalTrackSelection.current
    val downloads = LocalDownloads.current
    val haptics = LocalHapticFeedbackManager.current
    val entry = downloadEntry ?: downloads[track.id]
    val isDownloaded = entry?.stateEnum == OfflineDownloadState.COMPLETED
    val isTransferring = entry?.stateEnum == OfflineDownloadState.DOWNLOADING || entry?.stateEnum == OfflineDownloadState.QUEUED
    val selected = selection.isSelected(track.id)
    var showOptions by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    // The playing row wears the playing song's colours, a hint of its cover in the list.
    val lit = LocalStyleSpec.current.nowPlayingRow.colors(LocalSongScheme.current ?: scheme)
    // One fraction drives every playing-row colour, so the highlight fades off the old row while
    // it fades onto the new one.
    val litFraction by animateFloatAsState(
        targetValue = if (isCurrent && !selected) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "nowPlayingRow"
    )
    val page = LocalStyleSpec.current.pages
    val rows = page.lists
    val artSize = (if (compact) 42.dp else 56.dp) * rows.coverSize.factor

    // The swipe state (and its callback) is remembered once per row; read the latest track and
    // callback through these, or a second swipe acts on the track as it was first shown
    // (e.g. favouriting again instead of un-favouriting).
    val latestTrack by rememberUpdatedState(track)
    val latestToggleStar by rememberUpdatedState(onToggleStar)
    val latestGestures by rememberUpdatedState(page.actions)
    val saved = isDownloaded || track.isOnDevice
    val latestSaved by rememberUpdatedState(saved)
    val swipe = remember { OneSwipe() }
    val swipeState = rememberSwipeToDismissBoxState(
        // Asked over and over while a finger drags past the threshold, and once more when it lifts.
        confirmValueChange = { value ->
            if (value != SwipeToDismissBoxValue.Settled && swipe.take()) {
                haptics?.performSubtleTick()
                val action = if (value == SwipeToDismissBoxValue.EndToStart) latestGestures.swipeLeft else latestGestures.swipeRight
                action.run(latestTrack, actions, latestSaved, latestToggleStar)
            }
            false // never dismiss: the row springs back after the action
        },
        positionalThreshold = { it * 0.32f }
    )

    SwipeToDismissBox(
        state = swipeState,
        enableDismissFromStartToEnd = actions != null && !selection.active && page.actions.swipeRight != SwipeAction.NONE,
        enableDismissFromEndToStart = actions != null && !selection.active && page.actions.swipeLeft != SwipeAction.NONE,
        backgroundContent = { TrackSwipeBackground(swipeState.dismissDirection, page.actions, track.starred, saved) },
        modifier = modifier.fillMaxWidth().then(swipe.watch)
    ) {
        SpringPressableSurface(
            onClick = {
                if (selection.active) selection.toggle(track)
                else page.actions.tap.run(track, actions, onPlay) { showOptions = true }
            },
            onLongClick = {
                haptics?.performSubtleTick()
                if (selection.active || page.actions.longPress == LongPressAction.SELECT) selection.toggle(track) else showOptions = true
            },
            color = when {
                selected -> scheme.secondaryContainer
                // Rows sit straight on the page; solid while swiping.
                swipeState.dismissDirection == SwipeToDismissBoxValue.Settled -> Color.Transparent
                else -> scheme.surface
            },
            cornerRadius = 22.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("track_row_${track.id}")
        ) {
            val ink = lerp(LocalContentColor.current, lit.content, litFraction)
            val accent = lerp(scheme.primary, lit.accent, litFraction)
            val muted = lerp(scheme.onSurfaceVariant, lit.content, litFraction)
            // Drawn here, not as the surface colour: a transparent surface and a filled one are
            // different layouts, and switching would rebuild the row (artwork included) mid-fade.
            Column(
                Modifier.background(lit.container.copy(alpha = lit.container.alpha * litFraction), cornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = if (compact) 6.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (trackNumber != null) Box(Modifier.width(32.dp), contentAlignment = Alignment.Center) {
                        if (selected) SelectedBadge() else Text(
                            text = "$trackNumber",
                            style = MaterialTheme.typography.titleSmall,
                            color = lerp(scheme.onSurfaceVariant, lit.accent, litFraction)
                        )
                    } else Box(contentAlignment = Alignment.Center) {
                        ExpressiveArtwork(
                            seedHex = track.paletteSeedHex,
                            accentHex = track.accentHex,
                            artStyleIndex = track.artStyleIndex,
                            coverArtUrl = track.coverArtUrl,
                            styleShape = LocalStyleSpec.current.rowArtShape,
                            modifier = Modifier.size(artSize)
                        )
                        TrackSourceIndicator(track, Modifier.align(Alignment.BottomStart).padding(2.dp), iconOnly = true)
                        if (selected) {
                            Box(
                                Modifier
                                    .size(artSize)
                                    .clip(cornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) { SelectedBadge() }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = lerp(scheme.onSurface, lit.accent, litFraction),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Plain text: the row itself is the play target (names link from full screens).
                        if (rows.lines >= 2) Text(
                            text = track.byline(rows, compact),
                            style = MaterialTheme.typography.bodySmall,
                            color = ink.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val details = !compact && rows.lines >= 3
                        if (details) Spacer(modifier = Modifier.height(4.dp))
                        if (details) Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (LocalStyleSpec.current.codecBadges) Text(
                                // Songs on the phone don't know their sample format: just the file type.
                                text = track.compactQuality(),
                                style = monoLabelSmall(),
                                color = muted
                            )
                            if (!rows.offlineBadge) Unit else if (track.isOnDevice) {
                                Icon(
                                    imageVector = deviceIcon,
                                    contentDescription = "On this $deviceWord",
                                    tint = ink,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else if (isDownloaded) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDone,
                                    contentDescription = "Available offline",
                                    tint = ink,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                // Duration first: on narrow rows the play count is what gets cut.
                                text = track.facts(rows),
                                style = MaterialTheme.typography.labelSmall,
                                color = ink.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (isCurrent) {
                        AnimatedAudioBarsIndicator(
                            isPlaying = isPlaying,
                            color = lit.accent,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }

                    if (!compact && rows.heart) ExpressiveBounceIconButton(
                        onClick = onToggleStar,
                        active = track.starred,
                        size = 42.dp,
                        containerColor = Color.Transparent,
                        contentColor = if (track.starred) accent else muted
                    ) {
                        FavouriteHeartIcon(
                            starred = track.starred,
                            contentDescription = "Favourite",
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    if (actions != null) {
                        ExpressiveBounceIconButton(
                            onClick = { showOptions = true },
                            size = 40.dp,
                            containerColor = Color.Transparent,
                            contentColor = muted,
                            modifier = Modifier.testTag("track_more_menu_${track.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Track options",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Download progress, animated between the throttled updates so it glides.
                AnimatedVisibility(visible = isTransferring) {
                    val progress by animateFloatAsState(
                        targetValue = (entry?.progressPercent ?: 0) / 100f,
                        animationSpec = tween(400),
                        label = "rowDownload"
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 8.dp)
                            .testTag("track_download_progress_${track.id}"),
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }
        }
    }

    if (showOptions) {
        TrackOptionsSheet(
            tracks = listOf(track),
            downloads = downloads,
            onSelect = { selection.toggle(track) },
            onDismiss = { showOptions = false },
            onPlay = if (page.actions.tap == TapAction.PLAY) null else onPlay
        )
    }
}

/** Swipe reveal: what letting go does, favourite and play next unless changed. */
@Composable
private fun TrackSwipeBackground(direction: SwipeToDismissBoxValue, gestures: ActionOptions, starred: Boolean, saved: Boolean) {
    if (direction == SwipeToDismissBoxValue.Settled) return
    val fromStart = direction == SwipeToDismissBoxValue.StartToEnd
    val (icon, label) = (if (fromStart) gestures.swipeRight else gestures.swipeLeft).face(starred, saved)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(cornerShape(22.dp))
            .background(if (fromStart) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 24.dp),
        contentAlignment = if (fromStart) Alignment.CenterStart else Alignment.CenterEnd
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val tint = if (fromStart) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = tint
            )
        }
    }
}

/** [offline]: (downloaded, total) for an album only partly downloaded, shown while filtering to downloads. */
internal fun SubsonicAlbum.toEntry(
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    offline: Pair<Int, Int>? = null,
    hold: ((HoldTarget) -> Unit)? = null,
    /** Say how many songs it holds. */
    counts: Boolean = true
) = CollectionEntry(
    key = "alb_$id",
    title = name,
    subtitle = artist,
    detail = offline?.let { (have, total) -> "Partly downloaded: $have of ${countOf(total, "song")}" }
        ?: listOfNotNull(year.takeIf { it > 0 }?.toString(), countOf(songCount, "track").takeIf { counts }, genre.takeIf { it.isNotBlank() }).joinToString(" • "),
    coverArtUrl = coverArtUrl,
    seedHex = paletteSeedHex,
    accentHex = accentHex,
    artStyleIndex = artStyleIndex,
    onClick = onOpen,
    onPlay = onPlay,
    onLongClick = hold?.let { { it(HoldTarget.Album(this)) } }
)

/**
 * Playlists show the server's cover, else their first track's; delete is in the row's menu and in
 * the hold sheet. The subtitle says where the playlist lives: on the server (and whose, when it was
 * shared with you) or in Ondalune.
 */
internal fun SubsonicPlaylist.toEntry(
    trackMap: Map<String, SubsonicTrack>,
    serverName: String,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onDelete: (() -> Unit)?,
    hold: ((HoldTarget) -> Unit)? = null,
    counts: Boolean = true
) = CollectionEntry(
    key = "pl_$id",
    title = name,
    subtitle = listOfNotNull(countOf(trackIds.size, "track").takeIf { counts }, sourceLabel(serverName)).joinToString(" • "),
    detail = comment,
    coverArtUrl = coverArtUrl.ifBlank {
        trackIds.firstNotNullOfOrNull { trackMap[it]?.coverArtUrl?.takeIf(String::isNotBlank) }.orEmpty()
    },
    seedHex = paletteSeedHex,
    accentHex = accentHex,
    artStyleIndex = name.length % 5,
    onClick = onOpen,
    onPlay = onPlay,
    onLongClick = hold?.let { { it(HoldTarget.Playlist(this)) } } ?: onDelete,
    trailing = onDelete?.let { delete ->
        {
            // Delete lives in a menu, away from Play; it still asks before deleting.
            var menuOpen by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.testTag("playlist_menu_$id")) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Playlist options", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("Delete playlist") },
                        leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null) },
                        onClick = { menuOpen = false; delete() },
                        modifier = Modifier.testTag("playlist_delete_$id")
                    )
                }
            }
        }
    }
)

/**
 * Tracks in any layout: Compact and Rows use the swipeable track row; Tiles and Cards show
 * artwork tiles (tap plays, long-press opens the options sheet).
 */
internal fun LazyListScope.trackCollection(
    tracks: List<SubsonicTrack>,
    mode: LibraryViewMode,
    columns: Int,
    currentTrackId: String?,
    isPlaying: Boolean,
    onPlay: (SubsonicTrack) -> Unit,
    onToggleStar: (SubsonicTrack) -> Unit,
    onLongPress: (SubsonicTrack) -> Unit,
    selection: TrackSelection,
    keyPrefix: String = "trk"
) {
    when (mode) {
        LibraryViewMode.COMPACT_LIST, LibraryViewMode.LIST -> items(
            items = tracks,
            key = { "${keyPrefix}_${it.id}" },
            contentType = { "song_row" }
        ) { track ->
            TrackExpressiveRow(
                track = track,
                isCurrent = track.id == currentTrackId,
                isPlaying = isPlaying,
                onPlay = { onPlay(track) },
                onToggleStar = { onToggleStar(track) },
                compact = mode == LibraryViewMode.COMPACT_LIST,
                modifier = Modifier.animateItem()
            )
        }
        else -> collectionEntries(
            tracks.map { t ->
                CollectionEntry(
                    key = "${keyPrefix}_${t.id}",
                    sourceTrack = t,
                    title = t.title,
                    subtitle = t.artist,
                    detail = "${t.album} • ${formatDurationSec(t.durationSec)}",
                    coverArtUrl = t.coverArtUrl,
                    seedHex = t.paletteSeedHex,
                    accentHex = t.accentHex,
                    artStyleIndex = t.artStyleIndex,
                    highlighted = t.id == currentTrackId,
                    selected = { selection.isSelected(t.id) },
                    onClick = { if (selection.active) selection.toggle(t) else onPlay(t) },
                    onPlay = { if (selection.active) selection.toggle(t) else onPlay(t) },
                    onLongClick = { if (selection.active) selection.toggle(t) else onLongPress(t) }
                )
            },
            mode, columns
        )
    }
}

@Composable
internal fun TrackOptionsPopup(track: SubsonicTrack, onDismiss: () -> Unit) {
    val selection = LocalTrackSelection.current
    TrackOptionsSheet(
        tracks = listOf(track),
        downloads = LocalDownloads.current,
        onSelect = { selection.toggle(track) },
        onDismiss = onDismiss
    )
}

/** "On Navidrome", "Shared by alex on Navidrome" or "In Ondalune". */
internal fun SubsonicPlaylist.sourceLabel(serverName: String) = when {
    !isServerPlaylist -> "In Ondalune"
    readOnly && owner.isNotBlank() -> "Shared by $owner on $serverName"
    else -> "On $serverName"
}

@Composable
internal fun DeletePlaylistDialog(playlist: SubsonicPlaylist, serverName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete \"${playlist.name}\"?") },
        text = {
            Text(
                if (playlist.isServerPlaylist) "The playlist is deleted from $serverName for every app you use with it. Its songs stay in your library."
                else "The playlist is removed from Ondalune. Its songs stay in your library."
            )
        },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/**
 * Library Collection Screen supporting Albums, Artists, Playlists, Genres, and Folders,
 * plus drill-down detail views with BackHandler support.
 */
@Composable
fun LibraryCollectionScreen(
    sourceFilters: @Composable () -> Unit = {},
    /** The active server's name, for "On Navidrome" playlist labels. */
    serverName: String = "",
    /** Partly downloaded albums (downloaded, total), labelled while filtering to downloads. */
    partialAlbums: Map<String, Pair<Int, Int>> = emptyMap(),
    albums: List<SubsonicAlbum>,
    artists: List<SubsonicArtist>,
    tracks: List<SubsonicTrack>,
    playlists: List<SubsonicPlaylist>,
    genres: List<SubsonicGenre>,
    folders: List<SubsonicFolder>,
    activeTab: LibraryFilterTab,
    /** The row at the top, in order: lists shown here, and pages of their own opened from here. */
    shortcuts: List<LibraryShortcut> = LibraryOptions().tabs,
    /** Only the artists, as a page of its own: their number stands where the tabs would. */
    artistsOnly: Boolean = false,
    onOpenPage: (String) -> Unit = {},
    scrollToTopSignal: Int = 0,
    viewMode: LibraryViewMode = LibraryViewMode.LIST,
    sortOption: LibrarySortOption = LibrarySortOption.NAME_ASC,
    tabDisplayPreferences: Map<String, TabDisplayPreference> = emptyMap(),
    fallbackArtistToAlbumArt: Boolean = false,
    selectedAlbumId: String?,
    selectedArtistId: String?,
    selectedGenreName: String?,
    selectedFolderPath: String?,
    currentTrackId: String?,
    isPlaying: Boolean,
    onSelectTab: (LibraryFilterTab) -> Unit,
    onSetViewMode: (LibraryViewMode) -> Unit = {},
    onSetSortOption: (LibrarySortOption) -> Unit = {},
    onToggleSortDirection: () -> Unit = {},
    onSetGridColumns: (Int) -> Unit = {},
    onOpenAlbum: (String?) -> Unit,
    onOpenArtist: (String?) -> Unit,
    onOpenGenre: (String?) -> Unit,
    onOpenFolder: (String?) -> Unit,
    onPlayAlbum: (String, Boolean) -> Unit,
    onPlayTrack: (SubsonicTrack, List<SubsonicTrack>?) -> Unit,
    onToggleStarTrack: (SubsonicTrack) -> Unit,
    onPlayPlaylist: (SubsonicPlaylist) -> Unit,
    onCreatePlaylist: (String, String, List<String>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    downloadsMap: Map<String, SubsonicDownloadEntity> = emptyMap(),
    onDownloadTrack: (SubsonicTrack) -> Unit = {},
    onDownloadAlbum: (String) -> Unit = {},
    onRemoveDownload: (String) -> Unit = {},
    onPlayTrackNext: (SubsonicTrack) -> Unit = {},
    onAddTrackToQueue: (SubsonicTrack) -> Unit = {}
) {
    val hold = LocalHold.current
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var optionsTrack by remember { mutableStateOf<SubsonicTrack?>(null) }
    var pendingDelete by remember { mutableStateOf<SubsonicPlaylist?>(null) }
    val trackMap = remember(tracks) { tracks.associateBy { it.id } }
    // One cover per genre so genre tiles show real artwork instead of a placeholder.
    val genreCovers = remember(tracks) {
        val covers = HashMap<String, String>()
        tracks.forEach { t -> if (t.coverArtUrl.isNotBlank()) t.genreList().forEach { g -> covers.putIfAbsent(g.lowercase(), t.coverArtUrl) } }
        covers
    }

    val activeTabPref = tabDisplayPreferences[activeTab.name]
        ?: TabDisplayPreference(
            viewMode = viewMode,
            sortOption = sortOption,
            ascending = sortOption != LibrarySortOption.NAME_DESC,
            gridColumns = 2
        )
    val effectiveViewMode = activeTabPref.viewMode
    val effectiveSortOption = activeTabPref.sortOption
    val effectiveAscending = activeTabPref.ascending
    val isCompactList = effectiveViewMode == LibraryViewMode.COMPACT_LIST

    val availableSortOptions: List<LibrarySortOption> = remember(activeTab) {
        TabDisplayPreference.supportedSortOptionsFor(activeTab.name)
    }

    // Per-category independent sorting & direction
    val sortedAlbums = remember(albums, activeTabPref) {
        LibraryQueries.sortAlbums(albums, activeTabPref)
    }

    val sortedArtists = remember(artists, activeTabPref) {
        LibraryQueries.sortArtists(artists, activeTabPref)
    }

    val sortedPlaylists = remember(playlists, activeTabPref) {
        LibraryQueries.sortPlaylists(playlists, activeTabPref)
    }

    val sortedGenres = remember(genres, activeTabPref) {
        LibraryQueries.sortGenres(genres, activeTabPref)
    }

    val sortedFolders = remember(folders, activeTabPref) {
        LibraryQueries.sortFolders(folders, activeTabPref)
    }

    val sortedTracks = remember(tracks, activeTabPref) {
        LibraryQueries.sortTracks(tracks, activeTabPref)
    }

    // Sub-screen 1: Album Detail View
    val detailAlbum = albums.find { it.id == selectedAlbumId }
    if (detailAlbum != null) {
        BackHandler { onOpenAlbum(null) }
        val albumTracks = tracks.filter { it.albumId == detailAlbum.id }
        AlbumDetailSubScreen(
            album = detailAlbum,
            tracks = albumTracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            downloadsMap = downloadsMap,
            onBack = { onOpenAlbum(null) },
            onPlayAll = { onPlayAlbum(detailAlbum.id, false) },
            onShuffleAll = { onPlayAlbum(detailAlbum.id, true) },
            onDownloadAlbum = { onDownloadAlbum(detailAlbum.id) },
            onPlayTrack = { onPlayTrack(it, albumTracks) },
            onToggleStar = onToggleStarTrack,
            onDownloadTrack = onDownloadTrack,
            onRemoveDownload = onRemoveDownload,
            onPlayTrackNext = onPlayTrackNext,
            onAddTrackToQueue = onAddTrackToQueue
        )
        return
    }

    // Sub-screen 2: Artist Detail View
    val detailArtist = artists.find { it.id == selectedArtistId || it.name == selectedArtistId }
    if (detailArtist != null) {
        BackHandler { onOpenArtist(null) }
        val artistTracks = tracks.filter { it.artist.equals(detailArtist.name, ignoreCase = true) }
        ArtistDetailSubScreen(
            artist = detailArtist,
            tracks = artistTracks,
            albums = albums.filter { it.artist.equals(detailArtist.name, ignoreCase = true) },
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { onOpenArtist(null) },
            onPlayTrack = { onPlayTrack(it, artistTracks) },
            onShuffle = { artistTracks.shuffled().let { queue -> queue.firstOrNull()?.let { onPlayTrack(it, queue) } } },
            onToggleStar = onToggleStarTrack,
            onOpenAlbum = { onOpenAlbum(it) },
            onPlayAlbum = { onPlayAlbum(it, false) }
        )
        return
    }

    // Sub-screen 3: Genre Detail View
    val detailGenre = genres.find { it.name == selectedGenreName }
    if (detailGenre != null) {
        BackHandler { onOpenGenre(null) }
        val genreTracks = tracks.filter { it.hasGenre(detailGenre.name) }
        GenreOrFolderDetailSubScreen(
            title = detailGenre.name,
            subtitle = "${countOf(detailGenre.trackCount, "track")} • ${countOf(detailGenre.albumCount, "album")}",
            tracks = genreTracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { onOpenGenre(null) },
            onPlayAll = { if (genreTracks.isNotEmpty()) onPlayTrack(genreTracks.first(), genreTracks) },
            onPlayTrack = { onPlayTrack(it, genreTracks) },
            onToggleStar = onToggleStarTrack
        )
        return
    }

    // Sub-screen 4: Folder Detail View
    val detailFolder = folders.find { it.path == selectedFolderPath }
    if (detailFolder != null) {
        BackHandler { onOpenFolder(null) }
        GenreOrFolderDetailSubScreen(
            title = detailFolder.displayName,
            subtitle = detailFolder.path,
            tracks = detailFolder.tracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { onOpenFolder(null) },
            onPlayAll = {
                if (detailFolder.tracks.isNotEmpty()) {
                    onPlayTrack(detailFolder.tracks.first(), detailFolder.tracks)
                }
            },
            onPlayTrack = { onPlayTrack(it, detailFolder.tracks) },
            onToggleStar = onToggleStarTrack
        )
        return
    }

    var customizing by remember { mutableStateOf(false) }
    if (customizing) CustomizePageSheet(CustomPage.LIBRARY) { customizing = false }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Tiles: three across on phones, more on wide screens, or as many as asked for (Cards are always two).
        val gridCols = tileColumns(maxWidth)
        val counts = LocalStyleSpec.current.pages.lists.counts
        val gap = LocalStyleSpec.current.pages.library.spacing.factor

        val libraryListState = rememberLazyListState()
        ScrollToTopOnSignal(libraryListState, scrollToTopSignal)
        val selection = LocalTrackSelection.current
        SelectableTracks(if (activeTab == LibraryFilterTab.SONGS) sortedTracks else emptyList())
        LazyColumn(
            state = libraryListState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("library_collection_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactList) 2.dp else 12.dp * gap)
        ) {
        // Clean Single-Row Header: Category Pills + 3-Dot View Mode Icon Menu
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("collection_source_controls")
                        // The last pill fades out under the ⋮ instead of being cut flat: it scrolls.
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.horizontalGradient(0.85f to Color.Black, 1f to Color.Transparent),
                                blendMode = BlendMode.DstIn
                            )
                        }
                ) {
                    if (artistsOnly) item {
                        Text(
                            text = "${countOf(artists.size, "artist")}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    else items(shortcuts, key = { it.key }) { shortcut ->
                        if (!shortcut.isList) {
                            val page = NavigationEntries.getValue(shortcut.key)
                            LibraryPagePill(page) { onOpenPage(page.id) }
                            return@items
                        }
                        val tab = LibraryFilterTab.valueOf(shortcut.name)
                        val selected = tab == activeTab
                        val bg by animateColorAsState(
                            if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            label = "libTabBg"
                        )
                        val fg by animateColorAsState(
                            if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "libTabFg"
                        )
                        SpringPressableSurface(
                            onClick = { onSelectTab(tab) },
                            color = bg,
                            cornerRadius = if (selected) 16.dp else 22.dp,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("library_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = when (tab) {
                                        LibraryFilterTab.ALBUMS -> Icons.Filled.Album
                                        LibraryFilterTab.ARTISTS -> Icons.Filled.Person
                                        LibraryFilterTab.SONGS -> Icons.Filled.MusicNote
                                        LibraryFilterTab.PLAYLISTS -> Icons.AutoMirrored.Filled.QueueMusic
                                        LibraryFilterTab.GENRES -> Icons.Filled.Category
                                        LibraryFilterTab.FOLDERS -> Icons.Filled.FolderOpen
                                    },
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = fg
                                )
                            }
                        }
                    }
                    item { sourceFilters() }
                }

                ViewModeMenuButton(
                    onCustomize = if (!artistsOnly && LocalPageEditor.current != null) ({ customizing = true }) else null,
                    viewMode = effectiveViewMode,
                    onSetViewMode = onSetViewMode,
                    sortOptions = availableSortOptions,
                    sortOption = effectiveSortOption,
                    ascending = effectiveAscending,
                    onSetSortOption = onSetSortOption,
                    onToggleSortDirection = onToggleSortDirection
                )
            }
        }

        when (activeTab) {
            LibraryFilterTab.ALBUMS -> collectionEntries(
                sortedAlbums.map { album -> album.toEntry({ onOpenAlbum(album.id) }, { onPlayAlbum(album.id, false) }, partialAlbums[album.id], hold, counts) },
                effectiveViewMode, gridCols
            )

            LibraryFilterTab.ARTISTS -> collectionEntries(
                sortedArtists.map { artist ->
                    val fallbackUrl = if (fallbackArtistToAlbumArt && artist.coverArtUrl.isBlank()) {
                        albums.firstOrNull { it.artist.equals(artist.name, ignoreCase = true) }?.coverArtUrl.orEmpty()
                    } else ""
                    CollectionEntry(
                        key = "art_${artist.id}_${artist.name}",
                        title = artist.name,
                        subtitle = if (counts) "${countOf(artist.albumCount, "album")} • ${countOf(artist.trackCount, "track")}" else "",
                        detail = artist.genre,
                        coverArtUrl = artist.coverArtUrl.ifBlank { fallbackUrl },
                        seedHex = artist.paletteSeedHex,
                        accentHex = artist.accentHex,
                        artStyleIndex = artist.artStyleIndex,
                        monogram = artist.name,
                        round = true,
                        onClick = { onOpenArtist(artist.id) },
                        onLongClick = hold?.let { h -> { h(HoldTarget.Artist(artist.id, artist.name, artist.coverArtUrl.ifBlank { fallbackUrl })) } }
                    )
                },
                effectiveViewMode, gridCols
            )

            LibraryFilterTab.SONGS -> trackCollection(
                tracks = sortedTracks,
                mode = effectiveViewMode,
                columns = gridCols,
                currentTrackId = currentTrackId,
                isPlaying = isPlaying,
                onPlay = { onPlayTrack(it, sortedTracks) },
                onToggleStar = onToggleStarTrack,
                onLongPress = { optionsTrack = it },
                selection = selection
            )

            LibraryFilterTab.PLAYLISTS -> {
                item(key = "create_playlist") {
                    SpringPressableSurface(
                        onClick = { showCreatePlaylistDialog = true },
                        color = MaterialTheme.colorScheme.primaryContainer,
                        cornerRadius = 22.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_playlist_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "New playlist",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                collectionEntries(
                    sortedPlaylists.map { pl ->
                        pl.toEntry(
                            trackMap,
                            serverName,
                            onOpen = { onPlayPlaylist(pl) },
                            onPlay = { onPlayPlaylist(pl) },
                            onDelete = if (pl.readOnly) null else ({ pendingDelete = pl }),
                            hold = hold,
                            counts = counts
                        )
                    },
                    effectiveViewMode, gridCols
                )
            }

            LibraryFilterTab.GENRES -> collectionEntries(
                sortedGenres.map { genre ->
                    CollectionEntry(
                        key = "gen_${genre.name}",
                        title = genre.name,
                        subtitle = if (counts) "${countOf(genre.trackCount, "track")} • ${countOf(genre.albumCount, "album")}" else "",
                        seedHex = genre.paletteSeedHex,
                        accentHex = genre.accentHex,
                        artStyleIndex = genre.artStyleIndex,
                        coverArtUrl = genreCovers[genre.name.lowercase()].orEmpty(),
                        onClick = { onOpenGenre(genre.name) },
                        onPlay = {
                            val genreTracks = tracks.filter { it.hasGenre(genre.name) }
                            genreTracks.firstOrNull()?.let { onPlayTrack(it, genreTracks) }
                        },
                        onLongClick = hold?.let { h ->
                            {
                                h(HoldTarget.Songs(genre.name, "Genre", genreCovers[genre.name.lowercase()].orEmpty(), tracks.filter { it.hasGenre(genre.name) }))
                            }
                        }
                    )
                },
                effectiveViewMode, gridCols
            )

            LibraryFilterTab.FOLDERS -> collectionEntries(
                sortedFolders.map { folder ->
                    CollectionEntry(
                        key = "fold_${folder.path}",
                        title = folder.displayName,
                        subtitle = folder.path,
                        detail = if (counts) "${folder.tracks.size} audio files" else "",
                        seedHex = folder.paletteSeedHex,
                        accentHex = folder.accentHex,
                        coverArtUrl = folder.tracks.firstOrNull()?.coverArtUrl.orEmpty(),
                        onClick = { onOpenFolder(folder.path) },
                        onPlay = { folder.tracks.firstOrNull()?.let { onPlayTrack(it, folder.tracks) } },
                        onLongClick = hold?.let { h ->
                            { h(HoldTarget.Songs(folder.displayName, "Folder", folder.tracks.firstOrNull()?.coverArtUrl.orEmpty(), folder.tracks)) }
                        }
                    )
                },
                effectiveViewMode, gridCols
            )
        }

            item { Spacer(modifier = Modifier.height(150.dp)) }
        }
    }

    optionsTrack?.let { TrackOptionsPopup(it) { optionsTrack = null } }
    pendingDelete?.let { pl -> DeletePlaylistDialog(pl, serverName, onConfirm = { onDeletePlaylist(pl.id) }, onDismiss = { pendingDelete = null }) }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            allTracks = tracks,
            onDismiss = { showCreatePlaylistDialog = false },
            onCreate = { name, comment, ids ->
                onCreatePlaylist(name, comment, ids)
                showCreatePlaylistDialog = false
            }
        )
    }
}

@Composable
private fun SubScreenHeader(title: String, subtitle: String, onBack: () -> Unit, onPlayAll: (() -> Unit)?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExpressiveBounceIconButton(onClick = onBack, size = 46.dp) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (onPlayAll != null) {
            ExpressiveBounceIconButton(
                onClick = onPlayAll,
                size = 46.dp,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play All")
            }
        }
    }
}

/** Full album list behind an album shelf ("Recently added", "Rediscover", ...). */
@Composable
private fun AlbumGridSubScreen(
    title: String,
    albums: List<SubsonicAlbum>,
    onBack: () -> Unit,
    onOpenAlbum: (String) -> Unit,
    onPlayAlbum: (String, Boolean) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        modifier = Modifier.fillMaxSize().testTag("album_grid_page"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 160.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            SubScreenHeader(title, "${countOf(albums.size, "album")}", onBack, onPlayAll = null)
        }
        items(albums, key = { it.id }) { album ->
            AlbumExpressiveCard(
                album = album,
                onClick = { onOpenAlbum(album.id) },
                onPlayClick = { onPlayAlbum(album.id, false) },
                fillWidth = true
            )
        }
    }
}

@Composable
private fun GenreOrFolderDetailSubScreen(
    title: String,
    subtitle: String,
    tracks: List<SubsonicTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayTrack: (SubsonicTrack) -> Unit,
    onToggleStar: (SubsonicTrack) -> Unit
) {
    SelectableTracks(tracks)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubScreenHeader(title, subtitle, onBack, onPlayAll) }

        items(tracks, key = { it.id }) { track ->
            TrackExpressiveRow(
                // Rows that leave (an unfavourite) fade and the rest slide up instead of jumping.
                modifier = Modifier.animateItem(),
                track = track,
                isCurrent = track.id == currentTrackId,
                isPlaying = isPlaying,
                onPlay = { onPlayTrack(track) },
                onToggleStar = { onToggleStar(track) }
            )
        }

        item { Spacer(modifier = Modifier.height(150.dp)) }
    }
}

@Composable
fun AlbumDetailSubScreen(
    album: SubsonicAlbum,
    tracks: List<SubsonicTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    downloadsMap: Map<String, SubsonicDownloadEntity> = emptyMap(),
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onDownloadAlbum: (() -> Unit)? = null,
    onPlayTrack: (SubsonicTrack) -> Unit,
    onToggleStar: (SubsonicTrack) -> Unit,
    onDownloadTrack: (SubsonicTrack) -> Unit = {},
    onRemoveDownload: (String) -> Unit = {},
    onPlayTrackNext: (SubsonicTrack) -> Unit = {},
    onAddTrackToQueue: (SubsonicTrack) -> Unit = {}
) {
    SelectableTracks(tracks)
    // The whole page sits on the album's cover, zoomed and blurred like the player's background.
    // It stays put while the songs scroll over it, and the header card and buttons are frosted
    // glass on it. Inside the app the shell draws it, so it runs on up behind the top bar.
    val shell = LocalPageBackdrop.current
    val ownHaze = rememberHazeState()
    val haze = shell?.haze ?: ownHaze
    val page = LocalStyleSpec.current.pages.album
    val onCover = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && album.coverArtUrl.isNotBlank() && page.backdrop != AlbumBackdrop.PLAIN
    var customizing by remember { mutableStateOf(false) }
    if (shell != null) {
        // This page's own entry, kept current while it is composed and dropped when it leaves,
        // whichever other album pages come and go around it.
        val token = remember { Any() }
        SideEffect { if (shell.pages[token] != album) shell.pages[token] = album }
        DisposableEffect(shell, token) { onDispose { shell.pages.remove(token) } }
    }
    val scheme = MaterialTheme.colorScheme
    val glassTint = glassTint()
    // The banner runs up behind the top bar, with the bar and these buttons standing on the cover.
    val banner = page.header == AlbumHeader.BANNER
    val bannerHaze = rememberHazeState()
    val topRoom = LocalTopBarRoom.current
    val listState = rememberLazyListState()
    val glassButton = if (onCover) Modifier.hazeEffect(
        if (banner) bannerHaze else haze,
        HazeStyle(backgroundColor = scheme.background, tint = HazeTint(glassTint), blurRadius = 24.dp, noiseFactor = 0.04f)
    ) else Modifier
    val glassRim = if (onCover) glassRim() else null
    val glassButtonColor = if (onCover) Color.Transparent else scheme.surfaceContainerHighest
    val glassIconColor = if (onCover) scheme.onSurface else scheme.onSurfaceVariant
    val desk = tabletDesk()
    BoxWithConstraints(Modifier.fillMaxSize()) {
    // The album beside its songs, where both are wide enough to read.
    val split = desk.albumSplit && isTabletWidth() && maxWidth >= 640.dp
    val albumWidth = maxWidth * (desk.splitWidth / 100f)
    if (shell == null) BlurredCoverPage(
        seedHex = album.paletteSeedHex,
        accentHex = album.accentHex,
        artStyleIndex = album.artStyleIndex,
        coverArtUrl = album.coverArtUrl,
        modifier = Modifier
            .fillMaxSize()
            .hazeSource(ownHaze)
            .testTag("album_page_backdrop")
    )
    val header = @Composable {
        val buttons = @Composable { modifier: Modifier -> Row(
            modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExpressiveBounceIconButton(
                onClick = onBack,
                size = 46.dp,
                containerColor = glassButtonColor,
                contentColor = glassIconColor,
                backdrop = glassButton,
                border = glassRim,
                modifier = Modifier.testTag("album_detail_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            // The album's name is in the header just below; only back and download up here.
            Spacer(modifier = Modifier.weight(1f))
            if (LocalPageEditor.current != null) ExpressiveBounceIconButton(
                onClick = { customizing = true },
                size = 46.dp,
                containerColor = glassButtonColor,
                contentColor = glassIconColor,
                backdrop = glassButton,
                border = glassRim,
                modifier = Modifier.testTag("album_customize_button")
            ) { Icon(Icons.Filled.Tune, contentDescription = "Customize album pages") }
            val downloadActions = LocalTrackActions.current
            if (page.favouriteButton && downloadActions != null && tracks.isNotEmpty()) {
                // An album is the songs on it: its heart is full once every one of them is a favourite.
                val all = tracks.all { it.starred }
                ExpressiveBounceIconButton(
                    onClick = { downloadActions.setFavourite(tracks, !all) },
                    active = all,
                    size = 46.dp,
                    containerColor = glassButtonColor,
                    contentColor = if (all) scheme.primary else glassIconColor,
                    backdrop = glassButton,
                    border = glassRim,
                    modifier = Modifier.testTag("album_favourite_button")
                ) {
                    FavouriteHeartIcon(
                        starred = all,
                        contentDescription = if (all) "Remove every song from favourites" else "Favourite every song",
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            val downloads = LocalDownloads.current
            // The album's songs as one download: the cloud becomes a spinner, then a ring that
            // fills song by song, then the done cloud.
            // Songs already on the phone (its own music) have nothing to download.
            val remoteTracks = remember(tracks) { tracks.filter { it.canDownload } }
            val albumDownload = remember(remoteTracks, downloads) { downloadStatusOf(remoteTracks.map { downloads[it.id] }) }
            if (remoteTracks.isNotEmpty()) DownloadButton(
                status = albumDownload,
                // Every album page downloads, wherever it was opened from.
                onDownload = { onDownloadAlbum?.invoke() ?: downloadActions?.download(remoteTracks) },
                onCancel = { downloadActions?.cancelDownloads(remoteTracks) },
                onResume = { downloadActions?.resumeDownloads(remoteTracks) },
                onRemove = { downloadActions?.removeDownloads(remoteTracks) },
                iconSize = 24.dp
            ) { onClick, content ->
                ExpressiveBounceIconButton(
                    onClick = onClick,
                    size = 46.dp,
                    containerColor = glassButtonColor,
                    contentColor = glassIconColor,
                    backdrop = glassButton,
                    border = glassRim,
                    modifier = Modifier.testTag("album_detail_download_button")
                ) { content() }
            }
        } }
        if (banner) Box(Modifier.padding(bottom = 12.dp)) {
            AlbumBannerHeader(album, page, onCover, bannerHaze, onPlayAll, onShuffleAll)
            buttons(Modifier.belowTopBar(topRoom).padding(top = 8.dp))
        } else Column {
        buttons(Modifier)
        Box(Modifier.padding(top = 12.dp, bottom = 12.dp)) {
            when (page.header) {
                // In a column of its own there is no room for words beside the cover.
                AlbumHeader.CARD -> if (split) AlbumPosterHeader(album, page, onCover, onPlayAll, onShuffleAll) else FeaturedAlbumHeroCard(
                    album = album,
                    featured = false,
                    onOpenAlbum = {},
                    onPlayAlbum = onPlayAll,
                    onShuffleAlbum = onShuffleAll,
                    glass = if (onCover) haze else null,
                    page = page
                )
                AlbumHeader.POSTER -> AlbumPosterHeader(album, page, onCover, onPlayAll, onShuffleAll)
                AlbumHeader.BANNER -> Unit
            }
        }
        }
    }
    val songs = @Composable { area: Modifier -> LazyColumn(
        state = listState,
        modifier = (if (banner && !split) Modifier.underTopBar(topRoom).dissolveUnderBar(listState, topRoom) else Modifier)
            .then(area)
            .testTag("album_detail_subscreen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = if (banner && !split) 0.dp else 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!split) item { header() }

        items(tracks, key = { it.id }) { track ->
            TrackExpressiveRow(
                // Rows that leave (an unfavourite) fade and the rest slide up instead of jumping.
                modifier = Modifier.animateItem(),
                track = track,
                isCurrent = track.id == currentTrackId,
                isPlaying = isPlaying,
                onPlay = { onPlayTrack(track) },
                onToggleStar = { onToggleStar(track) },
                downloadEntry = downloadsMap[track.id],
                onDownloadTrack = { onDownloadTrack(track) },
                onRemoveDownload = { onRemoveDownload(track.id) },
                onPlayNext = { onPlayTrackNext(track) },
                onAddToQueue = { onAddTrackToQueue(track) },
                trackNumber = if (page.numbers) track.trackNumber else null
            )
        }

        item { Spacer(modifier = Modifier.height(150.dp)) }
    } }
    if (split) Row(Modifier.fillMaxSize()) {
        Column(
            (if (banner) Modifier.underTopBar(topRoom) else Modifier)
                .width(albumWidth)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = if (banner) 0.dp else 12.dp, bottom = 150.dp)
                .testTag("album_side")
        ) { CompositionLocalProvider(LocalPageEdges provides LocalPageEdges.current.copy(end = false)) { header() } }
        songs(Modifier.weight(1f).fillMaxHeight())
    } else songs(Modifier.fillMaxSize())
    }
    if (customizing) CustomizePageSheet(CustomPage.ALBUM) { customizing = false }
}


@Composable
private fun CreatePlaylistDialog(
    allTracks: List<SubsonicTrack>,
    onDismiss: () -> Unit,
    onCreate: (String, String, List<String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create OpenSubsonic Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("Description / Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Select Tracks (${selectedIds.size} chosen)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    allTracks.take(5).forEach { track ->
                        val checked = track.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(cornerShape(10.dp))
                                .clickable {
                                    if (checked) selectedIds.remove(track.id) else selectedIds.add(track.id)
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (checked) selectedIds.remove(track.id) else selectedIds.add(track.id)
                                }
                            )
                            Text(
                                text = "${track.title} — ${track.artist}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, comment, selectedIds.toList()) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_create_playlist_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Playlist")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Dedicated Playlists Screen (3rd Primary Bottom Tab: Home - Library - Playlist - Favourites).
 */
@Composable
fun PlaylistsCollectionScreen(
    sourceFilters: @Composable () -> Unit = {},
    playlists: List<SubsonicPlaylist>,
    tracks: List<SubsonicTrack>,
    currentTrackId: String?,
    isPlaying: Boolean,
    /** Plays the playlist from the given track (its first when null). */
    onPlayPlaylist: (SubsonicPlaylist, SubsonicTrack?) -> Unit,
    onToggleStarTrack: (SubsonicTrack) -> Unit,
    onCreatePlaylist: (String, String, List<String>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    /** The active server's name, for "On Navidrome" labels. */
    serverName: String = "",
    isRefreshing: Boolean = false,
    /** Reads the server's playlists again; null when the library has no server playlists. */
    onRefresh: (() -> Unit)? = null,
    selectedPlaylistId: String? = null,
    onOpenPlaylist: (String?) -> Unit = {},
    viewMode: LibraryViewMode = LibraryViewMode.LIST,
    onSetViewMode: (LibraryViewMode) -> Unit = {},
    scrollToTopSignal: Int = 0
) {
    val hold = LocalHold.current
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<SubsonicPlaylist?>(null) }
    val trackMap = remember(tracks) { tracks.associateBy { it.id } }

    val selectedPlaylist = playlists.find { it.id == selectedPlaylistId }
    if (selectedPlaylist != null) {
        BackHandler { onOpenPlaylist(null) }
        val playlistTracks = selectedPlaylist.trackIds.mapNotNull { trackMap[it] }
        // Songs the server or phone no longer has are left out, and counted.
        val unavailable = selectedPlaylist.trackIds.size - playlistTracks.size
        GenreOrFolderDetailSubScreen(
            title = selectedPlaylist.name,
            subtitle = listOf(
                "${countOf(playlistTracks.size, "track")}",
                if (unavailable > 0) "$unavailable unavailable" else "",
                selectedPlaylist.sourceLabel(serverName),
                selectedPlaylist.comment
            ).filter { it.isNotBlank() }.joinToString(" • "),
            tracks = playlistTracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { onOpenPlaylist(null) },
            onPlayAll = { onPlayPlaylist(selectedPlaylist, null) },
            onPlayTrack = { trk -> onPlayPlaylist(selectedPlaylist, trk) },
            onToggleStar = onToggleStarTrack
        )
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = tileColumns(maxWidth, most = 4)
        val counts = LocalStyleSpec.current.pages.lists.counts
        val gap = LocalStyleSpec.current.pages.library.spacing.factor
        val listState = rememberLazyListState()
        ScrollToTopOnSignal(listState, scrollToTopSignal)
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("playlists_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (viewMode == LibraryViewMode.COMPACT_LIST) 2.dp else 12.dp * gap)
        ) {
            item(key = "playlists_header") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(
                        modifier = Modifier.weight(1f).testTag("collection_source_controls"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Text(
                                text = "${countOf(playlists.size, "playlist")}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        item { sourceFilters() }
                    }
                    FilledTonalButton(
                        onClick = { showCreatePlaylistDialog = true },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("playlists_tab_create_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New")
                    }
                    if (onRefresh != null) {
                        IconButton(onClick = onRefresh, enabled = !isRefreshing, modifier = Modifier.testTag("playlists_refresh_button")) {
                            if (isRefreshing) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Icon(Icons.Filled.Refresh, contentDescription = "Refresh playlists from $serverName")
                        }
                    }
                    ViewModeMenuButton(viewMode = viewMode, onSetViewMode = onSetViewMode)
                }
            }
            collectionEntries(
                playlists.distinctBy { it.id }.map { pl ->
                    pl.toEntry(
                        trackMap,
                        serverName,
                        onOpen = { onOpenPlaylist(pl.id) },
                        onPlay = { onPlayPlaylist(pl, null) },
                        onDelete = if (pl.readOnly) null else ({ pendingDelete = pl }),
                        hold = hold,
                        counts = counts
                    )
                },
                viewMode, columns
            )
            if (playlists.isEmpty()) item(key = "playlists_empty") {
                Text(
                    "No playlists yet. Tap New to make one, or add songs to a playlist from a song's ⋮ menu.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp).testTag("playlists_empty")
                )
            }
            item { Spacer(modifier = Modifier.height(160.dp)) }
        }
    }

    pendingDelete?.let { pl -> DeletePlaylistDialog(pl, serverName, onConfirm = { onDeletePlaylist(pl.id) }, onDismiss = { pendingDelete = null }) }

    if (showCreatePlaylistDialog) {
        CreatePlaylistDialog(
            allTracks = tracks,
            onDismiss = { showCreatePlaylistDialog = false },
            onCreate = { name, comment, ids ->
                onCreatePlaylist(name, comment, ids)
                showCreatePlaylistDialog = false
            }
        )
    }
}

private enum class SearchScopeTab(val label: String) {
    ALL("All"),
    SONGS("Songs"),
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    GENRES_FOLDERS("Genres & Folders")
}

/**
 * Smart & Dynamic Live Search Results Screen.
 * Automatically surfaces categorized matches across Songs, Albums, Artists, Playlists, Genres, and Folders
 * as the user types in the top search bar, or presents a clear "No results found" empty state with
 * one-tap suggestions when a search query is not in the library.
 */
@Composable
fun SmartDynamicSearchScreen(
    searchQuery: String,
    allTracks: List<SubsonicTrack>,
    allAlbums: List<SubsonicAlbum>,
    allArtists: List<SubsonicArtist>,
    matchedTracks: List<SubsonicTrack>,
    matchedAlbums: List<SubsonicAlbum>,
    matchedArtists: List<SubsonicArtist>,
    matchedPlaylists: List<SubsonicPlaylist>,
    matchedGenres: List<SubsonicGenre>,
    matchedFolders: List<SubsonicFolder>,
    /** Songs whose words contain the search, each with the line that matched. */
    lyricHits: List<io.github.roggzuay.ondalune.data.lyrics.LyricHit> = emptyList(),
    /** Songs from YouTube Music's catalogue that aren't in the library. */
    catalogTracks: List<SubsonicTrack> = emptyList(),
    currentTrackId: String?,
    isPlaying: Boolean,
    selectedAlbumId: String?,
    selectedArtistId: String?,
    selectedGenreName: String?,
    selectedFolderPath: String?,
    onUpdateQuery: (String) -> Unit,
    onClearSearch: () -> Unit,
    /** Back from the results: leaves search altogether. */
    onCloseSearch: () -> Unit,
    onPlayTrack: (SubsonicTrack, List<SubsonicTrack>) -> Unit,
    onToggleStarTrack: (SubsonicTrack) -> Unit,
    onOpenAlbum: (String?) -> Unit,
    onPlayAlbum: (String, Boolean) -> Unit,
    onOpenArtist: (String?) -> Unit,
    onOpenGenre: (String?) -> Unit,
    onOpenFolder: (String?) -> Unit,
    onPlayPlaylist: (SubsonicPlaylist) -> Unit
) {
    val searchHold = LocalHold.current
    // Support drill-down into Album, Artist, Genre, or Folder directly from Search Results
    val detailAlbum = allAlbums.find { it.id == selectedAlbumId }
    if (detailAlbum != null) {
        BackHandler { onOpenAlbum(null) }
        val albumTracks = allTracks.filter { it.albumId == detailAlbum.id }
        AlbumDetailSubScreen(
            album = detailAlbum,
            tracks = albumTracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { onOpenAlbum(null) },
            onPlayAll = { onPlayAlbum(detailAlbum.id, false) },
            onShuffleAll = { onPlayAlbum(detailAlbum.id, true) },
            onPlayTrack = { onPlayTrack(it, albumTracks) },
            onToggleStar = onToggleStarTrack
        )
        return
    }

    val detailArtist = allArtists.find { it.id == selectedArtistId || it.name == selectedArtistId }
    if (detailArtist != null) {
        BackHandler { onOpenArtist(null) }
        val artistTracks = allTracks.filter { it.artist.equals(detailArtist.name, ignoreCase = true) }
        ArtistDetailSubScreen(
            artist = detailArtist,
            tracks = artistTracks,
            albums = allAlbums.filter { it.artist.equals(detailArtist.name, ignoreCase = true) },
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { onOpenArtist(null) },
            onPlayTrack = { onPlayTrack(it, artistTracks) },
            onShuffle = { artistTracks.shuffled().let { queue -> queue.firstOrNull()?.let { onPlayTrack(it, queue) } } },
            onToggleStar = onToggleStarTrack,
            onOpenAlbum = { onOpenAlbum(it) },
            onPlayAlbum = { onPlayAlbum(it, false) }
        )
        return
    }

    if (selectedGenreName != null) {
        BackHandler { onOpenGenre(null) }
        val genreTracks = allTracks.filter { it.hasGenre(selectedGenreName) }
        GenreOrFolderDetailSubScreen(
            title = selectedGenreName,
            subtitle = "${countOf(genreTracks.size, "track")} in genre",
            tracks = genreTracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { onOpenGenre(null) },
            onPlayAll = { if (genreTracks.isNotEmpty()) onPlayTrack(genreTracks.first(), genreTracks) },
            onPlayTrack = { onPlayTrack(it, genreTracks) },
            onToggleStar = onToggleStarTrack
        )
        return
    }

    val detailFolder = matchedFolders.find { it.path == selectedFolderPath }
    if (detailFolder != null) {
        BackHandler { onOpenFolder(null) }
        GenreOrFolderDetailSubScreen(
            title = detailFolder.displayName,
            subtitle = detailFolder.path,
            tracks = detailFolder.tracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = { onOpenFolder(null) },
            onPlayAll = {
                if (detailFolder.tracks.isNotEmpty()) {
                    onPlayTrack(detailFolder.tracks.first(), detailFolder.tracks)
                }
            },
            onPlayTrack = { onPlayTrack(it, detailFolder.tracks) },
            onToggleStar = onToggleStarTrack
        )
        return
    }

    BackHandler { onCloseSearch() }

    var activeScope by remember { mutableStateOf(SearchScopeTab.ALL) }
    val songMatches = (matchedTracks + lyricHits.map { it.track } + catalogTracks).distinctBy { it.serverId to it.id }.size
    val totalMatches = songMatches + matchedAlbums.size + matchedArtists.size +
        matchedPlaylists.size + matchedGenres.size + matchedFolders.size
    SelectableTracks(matchedTracks)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .hideKeyboardOnScroll()
            .testTag("smart_dynamic_search_results_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Scope Filter Pills Row
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val tabsWithCounts = listOf(
                    SearchScopeTab.ALL to totalMatches,
                    SearchScopeTab.SONGS to songMatches,
                    SearchScopeTab.ALBUMS to matchedAlbums.size,
                    SearchScopeTab.ARTISTS to matchedArtists.size,
                    SearchScopeTab.PLAYLISTS to matchedPlaylists.size,
                    SearchScopeTab.GENRES_FOLDERS to (matchedGenres.size + matchedFolders.size)
                )
                items(tabsWithCounts) { (tab, count) ->
                    val selected = activeScope == tab
                    SpringPressableSurface(
                        onClick = { activeScope = tab },
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("search_scope_${tab.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${tab.label} ($count)",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        // Empty State when Search Query has 0 matches in the Library
        if (totalMatches == 0) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("search_no_results_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )

                        Text(
                            text = "No results found for \"${searchQuery.trim()}\"",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = "No matching songs, albums, artists, playlists, genres, or folders were found in your library.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Try a smart filter or keyword:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val suggestions = listOf("FLAC", "Electronic", "Ambient", "Synth", "Jazz")
                            items(suggestions) { suggestion ->
                                SpringPressableSurface(
                                    onClick = { onUpdateQuery(suggestion) },
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("search_suggestion_${suggestion.lowercase()}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = suggestion,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        SpringPressableSurface(
                            onClick = onClearSearch,
                            color = MaterialTheme.colorScheme.primary,
                            cornerRadius = 18.dp,
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("search_clear_query_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 22.dp)
                            ) {
                                Text(
                                    text = "Clear search",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Top Match Highlight Card (when viewing All)
            val topTrack = matchedTracks.firstOrNull()
            val topAlbum = matchedAlbums.firstOrNull()
            val topArtist = matchedArtists.firstOrNull()
            if (activeScope == SearchScopeTab.ALL && (topTrack != null || topAlbum != null || topArtist != null)) {
                item {
                    Surface(
                        shape = cornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                shape = cornerShape(26.dp)
                            )
                            .testTag("search_top_match_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    when {
                                        topTrack != null -> onPlayTrack(topTrack, matchedTracks)
                                        topAlbum != null -> onOpenAlbum(topAlbum.id)
                                        topArtist != null -> onOpenArtist(topArtist.id)
                                    }
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExpressiveArtwork(
                                seedHex = topTrack?.paletteSeedHex ?: topAlbum?.paletteSeedHex ?: topArtist?.paletteSeedHex ?: "#FF6B5B",
                                accentHex = topTrack?.accentHex ?: topAlbum?.accentHex ?: topArtist?.accentHex ?: "#70F5FF",
                                artStyleIndex = topTrack?.artStyleIndex ?: topAlbum?.artStyleIndex ?: topArtist?.artStyleIndex ?: 0,
                                coverArtUrl = topTrack?.coverArtUrl ?: topAlbum?.coverArtUrl ?: topArtist?.coverArtUrl.orEmpty(),
                                monogramText = topArtist?.name.orEmpty(),
                                shapeMode = ArtworkShapeMode.COOKIE,
                                modifier = Modifier.size(68.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Best match",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = topTrack?.title ?: topAlbum?.name ?: topArtist?.name.orEmpty(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        topTrack != null -> "${topTrack.artist} • ${topTrack.album} • ${topTrack.suffix}"
                                        topAlbum != null -> listOfNotNull(topAlbum.artist, topAlbum.year.takeIf { it > 0 }, "${countOf(topAlbum.songCount, "track")}").joinToString(" • ")
                                        else -> "${topArtist?.genre} • ${countOf(topArtist?.albumCount ?: 0, "album")}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (topTrack != null || topAlbum != null) {
                                ExpressiveBounceIconButton(
                                    onClick = {
                                        if (topTrack != null) {
                                            onPlayTrack(topTrack, matchedTracks)
                                        } else if (topAlbum != null) {
                                            onPlayAlbum(topAlbum.id, false)
                                        }
                                    },
                                    size = 48.dp,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play Top Match")
                                }
                            }
                        }
                    }
                }
            }

            // Matching Songs Section
            if ((activeScope == SearchScopeTab.ALL || activeScope == SearchScopeTab.SONGS) && matchedTracks.isNotEmpty()) {
                item {
                    Text(
                        text = "Songs (${matchedTracks.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                val displayedTracks = if (activeScope == SearchScopeTab.ALL) matchedTracks.take(8) else matchedTracks
                items(displayedTracks, key = { "search_trk_${it.id}" }) { track ->
                    TrackExpressiveRow(
                        track = track,
                        isCurrent = track.id == currentTrackId,
                        isPlaying = isPlaying,
                        onPlay = { onPlayTrack(track, matchedTracks) },
                        onToggleStar = { onToggleStarTrack(track) }
                    )
                }
            }

            // Matching Lyrics Section — the song you remember a line of but not the name of.
            if ((activeScope == SearchScopeTab.ALL || activeScope == SearchScopeTab.SONGS) && lyricHits.isNotEmpty()) {
                item {
                    Text(
                        text = "Lyrics (${lyricHits.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                val displayedLyrics = if (activeScope == SearchScopeTab.ALL) lyricHits.take(5) else lyricHits
                item {
                    Text(
                        text = "From lyrics saved on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(displayedLyrics, key = { "search_lyr_${it.track.serverId}_${it.track.id}" }) { hit ->
                    LyricMatchRow(
                        hit = hit,
                        isCurrent = hit.track.id == currentTrackId,
                        isPlaying = isPlaying,
                        onPlay = { onPlayTrack(hit.track, displayedLyrics.map { it.track }) }
                    )
                }
            }

            // Beyond the library: YouTube Music's catalogue, played straight from YouTube Music.
            if ((activeScope == SearchScopeTab.ALL || activeScope == SearchScopeTab.SONGS) && catalogTracks.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("search_catalog_header")) {
                        Icon(
                            Icons.Filled.SmartDisplay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "From YouTube Music",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                item {
                    Text(
                        text = "Not in your library. Plays through Ondalune, with your sound settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val displayedCatalog = if (activeScope == SearchScopeTab.ALL) catalogTracks.take(6) else catalogTracks
                items(displayedCatalog, key = { "search_cat_${it.serverId}_${it.id}" }) { track ->
                    Box(Modifier.testTag("search_catalog_${track.id}")) {
                        TrackExpressiveRow(
                            track = track,
                            isCurrent = track.id == currentTrackId,
                            isPlaying = isPlaying,
                            onPlay = { onPlayTrack(track, catalogTracks) },
                            onToggleStar = { onToggleStarTrack(track) }
                        )
                    }
                }
            }

            // Matching Albums Section
            if ((activeScope == SearchScopeTab.ALL || activeScope == SearchScopeTab.ALBUMS) && matchedAlbums.isNotEmpty()) {
                item {
                    Text(
                        text = "Albums (${matchedAlbums.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(matchedAlbums, key = { "search_alb_${it.id}" }) { album ->
                            AlbumExpressiveCard(
                                album = album,
                                onClick = { onOpenAlbum(album.id) },
                                onPlayClick = { onPlayAlbum(album.id, false) }
                            )
                        }
                    }
                }
            }

            // Matching Artists Section
            if ((activeScope == SearchScopeTab.ALL || activeScope == SearchScopeTab.ARTISTS) && matchedArtists.isNotEmpty()) {
                item {
                    Text(
                        text = "Artists (${matchedArtists.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                items(matchedArtists, key = { "search_art_${it.id}" }) { artist ->
                    SpringPressableSurface(
                        onClick = { onOpenArtist(artist.id) },
                        onLongClick = searchHold?.let { { it(HoldTarget.Artist(artist.id, artist.name, artist.coverArtUrl)) } },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExpressiveArtwork(
                                seedHex = artist.paletteSeedHex,
                                accentHex = artist.accentHex,
                                artStyleIndex = artist.artStyleIndex,
                                coverArtUrl = artist.coverArtUrl,
                                monogramText = artist.name,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = artist.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${artist.genre} • ${countOf(artist.albumCount, "album")} • ${countOf(artist.trackCount, "track")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Matching Playlists Section
            if ((activeScope == SearchScopeTab.ALL || activeScope == SearchScopeTab.PLAYLISTS) && matchedPlaylists.isNotEmpty()) {
                item {
                    Text(
                        text = "Playlists (${matchedPlaylists.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                items(matchedPlaylists, key = { "search_pl_${it.id}" }) { pl ->
                    SpringPressableSurface(
                        onClick = { onPlayPlaylist(pl) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        cornerRadius = 22.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExpressiveArtwork(
                                seedHex = pl.paletteSeedHex,
                                accentHex = pl.accentHex,
                                artStyleIndex = pl.name.length % 5,
                                modifier = Modifier.size(52.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${countOf(pl.trackIds.size, "track")} • ${pl.comment}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            ExpressiveBounceIconButton(
                                onClick = { onPlayPlaylist(pl) },
                                size = 42.dp,
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play ${pl.name}")
                            }
                        }
                    }
                }
            }

            // Matching Genres & Folders Section
            if ((activeScope == SearchScopeTab.ALL || activeScope == SearchScopeTab.GENRES_FOLDERS) &&
                (matchedGenres.isNotEmpty() || matchedFolders.isNotEmpty())
            ) {
                item {
                    Text(
                        text = "Genres & Folders (${matchedGenres.size + matchedFolders.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                items(matchedGenres, key = { "search_gen_${it.name}" }) { genre ->
                    SpringPressableSurface(
                        onClick = { onOpenGenre(genre.name) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = genre.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${countOf(genre.trackCount, "track")} • ${countOf(genre.albumCount, "album")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                items(matchedFolders, key = { "search_fld_${it.path}" }) { folder ->
                    SpringPressableSurface(
                        onClick = { onOpenFolder(folder.path) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = folder.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${countOf(folder.tracks.size, "track")} • ${folder.path}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(160.dp)) }
    }
}



/**
 * A song found by its words, quoting the line that matched.
 *
 * The quoted line is the whole point: without it the row is indistinguishable from a title match
 * and gives no reason for being in the results.
 */
@Composable
private fun LyricMatchRow(
    hit: io.github.roggzuay.ondalune.data.lyrics.LyricHit,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onPlay,
        shape = RoundedCornerShape(18.dp),
        color = if (isCurrent) scheme.primaryContainer else scheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("search_lyric_${hit.track.serverId}_${hit.track.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isCurrent && isPlaying) Icons.Filled.GraphicEq else Icons.Filled.FormatQuote,
                contentDescription = null,
                tint = if (isCurrent) scheme.onPrimaryContainer else scheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = "“${hit.line}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCurrent) scheme.onPrimaryContainer else scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${hit.track.title} • ${hit.track.artist}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isCurrent) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** A page that isn't on the navigation bar, opened from Library's top row. */
@Composable
private fun LibraryPagePill(page: ExpressiveNavItem<String>, onOpen: () -> Unit) {
    SpringPressableSurface(
        onClick = onOpen,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        cornerRadius = 22.dp,
        modifier = Modifier.height(48.dp).testTag("library_page_${page.id}")
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(page.selectedIcon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Text(page.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
