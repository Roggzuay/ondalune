@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package io.github.roggzuay.ondalune.ui.screens

import io.github.roggzuay.ondalune.ui.components.isTabletDevice
import io.github.roggzuay.ondalune.data.model.deviceWord
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.roggzuay.ondalune.ui.components.rollsUp
import io.github.roggzuay.ondalune.ui.components.NavigationBallBar
import io.github.roggzuay.ondalune.ui.components.tabletDesk
import io.github.roggzuay.ondalune.data.model.SidePanel
import io.github.roggzuay.ondalune.data.model.SidebarList
import io.github.roggzuay.ondalune.data.model.SidebarStyle
import io.github.roggzuay.ondalune.data.model.TabletNavPlace
import io.github.roggzuay.ondalune.data.model.TabletOptions
import io.github.roggzuay.ondalune.ui.components.NavigationBallState
import io.github.roggzuay.ondalune.ui.components.belowTopBar
import io.github.roggzuay.ondalune.ui.components.LocalTopBarRoom
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.widthIn
import io.github.roggzuay.ondalune.ui.screens.appearance.LocalPageEditor
import io.github.roggzuay.ondalune.ui.screens.appearance.PageEditor
import io.github.roggzuay.ondalune.ui.components.shortcuts
import io.github.roggzuay.ondalune.data.model.NavLabels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import io.github.roggzuay.ondalune.ui.components.LocalMotionArtwork
import io.github.roggzuay.ondalune.ui.components.LocalPageBackdrop
import io.github.roggzuay.ondalune.ui.components.PageBackdrop
import io.github.roggzuay.ondalune.ui.components.ShellAlbumBackdrop
import io.github.roggzuay.ondalune.ui.components.entries
import io.github.roggzuay.ondalune.ui.components.entryFor
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.ui.components.MotionArtworkUi
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.positionInWindow
import io.github.roggzuay.ondalune.ui.components.LauncherIconGeometry
import io.github.roggzuay.ondalune.ui.theme.appSeedHex
import io.github.roggzuay.ondalune.ui.theme.rememberSeededScheme
import io.github.roggzuay.ondalune.ui.theme.styleSpec
import io.github.roggzuay.ondalune.ui.theme.LocalSongScheme
import io.github.roggzuay.ondalune.data.model.AppColorSource
import io.github.roggzuay.ondalune.data.model.AppThemeMode
import androidx.compose.foundation.isSystemInDarkTheme
import io.github.roggzuay.ondalune.data.model.ArtworkShapeMode
import io.github.roggzuay.ondalune.data.model.isOnDevice
import io.github.roggzuay.ondalune.data.model.canDownload
import io.github.roggzuay.ondalune.data.model.streamQuality
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.withFrameNanos
import io.github.roggzuay.ondalune.ui.components.blendedBar
import io.github.roggzuay.ondalune.ui.components.BackgroundPlayback
import io.github.roggzuay.ondalune.ui.components.BackgroundPlaybackPrompt
import io.github.roggzuay.ondalune.data.model.AppIconPreviewFrameShape
import io.github.roggzuay.ondalune.data.model.LibraryViewMode
import io.github.roggzuay.ondalune.data.model.DockStyle
import io.github.roggzuay.ondalune.data.model.SubsonicPlaylist
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import androidx.compose.runtime.rememberUpdatedState
import io.github.roggzuay.ondalune.ui.components.TrackOptionsSheet
import io.github.roggzuay.ondalune.ui.components.NavBarIntroNote
import io.github.roggzuay.ondalune.ui.components.WhatsNewDialog
import io.github.roggzuay.ondalune.ui.components.RollbackDialog
import io.github.roggzuay.ondalune.ui.components.UpdateDetailsSheet
import io.github.roggzuay.ondalune.ui.components.DownloadsSheet
import io.github.roggzuay.ondalune.ui.components.DownloadActivityButton
import io.github.roggzuay.ondalune.ui.components.DownloadOrder
import io.github.roggzuay.ondalune.data.local.AppUpdateInstaller
import io.github.roggzuay.ondalune.data.local.UpdateInstallState
import io.github.roggzuay.ondalune.BuildConfig
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.ui.platform.LocalUriHandler
import io.github.roggzuay.ondalune.ui.components.SelectionTopBar
import io.github.roggzuay.ondalune.ui.components.LocalDownloads
import io.github.roggzuay.ondalune.ui.components.LocalTrackSelection
import io.github.roggzuay.ondalune.ui.components.LocalTrackActions
import io.github.roggzuay.ondalune.ui.components.TrackSelection
import io.github.roggzuay.ondalune.ui.components.TrackActions
import io.github.roggzuay.ondalune.data.model.OfflineDownloadState
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.ContentTransform
import io.github.roggzuay.ondalune.ui.theme.LocalArtworkPalette
import io.github.roggzuay.ondalune.ui.theme.rememberArtworkPalette
import io.github.roggzuay.ondalune.ui.theme.ArtworkPaletteCache
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.core.content.ContextCompat
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.roggzuay.ondalune.ui.components.LocalTrackSources
import io.github.roggzuay.ondalune.ui.components.LibrarySourceFilterPills
import io.github.roggzuay.ondalune.ui.components.TrackSourceInfo
import io.github.roggzuay.ondalune.data.model.source
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.offset
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.roggzuay.ondalune.data.model.AppIconVariant
import io.github.roggzuay.ondalune.ui.components.PullSyncIndicator
import io.github.roggzuay.ondalune.ui.components.ExpressiveNavItem
import io.github.roggzuay.ondalune.ui.components.ExpressiveNavigationDock
import io.github.roggzuay.ondalune.ui.components.LocalHapticFeedbackManager
import io.github.roggzuay.ondalune.ui.components.LocalHold
import io.github.roggzuay.ondalune.ui.components.HoldTarget
import io.github.roggzuay.ondalune.ui.components.CollectionOptionsSheet
import io.github.roggzuay.ondalune.ui.components.OndaluneBrandEmblem
import io.github.roggzuay.ondalune.ui.components.rememberHapticFeedbackManager
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion
import io.github.roggzuay.ondalune.ui.theme.OndaluneExpressiveTheme
import io.github.roggzuay.ondalune.ui.theme.FadingColors
import io.github.roggzuay.ondalune.ui.theme.parseHexColor
import io.github.roggzuay.ondalune.ui.viewmodel.PrimaryDestination
import io.github.roggzuay.ondalune.ui.viewmodel.LibraryFilterTab
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelfKind
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.Box
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.data.model.RepeatMode
import io.github.roggzuay.ondalune.data.model.SoundProfileScope

/**
 * Process-scoped state of the launch intro: it plays at most once per cold process, only for a
 * start from the app icon, and never on `onResume` or a configuration change.
 */
object OndaluneLaunchIntroTracker {
    @Volatile
    private var hasShownInProcess: Boolean = false

    /** Set once the system splash (Android 12+) is gone; the intro holds its first frame until then. */
    val splashGone = MutableStateFlow(android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S)

    /** Set when the system splash starts to leave: there is a splash, and it is about to go. */
    val splashExiting = MutableStateFlow(false)

    /** Where the system splash drew the icon, in window pixels; null with no splash to match. */
    val splashIcon = MutableStateFlow<android.graphics.RectF?>(null)

    /** True while the intro is on screen. */
    val playing = MutableStateFlow(false)

    /** Shared by Home's draw layers while the logo recedes; 1 outside a cold icon launch. */
    var homeReveal by mutableFloatStateOf(1f)

    /**
     * True once this start's intro is over, or it was decided there is none. Launch work that
     * would stutter the intro (the library sync, the folder rescan) waits for it.
     */
    val settled = MutableStateFlow(false)

    /**
     * True when this start came from a notification, a widget, a file or a link: nothing goes on
     * top of what it asked for (no intro, release pages or crash question). Those wait for an
     * open from the app icon.
     */
    val straightToDestination = MutableStateFlow(false)

    fun onRoute(route: io.github.roggzuay.ondalune.LaunchRoute) {
        val straight = route == io.github.roggzuay.ondalune.LaunchRoute.STRAIGHT
        straightToDestination.value = straight
        if (straight) {
            hasShownInProcess = true
            homeReveal = 1f
            playing.value = false
            settled.value = true
            splashGone.value = true
        }
    }

    fun shouldPlayIntroOnColdStart(reducedMotion: Boolean): Boolean {
        if (reducedMotion) {
            hasShownInProcess = true
            homeReveal = 1f
            settled.value = true
            return false
        }
        if (hasShownInProcess) {
            settled.value = true
            return false
        }
        hasShownInProcess = true
        homeReveal = 0f
        playing.value = true
        return true
    }

    /** Whether the splash should hand over to the intro rather than just go. */
    fun introPending(): Boolean = playing.value

    fun markCompleted() {
        hasShownInProcess = true
        homeReveal = 1f
        playing.value = false
        settled.value = true
    }

    fun hasCompletedInProcess(): Boolean = hasShownInProcess

    fun resetForTesting() {
        hasShownInProcess = false
        homeReveal = 1f
        playing.value = false
        settled.value = false
        straightToDestination.value = false
        splashIcon.value = null
        splashExiting.value = false
        splashGone.value = android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S
    }
}

@Composable
fun OndaluneMainShell(viewModel: OndaluneViewModel, openedTheme: android.net.Uri? = null, onThemeOpened: () -> Unit = {}) {
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val allTracks by viewModel.tracks.collectAsStateWithLifecycle()
    val tracks by viewModel.filteredTracks.collectAsStateWithLifecycle()
    val allAlbums by viewModel.albums.collectAsStateWithLifecycle()
    val albums by viewModel.filteredAlbums.collectAsStateWithLifecycle()
    val allArtists by viewModel.artists.collectAsStateWithLifecycle()
    val artists by viewModel.filteredArtists.collectAsStateWithLifecycle()
    val playlists by viewModel.filteredPlaylists.collectAsStateWithLifecycle()
    val genres by viewModel.filteredGenres.collectAsStateWithLifecycle()
    val folders by viewModel.filteredFolders.collectAsStateWithLifecycle()

    val currentDestination by viewModel.currentDestination.collectAsStateWithLifecycle()
    var pendingThemeUri by rememberSaveable { mutableStateOf<String?>(null) }
    val themeSnackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val themeApplyCount by viewModel.themeController.applyCount.collectAsStateWithLifecycle()
    // The Settings page open inside Settings; its title and back arrow are in the top bar.
    var settingsSection by rememberSaveable { mutableStateOf<SettingsExpandableSection?>(null) }
    LaunchedEffect(currentDestination) { if (currentDestination != PrimaryDestination.SETTINGS) settingsSection = null }
    LaunchedEffect(openedTheme) {
        if (openedTheme != null) {
            pendingThemeUri = openedTheme.toString()
            viewModel.setPlayerExpanded(false)
            viewModel.updateSearchQuery("")
            viewModel.selectDestination(PrimaryDestination.SETTINGS)
            settingsSection = SettingsExpandableSection.APPEARANCE_THEME
            onThemeOpened()
        }
    }
    val selectedListType by viewModel.selectedAlbumListType.collectAsStateWithLifecycle()
    val libraryFilterTab by viewModel.libraryFilterTab.collectAsStateWithLifecycle()
    val libraryViewMode by viewModel.libraryViewMode.collectAsStateWithLifecycle()
    val librarySortOption by viewModel.librarySortOption.collectAsStateWithLifecycle()
    val favouritesFilterTab by viewModel.favouritesFilterTab.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val catalogResults by viewModel.catalogResults.collectAsStateWithLifecycle()
    val lyricHits by viewModel.lyricResults.collectAsStateWithLifecycle()
    val recentSearches by viewModel.recentSearches.items.collectAsStateWithLifecycle()

    val currentTrack by viewModel.playback.currentTrack.collectAsStateWithLifecycle()
    val playbackQueue by viewModel.playback.playbackQueue.collectAsStateWithLifecycle()
    val currentLyrics by viewModel.lyrics.currentLyrics.collectAsStateWithLifecycle()
    val currentLyricsResult by viewModel.lyrics.currentLyricsResult.collectAsStateWithLifecycle()
    val lyricsSource by viewModel.lyrics.lyricsSource.collectAsStateWithLifecycle()
    val lyricsSearch by viewModel.lyrics.lyricsSearch.collectAsStateWithLifecycle()

    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isBuffering by viewModel.isBuffering.collectAsStateWithLifecycle()
    val downloadsMap by viewModel.downloadsMap.collectAsStateWithLifecycle()
    val offlineStorageSummary by viewModel.offlineStorageSummary.collectAsStateWithLifecycle()
    val songsAhead by viewModel.songsAhead.collectAsStateWithLifecycle()
    val coversSaved by viewModel.coversSaved.collectAsStateWithLifecycle()

    val speedPitchState by viewModel.sound.speedPitchState.collectAsStateWithLifecycle()
    val reverbState by viewModel.sound.reverbState.collectAsStateWithLifecycle()
    val sleepTimerState by viewModel.playback.sleepTimerState.collectAsStateWithLifecycle()
    val tabDisplayPreferences by viewModel.tabDisplayPreferences.collectAsStateWithLifecycle()

    val isPlayerExpanded by viewModel.isPlayerExpanded.collectAsStateWithLifecycle()
    val isRefreshingPlaylists by viewModel.isRefreshingPlaylists.collectAsStateWithLifecycle()
    val currentTempo by viewModel.currentTempo.collectAsStateWithLifecycle()
    val offlineSummary by viewModel.offlineSummary.collectAsStateWithLifecycle()
    val audioQuality by viewModel.audioQuality.collectAsStateWithLifecycle()
    val showDownloadsHint by viewModel.showDownloadsHint.collectAsStateWithLifecycle()
    // Your Mix launch, written by the hero each frame; the shell draws the zoom over its own bars.
    val heroLaunch = remember { HeroLaunch() }
    // How far the player is open; the mini player and the full player share it.
    val playerSheet = remember { PlayerSheetState() }
    val playerSheetScope = rememberCoroutineScope()
    LaunchedEffect(isPlayerExpanded) { playerSheet.settleTo(isPlayerExpanded, playerSheetScope) }
    val playerShown by remember { derivedStateOf { playerSheet.fraction > 0f } }
    val isSonicLabOpen by viewModel.isSonicLabSheetOpen.collectAsStateWithLifecycle()
    var sonicLabAtEffects by remember { mutableStateOf(false) }
    LaunchedEffect(isSonicLabOpen) { if (!isSonicLabOpen) sonicLabAtEffects = false }
    val isSpeedPitchOpen by viewModel.isSpeedPitchSheetOpen.collectAsStateWithLifecycle()
    val isSleepTimerOpen by viewModel.isSleepTimerSheetOpen.collectAsStateWithLifecycle()
    val isUserServerOpen by viewModel.isUserServerSheetOpen.collectAsStateWithLifecycle()
    val isAppIconSettingsOpen by viewModel.isAppIconSettingsOpen.collectAsStateWithLifecycle()
    val showServerOnboarding by viewModel.showServerOnboarding.collectAsStateWithLifecycle()
    val whatsNew by viewModel.updates.whatsNew.collectAsStateWithLifecycle()
    val whatsNewAsked by viewModel.updates.whatsNewAsked.collectAsStateWithLifecycle()
    // Opened from a notification, file or link: nothing goes on top of what was asked for.
    val straightToDestination by OndaluneLaunchIntroTracker.straightToDestination.collectAsStateWithLifecycle()
    // Release pages and other intros wait for the launch intro to finish.
    val introPlaying by OndaluneLaunchIntroTracker.playing.collectAsStateWithLifecycle()
    val showSpeedResetHint by viewModel.sound.showSpeedResetHint.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.updates.availableUpdate.collectAsStateWithLifecycle()
    val updateInstall by viewModel.updates.updateInstall.collectAsStateWithLifecycle()
    val updateCheckStatus by viewModel.updates.updateCheckStatus.collectAsStateWithLifecycle()
    val updateDetailsOpen by viewModel.updates.updateDetailsOpen.collectAsStateWithLifecycle()
    val updateBannerFolded by viewModel.updates.updateBannerFolded.collectAsStateWithLifecycle()
    val previousVersion by viewModel.updates.previousVersion.collectAsStateWithLifecycle()
    val rollback by viewModel.updates.rollback.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val onboardingSync by viewModel.onboardingSync.collectAsStateWithLifecycle()
    val homeZoom by animateFloatAsState(
        targetValue = if (showServerOnboarding) 0.9f else 1f,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "onboardingHomeZoom"
    )
    val isCutoutSyncActive by viewModel.isCutoutSyncActive.collectAsStateWithLifecycle()

    val nowPlayingTab by viewModel.nowPlayingTab.collectAsStateWithLifecycle()
    val shuffleMode by viewModel.playback.shuffleMode.collectAsStateWithLifecycle()
    val shuffleEnabled by viewModel.playback.shuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.playback.repeatMode.collectAsStateWithLifecycle()

    val eqPreset by viewModel.sound.equalizerPreset.collectAsStateWithLifecycle()
    val customEqBands by viewModel.sound.customEqBands.collectAsStateWithLifecycle()
    val eqBassDb by viewModel.sound.bassDb.collectAsStateWithLifecycle()
    val eqTrebleDb by viewModel.sound.trebleDb.collectAsStateWithLifecycle()
    val liveRecipeSound by viewModel.sound.liveSound.collectAsStateWithLifecycle()
    val loopUi by viewModel.loops.ui.collectAsStateWithLifecycle()
    val localEffectsSupported by viewModel.sound.effectsSupported.collectAsStateWithLifecycle()
    val customizationSettings by viewModel.customizationSettings.collectAsStateWithLifecycle()
    val localFolders by viewModel.musicFolders.localFolders.collectAsStateWithLifecycle()
    val folderScan by viewModel.musicFolders.folderScan.collectAsStateWithLifecycle()

    val selectedAlbumId by viewModel.selectedAlbumDetailId.collectAsStateWithLifecycle()
    val selectedArtistId by viewModel.selectedArtistDetailId.collectAsStateWithLifecycle()
    val selectedGenreName by viewModel.selectedGenreDetail.collectAsStateWithLifecycle()
    val selectedFolderPath by viewModel.selectedFolderDetail.collectAsStateWithLifecycle()
    val openHomeShelf by viewModel.openHomeShelf.collectAsStateWithLifecycle()
    val selectedPlaylistId by viewModel.selectedPlaylistDetailId.collectAsStateWithLifecycle()
    val shownPage = ShellNavState(currentDestination, selectedAlbumId, selectedArtistId, selectedGenreName, selectedFolderPath, openHomeShelf, selectedPlaylistId)
    // Held here, outside the tab transitions, so Home keeps its scroll position while a page from
    // it (or another tab) is open.
    val homeListState = rememberLazyListState()
    // A page keeps its saved state, its scroll position above all, while Back can still reach it.
    val pageStates = rememberSaveableStateHolder()
    val backTrail = remember { mutableListOf<String>() }

    var searchOpen by rememberSaveable { mutableStateOf(searchQuery.isNotEmpty()) }
    /** A tab press leaves search; pressing the open tab again otherwise takes it back to its top. */
    // Songs, albums and playlists started from a page; the player opens over them if that's asked for.
    fun openPlayerIfAsked() { if (customizationSettings.pages.actions.expandPlayer) viewModel.setPlayerExpanded(true) }
    fun startTrack(track: SubsonicTrack, queue: List<SubsonicTrack>? = null) { viewModel.playback.playTrack(track, queue); openPlayerIfAsked() }
    fun startAlbum(id: String, shuffle: Boolean) { viewModel.playback.playAlbum(id, shuffle); openPlayerIfAsked() }
    fun startPlaylist(playlist: SubsonicPlaylist, startAt: SubsonicTrack? = null) { viewModel.playback.playPlaylist(playlist, startAt); openPlayerIfAsked() }

    fun openTab(dest: PrimaryDestination) {
        val searching = searchOpen || searchQuery.isNotEmpty()
        if (searching) {
            searchOpen = false
            viewModel.updateSearchQuery("")
        }
        when {
            dest != currentDestination -> viewModel.selectDestination(dest)
            !searching -> viewModel.reselectDestination()
        }
    }

    // The mini player waits for the first song you play. A song restored from last time stays
    // loaded (headphone and notification play resume it) but out of the way.
    var playedThisSession by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isPlaying, isBuffering) { if (isPlaying || isBuffering) playedThisSession = true }
    val miniPlayerTrack = currentTrack?.takeIf { playedThisSession }

    // Scrolling a list down slides the mini player away; the slightest scroll up brings it back.
    var miniPlayerScrolledAway by remember { mutableStateOf(false) }
    val miniPlayerScrollWatcher = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (consumed.y < -2f) miniPlayerScrolledAway = true
                else if (consumed.y > 2f) miniPlayerScrolledAway = false
                return Offset.Zero
            }
        }
    }
    // A new page or a new song shows it again.
    LaunchedEffect(currentDestination, selectedAlbumId, selectedArtistId, selectedPlaylistId, openHomeShelf, currentTrack?.id) {
        miniPlayerScrolledAway = false
    }
    val scrollToTopSignal by viewModel.scrollToTopSignal.collectAsStateWithLifecycle()

    val pingDiagnostic by viewModel.pingDiagnostic.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val homeShelves by viewModel.homeShelves.collectAsStateWithLifecycle()
    val soundPlays by viewModel.soundPlays.collectAsStateWithLifecycle()
    val pendingSoundSave by viewModel.sound.pendingSave.collectAsStateWithLifecycle()
    val soundOffer by viewModel.soundProfiles.offer.collectAsStateWithLifecycle()
    // Kept as the State itself, not unwrapped, so this value alone does not invalidate the shell;
    // the strip reads it where it draws. Worth knowing that it is not the whole story: a slide
    // writes the speed and reverb state every 50ms too, and those are read with `by` above, so
    // the shell does recompose about twenty times a second for the length of a slide. Pushing
    // those four down to the sheets that actually want them is the fix, and is its own job.
    val soundGlide = viewModel.soundProfiles.glide.collectAsStateWithLifecycle()
    val castState by viewModel.cast.state.collectAsStateWithLifecycle()
    val shareSongOpen by viewModel.isShareSongOpen.collectAsStateWithLifecycle()
    val mixSeedOpen by viewModel.isMixSeedOpen.collectAsStateWithLifecycle()
    val libraryDecades by viewModel.libraryDecades.collectAsStateWithLifecycle()
    val libraryGenres by viewModel.genres.collectAsStateWithLifecycle()
    val soundProfilesOpen by viewModel.isSoundProfilesOpen.collectAsStateWithLifecycle()
    val listeningStatsOpen by viewModel.isListeningStatsOpen.collectAsStateWithLifecycle()
    val listeningStats by viewModel.listeningStats.collectAsStateWithLifecycle()
    val libraryTotals by viewModel.libraryTotals.collectAsStateWithLifecycle()
    val statsWindow by viewModel.statsWindow.collectAsStateWithLifecycle()
    val countingSince by viewModel.countingSince.collectAsStateWithLifecycle()
    val savedSounds by viewModel.savedSounds.collectAsStateWithLifecycle()
    val soundPlaysAll by viewModel.soundPlaysAll.collectAsStateWithLifecycle()
    val savedEqCurves by viewModel.sound.savedEqCurves.collectAsStateWithLifecycle()
    val lastBackupMs by viewModel.lastBackupMs.collectAsStateWithLifecycle()
    val listenBrainz by viewModel.listenBrainz.state.collectAsStateWithLifecycle()
    // Each time the app comes back: the server may have new music since. Switching servers refreshes on its own.
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.refreshOnForeground() }

    val activeServer = viewModel.activeServer()
    val reverbProcessingMode by viewModel.reverbProcessingMode.collectAsStateWithLifecycle()
    val isPlayingOfflineFile by viewModel.isPlayingOfflineFile.collectAsStateWithLifecycle()
    val playingFromPlaylist by viewModel.playingFromPlaylist.collectAsStateWithLifecycle()
    var homePullProgress by remember { mutableFloatStateOf(0f) }
    val libraryFilters by viewModel.libraryFilters.collectAsStateWithLifecycle()
    val librarySources by viewModel.librarySources.collectAsStateWithLifecycle()
    val collectionSourceFilters: @Composable () -> Unit = {
        LibrarySourceFilterPills(librarySources, libraryFilters, viewModel::setLibraryFilters)
    }
    val allServerTracks by viewModel.allServerTracks.collectAsStateWithLifecycle()
    var filterSheetOpen by remember { mutableStateOf(false) }
    val trackSelection = remember { TrackSelection() }
    var selectionSheetOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = trackSelection.active) { trackSelection.clear() }
    val allPlaylists by viewModel.playlists.collectAsStateWithLifecycle()
    val currentPlaylists by rememberUpdatedState(allPlaylists)
    val currentLibrary by rememberUpdatedState(allServerTracks)
    val currentArtists by rememberUpdatedState(allArtists)
    var held by remember { mutableStateOf<HoldTarget?>(null) }
    val trackActions = remember(viewModel) {
        object : TrackActions {
            override val playlists get() = currentPlaylists
            override fun playNext(tracks: List<SubsonicTrack>) = viewModel.playback.playTracksNext(tracks)
            override fun addToQueue(tracks: List<SubsonicTrack>) = viewModel.playback.addTracksToQueue(tracks)
            override fun toggleFavourite(track: SubsonicTrack) = viewModel.toggleStarTrack(track)
            override fun setFavourite(tracks: List<SubsonicTrack>, favourite: Boolean) = viewModel.setTracksFavourite(tracks, favourite)
            override fun download(tracks: List<SubsonicTrack>) = viewModel.downloadTracks(tracks)
            override fun removeDownload(track: SubsonicTrack) = viewModel.removeOfflineDownload(track.id)
            override fun cancelDownloads(tracks: List<SubsonicTrack>) = viewModel.cancelOfflineDownloads(tracks.map { it.id })
            override fun resumeDownloads(tracks: List<SubsonicTrack>) = viewModel.resumeOfflineDownloads(tracks.map { it.id })
            override fun removeDownloads(tracks: List<SubsonicTrack>) = viewModel.removeOfflineDownloads(tracks.map { it.id })
            override fun addToPlaylist(tracks: List<SubsonicTrack>, playlist: SubsonicPlaylist) = viewModel.addTracksToPlaylist(tracks, playlist)
            override fun createPlaylist(name: String, tracks: List<SubsonicTrack>) = viewModel.createPlaylist(name, "", tracks.map { it.id })
            override fun openAlbum(track: SubsonicTrack) = viewModel.openAlbumAnywhere(track.albumId)
            override fun openArtist(track: SubsonicTrack) = viewModel.openArtistFromTrack(track)
            override fun openArtist(artistId: String, name: String) = viewModel.openArtistByName(artistId, name)
            override fun originalOf(track: SubsonicTrack) = viewModel.originalOf(track)
            override fun saveDetails(track: SubsonicTrack, title: String, artist: String, genre: String, year: Int) =
                viewModel.saveTrackDetails(track, title, artist, genre, year)
            override fun tracksOf(target: HoldTarget): List<SubsonicTrack> = when (target) {
                is HoldTarget.Song -> listOf(target.track)
                is HoldTarget.Album -> currentLibrary.filter { it.albumId == target.album.id }
                is HoldTarget.Artist -> currentLibrary.filter {
                    (target.id.isNotBlank() && it.artistId == target.id) || it.artist.equals(target.name, ignoreCase = true)
                }
                is HoldTarget.Playlist -> currentLibrary.associateBy { it.id }.let { byId -> target.playlist.trackIds.mapNotNull(byId::get) }
                is HoldTarget.Songs -> target.tracks
            }
            override fun play(target: HoldTarget, shuffle: Boolean) {
                val tracks = tracksOf(target)
                when {
                    tracks.isEmpty() -> Unit
                    shuffle -> viewModel.playback.startSmartShuffleSession(tracks)
                    target is HoldTarget.Playlist -> viewModel.playback.playPlaylist(target.playlist)
                    else -> viewModel.playback.playInOrder(tracks)
                }
            }
            private fun artistOf(id: String, name: String) =
                currentArtists.firstOrNull { it.id == id } ?: currentArtists.firstOrNull { it.name.equals(name, ignoreCase = true) }
            override fun isFavouriteArtist(id: String, name: String) =
                artistOf(id, name)?.let { it.id in viewModel.favouriteArtistIds.value }
            override fun toggleFavouriteArtist(id: String, name: String) {
                artistOf(id, name)?.let(viewModel::toggleFavouriteArtist)
            }
            override fun deletePlaylist(playlist: SubsonicPlaylist) = viewModel.deletePlaylist(playlist.id)
        }
    }
    val favouriteArtistIds by viewModel.favouriteArtistIds.collectAsStateWithLifecycle()
    val songFeatures by viewModel.songFeatures.collectAsStateWithLifecycle()
    val similarArtistIds by viewModel.similarArtistIds.collectAsStateWithLifecycle()
    // Artist pages on screen (id → portrait); during a page change two can briefly overlap, and
    // the one shown last decides.
    val shownPortraits = remember { mutableStateListOf<Pair<String, String?>>() }
    val artistExtras = remember(favouriteArtistIds, similarArtistIds, allArtists) {
        ArtistExtras(
            favourites = favouriteArtistIds,
            similar = similarArtistIds,
            allArtists = allArtists,
            onToggleFavourite = viewModel::toggleFavouriteArtist,
            onOpenArtist = viewModel::openArtistDetail,
            onShowPortrait = { id, url -> shownPortraits.removeAll { it.first == id }; shownPortraits += id to url },
            onHidePortrait = { id -> shownPortraits.removeAll { it.first == id } }
        )
    }
    // One fixed order for every downloads list: rows never trade places as they progress.
    val tracksById = remember(allServerTracks) { allServerTracks.associateBy { it.id } }
    val downloadOrder = remember { DownloadOrder() }
    val downloadComparator = remember(tracksById) { downloadOrder.comparator { tracksById[it]?.trackNumber ?: 0 } }
    val activeDownloads = remember(downloadsMap, downloadComparator) {
        downloadOrder.place(downloadsMap.values)
        downloadsMap.values.filter {
            it.status == OfflineDownloadState.DOWNLOADING.name || it.status == OfflineDownloadState.QUEUED.name
        }.sortedWith(downloadComparator)
    }
    var showDownloads by remember { mutableStateOf(false) }
    // Failures after the downloads sheet was last seen keep the activity button up, in red.
    var downloadsSeenAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val unseenDownloadFailures = remember(downloadsMap, downloadsSeenAt) {
        downloadsMap.values.any { it.status == OfflineDownloadState.FAILED.name && it.updatedAtMs > downloadsSeenAt }
    }

    val anyModalOpen = isPlayerExpanded || isSonicLabOpen || isSpeedPitchOpen ||
        isSleepTimerOpen || isUserServerOpen || isAppIconSettingsOpen || showServerOnboarding
    val anySubDetailOpen = openHomeShelf != null || selectedAlbumId != null || selectedArtistId != null ||
        selectedGenreName != null || selectedFolderPath != null || selectedPlaylistId != null

    if (currentDestination != PrimaryDestination.HOME && !anyModalOpen && !anySubDetailOpen) {
        BackHandler {
            // A page that isn't on the bar was opened from Library, so Back returns there.
            val fromLibrary = currentDestination != PrimaryDestination.SETTINGS &&
                currentDestination.route !in customizationSettings.navigationLayout.sanitized().ids
            viewModel.selectDestination(if (fromLibrary) PrimaryDestination.LIBRARY else PrimaryDestination.HOME)
        }
    }
    // Back from the recent searches closes the search; from results it is the results' own.
    BackHandler(enabled = searchOpen && searchQuery.isBlank()) { searchOpen = false }

    // The bar's destinations in the person's own order. Search opens the search field over the
    // page instead of leaving it.
    val navLayout = customizationSettings.navigationLayout.sanitized()
    val navItems = remember(navLayout) { navLayout.entries() }
    val pageOptions = customizationSettings.pages
    // A phone on its side has the sidebar of old, whatever a tablet's backup left in its settings.
    val tabletDevice = isTabletDevice()
    val sidebarList = if (tabletDevice) pageOptions.tablet.sidebarList else SidebarList.NONE
    var phoneSidebarOpen by rememberSaveable { mutableStateOf(true) }
    val sidebarLinks = remember(sidebarList, allPlaylists, homeShelves.recentlyAdded) {
        when (sidebarList) {
            SidebarList.NONE -> emptyList()
            SidebarList.PLAYLISTS -> allPlaylists.take(40).map { SidebarLink(it.id, it.name) }
            SidebarList.ALBUMS -> homeShelves.recentlyAdded.take(20).map { SidebarLink(it.id, it.name, it) }
        }
    }
    val sampleSong = tracks.firstOrNull()
    val pageEditor = remember(pageOptions, customizationSettings.showCodecBadgesInLists, sampleSong) {
        PageEditor(pageOptions, customizationSettings.showCodecBadgesInLists, sampleSong, viewModel.settings::setPages, viewModel.settings::setCodecBadgesInLists)
    }
    val libraryShortcuts = remember(pageOptions.library, navLayout) { pageOptions.library.shortcuts(navLayout) }
    // A tab taken out of Library's row can't stay the open one: there'd be no way to tell, or to leave it.
    LaunchedEffect(libraryShortcuts, libraryFilterTab) {
        if (libraryShortcuts.none { it.name == libraryFilterTab.name }) {
            viewModel.selectLibraryFilterTab(LibraryFilterTab.valueOf(libraryShortcuts.first { it.isList }.name))
        }
    }
    val navSelected = if (searchOpen && NavigationLayout.Search in navLayout.ids) NavigationLayout.Search
        else navLayout.entryFor(currentDestination.route).orEmpty()
    fun openNavEntry(id: String) {
        if (id == NavigationLayout.Search) searchOpen = true
        else PrimaryDestination.entries.firstOrNull { it.route == id }?.let(::openTab)
    }

    val context = LocalContext.current
    val hazeState = rememberHazeState()
    // An open album page's blurred cover, drawn here so it also lies behind the top bar.
    val pageBackdrop = remember { PageBackdrop() }
    val navigationBall = remember { NavigationBallState() }
    LaunchedEffect(isPlayerExpanded) { if (isPlayerExpanded) navigationBall.open = false }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    // Offer to lift battery optimisation the first time the user comes back after leaving the app
    // with music playing: that's when it matters, and the first song isn't interrupted by it.
    var showBatteryPrompt by remember { mutableStateOf(false) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val playingNow by rememberUpdatedState(isPlaying)
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        var leftWhilePlaying = false
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> if (playingNow) leftWhilePlaying = true
                Lifecycle.Event.ON_START -> if (leftWhilePlaying && BackgroundPlayback.shouldPrompt(context)) {
                    BackgroundPlayback.markPrompted(context)
                    showBatteryPrompt = true
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isPlaying, activeDownloads.isNotEmpty()) {
        if ((isPlaying || activeDownloads.isNotEmpty()) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    val hapticManager = rememberHapticFeedbackManager(
        enabled = customizationSettings.hapticWobbleButtons
    )

    // Observe play/pause state transitions so starting a song from any list, mini-player,
    // full-screen studio, or sleep-timer pause delivers the play/pause transition haptic
    var previousIsPlaying by remember { mutableStateOf(isPlaying) }
    LaunchedEffect(isPlaying) {
        if (isPlaying != previousIsPlaying) {
            previousIsPlaying = isPlaying
            hapticManager.performPlayPauseTransition(isStartingPlay = isPlaying)
        }
    }

    val motionSettings = remember { derivedStateOf { customizationSettings.motionArtwork } }
    val motionCacheBytes by viewModel.motionArtwork.cacheBytes.collectAsStateWithLifecycle()
    val motionLibraryRun by viewModel.motionArtwork.libraryRun.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { viewModel.motionArtwork.measure() } }
    val motionArtwork = remember(viewModel) { MotionArtworkUi(viewModel.motionArtwork, motionSettings) }
    CompositionLocalProvider(
        LocalTrackSources provides remember(servers) { servers.associate { it.id to TrackSourceInfo(it.name, it.source) } },
        LocalMotionArtwork provides motionArtwork,
        LocalHapticFeedbackManager provides hapticManager,
        LocalTrackActions provides trackActions,
        LocalPageEditor provides pageEditor,
        LocalHold provides { target: HoldTarget -> hapticManager.performSubtleTick(); held = target },
        LocalTrackSelection provides trackSelection,
        LocalDownloads provides downloadsMap,
        LocalArtistExtras provides artistExtras
    ) {
        val artworkPalette = rememberArtworkPalette(currentTrack)
        // On an artist page the app takes the portrait's colours; the full player, and every other
        // page, keep the playing song's. Playing a song from the page doesn't change them.
        val portraitUrl = shownPortraits.lastOrNull()?.second
        val portraitPalette by produceState(portraitUrl?.let { ArtworkPaletteCache.peek(it) }, portraitUrl) {
            value = portraitUrl?.let { ArtworkPaletteCache.peek(it) ?: ArtworkPaletteCache.load(context, it) }
        }
        val portraitTheme = portraitPalette?.takeIf { portraitUrl != null && !isPlayerExpanded }
        // The playing song's own scheme: the player, the mini player and the playing song's
        // buttons wear it, so they hint at the cover; everything else keeps the app's colours.
        val systemDark = isSystemInDarkTheme()
        val appDark = when (customizationSettings.themeMode) {
            AppThemeMode.SYSTEM -> systemDark
            AppThemeMode.LIGHT -> false
            AppThemeMode.DARK, AppThemeMode.AMOLED -> true
        }
        val songScheme = rememberSeededScheme(
            artworkPalette.seedHex, appDark, customizationSettings.themeMode == AppThemeMode.AMOLED,
            customizationSettings.paletteStyle, customizationSettings.contrast
        )
        // Follow the cover: every page is painted from the playing song, so the whole app shifts
        // with the music. One steady colour: the app keeps the phone's palette and only the player
        // and the playing song's buttons wear the cover. My colour: the same, from a colour you
        // picked. An artist page still wins over all three.
        val appSeed = appSeedHex(portraitTheme?.seedHex, artworkPalette.seedHex, customizationSettings)
        CompositionLocalProvider(
            LocalArtworkPalette provides artworkPalette,
            LocalSongScheme provides songScheme,
            LocalPageBackdrop provides pageBackdrop,
            LocalLaunchReveal provides { OndaluneLaunchIntroTracker.homeReveal }
        ) {
        OndaluneExpressiveTheme(
            seedHex = appSeed,
            // A change of where the colours come from fades; a new cover under "follow the cover"
            // switches at once, so a track change never stutters the whole app.
            transitionKey = "theme:$themeApplyCount:" + when {
                portraitTheme != null -> "artist:$portraitUrl"
                customizationSettings.appColorSource == AppColorSource.COVER -> "cover"
                customizationSettings.appColorSource == AppColorSource.CUSTOM -> "custom:${customizationSettings.colorSeedHex}"
                else -> "app"
            },
            themeMode = customizationSettings.themeMode,
            cornerStylePreset = customizationSettings.cornerStylePreset,
            headerFont = customizationSettings.headerFont,
            bodyFont = customizationSettings.bodyFont,
            spec = remember(customizationSettings) { customizationSettings.styleSpec() },
            motionStyle = customizationSettings.motionStyle,
            palette = customizationSettings.paletteStyle,
            contrast = customizationSettings.contrast
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                val isExpandedScreen = maxWidth >= 640.dp
                val isTabletScreen = maxWidth >= TabletMinWidthDp.dp
                val desk = tabletDesk()
                // The bar beside the page. A tablet may have it at the bottom instead, like a phone.
                val navBeside = isExpandedScreen && desk.navPlace == TabletNavPlace.SIDE
                val sidebarOpen = if (tabletDevice) desk.sidebarOpen else phoneSidebarOpen
                val floating = desk.sidebarStyle == SidebarStyle.GLASS
                val sideRoom = when {
                    !navBeside -> 0
                    !isTabletScreen -> 96
                    else -> (if (sidebarOpen) desk.sidebarWidth else TabletOptions.FoldedSidebar) + if (floating) DeskMargin else 0
                }
                // Settings has two columns of its own and needs the room.
                val panel = desk.panel.takeIf {
                    miniPlayerTrack != null && currentDestination != PrimaryDestination.SETTINGS &&
                        desk.panelFits(maxWidth.value - if (floating) DeskMargin else 0, sideRoom.toFloat())
                }
                val railOnRight = pageOptions.nav.railOnRight
                val pageEdges = PageEdges(
                    start = if (railOnRight) panel == null else !navBeside,
                    end = if (railOnRight) !navBeside else panel == null
                )
                // With the playing song out on the panel, a second, smaller one would only repeat it.
                val miniTrack = miniPlayerTrack.takeIf { panel != SidePanel.PLAYER }

                ShellAlbumBackdrop(pageBackdrop, shownPage.albumId, hazeState, shownPage.artistId)
                Scaffold(
                    modifier = Modifier.graphicsLayer {
                        val zoom = homeZoom * (1f + 0.08f * (1f - OndaluneLaunchIntroTracker.homeReveal))
                        scaleX = zoom; scaleY = zoom
                    },
                    snackbarHost = { androidx.compose.material3.SnackbarHost(themeSnackbar) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    // The box above already paints the page colour; clear here lets an album's
                    // cover show through the top bar.
                    containerColor = Color.Transparent,
                    // A clear container has no colour to derive one from, so icons without a
                    // tint (the bar's search, filter, settings) would fall back to black.
                    contentColor = MaterialTheme.colorScheme.onBackground,
                    topBar = {
                        // Artist pages show their portrait up to the top instead (selection still gets its bar).
                        // Leaving one, the bar is back at full height at once: the page coming in is laid
                        // out under it from its first frame, so it reopens where it was left.
                        val artistPageShown = shownPage.detailKey?.startsWith("artist:") == true
                        AnimatedVisibility(
                            visible = shownPortraits.isEmpty() || !artistPageShown || trackSelection.active,
                            modifier = Modifier.launchArrival(y = (-72).dp).rollsUp(navigationBall),
                            enter = fadeIn(),
                            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                        ) {
                        if (trackSelection.active) {
                            SelectionTopBar(selection = trackSelection, onMore = { selectionSheetOpen = true })
                        } else {
                        OndaluneTopBar(
                            title = settingsSection?.takeIf { currentDestination == PrimaryDestination.SETTINGS && !isTabletScreen }?.title ?: currentDestination.label,
                            searchQuery = searchQuery,
                            searchOpen = searchOpen,
                            statusBanner = statusBanner,
                            filtersActive = libraryFilters.active,
                            isSettingsActive = currentDestination == PrimaryDestination.SETTINGS,
                            bannerBusy = isCutoutSyncActive,
                            onQueryChange = viewModel::updateSearchQuery,
                            onSearchOpenChange = { searchOpen = it },
                            onSubmitSearch = viewModel::rememberSearch,
                            onOpenFilters = { filterSheetOpen = true },
                            onOpenSettings = { viewModel.selectDestination(PrimaryDestination.SETTINGS) },
                            onDismissBanner = viewModel::dismissBanner,
                            showSearch = pageOptions.nav.searchButton || NavigationLayout.Search !in navLayout.ids,
                            // On a tablet the open section sits beside the list: nothing to go back to.
                            onBack = if (currentDestination == PrimaryDestination.SETTINGS && settingsSection != null && !isTabletWidth()) {
                                { settingsSection = null }
                            } else {
                                null
                            }
                        )
                        }
                        }
                    },
                    floatingActionButton = {
                        // An album page already shows its own download in place.
                        val shownInPlace = selectedAlbumId != null &&
                            activeDownloads.isNotEmpty() && activeDownloads.all { it.albumId == selectedAlbumId }
                        DownloadActivityButton(
                            visible = (activeDownloads.isNotEmpty() || unseenDownloadFailures) &&
                                !showDownloads && !isPlayerExpanded && !shownInPlace,
                            active = activeDownloads,
                            hasUnseenFailures = unseenDownloadFailures,
                            onClick = { showDownloads = true }
                        )
                    },
                    bottomBar = {
                        if (!navBeside) {
                            val blendedDock = customizationSettings.dockStyle == DockStyle.STATIC
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .launchArrival(y = 120.dp, order = 2)
                                    // Standard dock: the mini player and the bar share one lightly
                                    // blurred ground, so the page passes under a single surface.
                                    .then(if (blendedDock) Modifier.blendedBar(hazeState) else Modifier)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                // Said once, on the first launch, and standing on the bar it is
                                // about. It waits for setup and any "What's new" to be out of the way.
                                AnimatedVisibility(
                                    visible = !customizationSettings.seenDockIntro &&
                                        !showServerOnboarding && whatsNew == null && !isPlayerExpanded,
                                    enter = expandVertically() + fadeIn(),
                                    exit = shrinkVertically() + fadeOut()
                                ) {
                                    NavBarIntroNote(
                                        onOpenAppearance = {
                                            viewModel.settings.markDockIntroSeen()
                                            openTab(PrimaryDestination.SETTINGS)
                                            settingsSection = SettingsExpandableSection.APPEARANCE_THEME
                                        },
                                        onDismiss = viewModel.settings::markDockIntroSeen,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }

                                val miniPlayer = @Composable { androidx.compose.animation.AnimatedVisibility(
                                    visible = miniTrack != null &&
                                        !(customizationSettings.hideMiniPlayerOnScroll && miniPlayerScrolledAway),
                                    modifier = Modifier.rollsUp(navigationBall),
                                    enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                                    exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
                                ) {
                                    val activeTrack = miniTrack ?: return@AnimatedVisibility
                                    PlaybackPosition(viewModel) { positionMs, durationMs ->
                                        FloatingExpressiveMiniPlayer(
                                            track = activeTrack,
                                            hazeState = hazeState,
                                            isPlaying = isPlaying,
                                            isBuffering = isBuffering,
                                            positionMs = positionMs,
                                            durationMs = durationMs,
                                            onTogglePlay = viewModel.playback::togglePlayPause,
                                            onSkipNext = viewModel.playback::skipNext,
                                            onSkipPrevious = { viewModel.playback.skipPrevious(restartIfPlayed = false) },
                                            onExpand = { viewModel.setPlayerExpanded(true) },
                                            blended = blendedDock,
                                            sheet = playerSheet
                                        )
                                    }
                                } }

                                val dock = @Composable { ExpressiveNavigationDock(
                                    items = navItems,
                                    selectedId = navSelected,
                                    dockStyle = customizationSettings.dockStyle,
                                    navigationLayout = navLayout,
                                    hazeState = hazeState,
                                    ballState = navigationBall,
                                    onSelect = ::openNavEntry
                                ) }
                                // On a tablet the bar keeps a hand's reach in the middle; the Ball keeps its corner.
                                if (customizationSettings.dockStyle == DockStyle.BALL) {
                                    NavigationBallBar(navigationBall, miniPlayer, dock)
                                } else Column(Modifier.widthIn(max = 720.dp).align(Alignment.CenterHorizontally)) {
                                    miniPlayer()
                                    dock()
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    val topBarRoom = remember(innerPadding) { { innerPadding.calculateTopPadding() } }
                    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    // No bottom inset: lists scroll under the dock and mini player (every tab
                    // ends with room for them), which is what makes the Standard dock see-through.
                    // Nor a top one: each page keeps clear of the bar itself, so one with a picture
                    // edge to edge can run it on up behind the bar.
                    Row(
                        Modifier
                            .fillMaxSize()
                            // Touching the page rolls the Ball bar up, and still does what it was for.
                            .rollsUp(navigationBall)
                    ) {
                        val rail: @Composable () -> Unit = {
                            if (isTabletScreen && navBeside) {
                                // Pages without the top bar (an artist's) leave its room, so the tabs stay put.
                                // 76 dp: the bar's own height under the status bar (OndaluneTopBar).
                                val ground = Modifier.deskGround(desk.sidebarStyle, hazeState)
                                TabletSidebar(
                                    entries = navItems,
                                    current = navSelected.ifEmpty { currentDestination.route },
                                    onRight = pageOptions.nav.railOnRight,
                                    onOpen = ::openNavEntry,
                                    expanded = sidebarOpen,
                                    openWidth = desk.sidebarWidth.dp,
                                    ground = ground,
                                    extraWidth = if (floating) DeskMargin.dp else 0.dp,
                                    links = sidebarLinks,
                                    currentLink = if (sidebarList == SidebarList.ALBUMS) shownPage.albumId else shownPage.playlistId,
                                    onOpenLink = { if (sidebarList == SidebarList.ALBUMS) viewModel.openAlbumAnywhere(it) else viewModel.openPlaylistAnywhere(it) },
                                    onExpandedChange = { open ->
                                        if (tabletDevice) viewModel.settings.setPages { it.copy(tablet = it.tablet.copy(sidebarOpen = open)) }
                                        else phoneSidebarOpen = open
                                    },
                                    modifier = Modifier.belowTopBar(topBarRoom),
                                    topGap = { (statusTop + 76.dp - innerPadding.calculateTopPadding()).coerceAtLeast(0.dp) }
                                )
                            } else if (navBeside) {
                                NavigationRail(
                                    // On the page itself, like the phone's bar: no slab of its own
                                    // beside an album's cover.
                                    containerColor = Color.Transparent,
                                    // It stands under the top bar, which has the status bar's room.
                                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                                    modifier = Modifier.belowTopBar(topBarRoom).fillMaxHeight().widthIn(min = 96.dp).testTag("navigation_rail")
                                ) {
                                    // Six icons are more than a small phone held sideways has height for.
                                    Column(
                                        Modifier.verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    navItems.forEach { entry ->
                                        val selected = entry.id == navSelected
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { openNavEntry(entry.id) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) entry.selectedIcon else entry.unselectedIcon,
                                                    contentDescription = entry.label
                                                )
                                            },
                                            label = if (pageOptions.nav.labels == NavLabels.NEVER) null else ({ Text(entry.label) }),
                                            alwaysShowLabel = pageOptions.nav.labels == NavLabels.ALWAYS,
                                            modifier = Modifier.testTag("nav_rail_${entry.id}")
                                        )
                                    }
                                    }
                                }
                            }
                        }
                        val sidePanel: @Composable () -> Unit = {
                            val onLeft = pageOptions.nav.railOnRight
                            // In the page's colours, like the sidebar; only what stands on it takes the song's.
                            val panelGround = Modifier.deskGround(desk.sidebarStyle, hazeState)
                            if (panel != null && miniPlayerTrack != null) MaterialTheme(colorScheme = LocalSongScheme.current ?: MaterialTheme.colorScheme) {
                                TabletPanel(
                                    shown = panel,
                                    onShow = { next -> viewModel.settings.setPages { it.copy(tablet = it.tablet.copy(panel = next)) } },
                                    onOpenPlayer = { viewModel.setPlayerExpanded(true) },
                                    width = desk.panelWidth.dp + if (floating) DeskMargin.dp else 0.dp,
                                    ground = panelGround,
                                    onLeft = onLeft,
                                    // Level with the sidebar, also on a page without a top bar.
                                    modifier = Modifier.belowTopBar { maxOf(topBarRoom(), statusTop + 76.dp) }
                                ) { shown, area ->
                                    when (shown) {
                                        SidePanel.QUEUE -> UpNextList(
                                            playbackQueue, miniPlayerTrack.id, isPlaying, shuffleMode, customizationSettings.smartShuffleProfile,
                                            onSelectTrack = { viewModel.playback.playFromQueue(it) },
                                            onRemoveTrack = viewModel.playback::removeTrackFromQueue,
                                            onMoveTrack = viewModel.playback::moveQueueTrack,
                                            modifier = area.testTag("panel_queue_list"), compact = true, follow = true
                                        )
                                        SidePanel.LYRICS -> Box(area.padding(horizontal = 16.dp).testTag("panel_lyrics_body")) {
                                            SyncedLyricsPane(
                                                currentLyrics, currentLyricsResult, viewModel::audiblePositionMs, isPlaying, viewModel::seekTo,
                                                source = lyricsSource, onOpenSource = { viewModel.setPlayerExpanded(true) }
                                            )
                                        }
                                        else -> PanelPlayer(
                                            track = miniPlayerTrack,
                                            isPlaying = isPlaying,
                                            onTogglePlay = viewModel.playback::togglePlayPause,
                                            onSkipNext = viewModel.playback::skipNext,
                                            onSkipPrevious = { viewModel.playback.skipPrevious() },
                                            onToggleStar = { viewModel.toggleStarTrack(miniPlayerTrack) },
                                            onOpenArtist = { viewModel.openArtistFromTrack(miniPlayerTrack) },
                                            modifier = area
                                        ) {
                                            PlaybackPosition(viewModel) { positionMs, durationMs ->
                                                PlayerProgress(
                                                    { positionMs }, durationMs, isPlaying, customizationSettings.animatedSquigglyWave, customizationSettings.showRemainingTime,
                                                    null, viewModel::seekTo, {}
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (pageOptions.nav.railOnRight) sidePanel() else rail()

                        Column(modifier = Modifier.weight(1f).nestedScroll(miniPlayerScrollWatcher)) {
                            val reducedMotion = LocalReducedMotion.current
                            LaunchedEffect(shownPage.key) { backTrail.follow(shownPage, pageStates) }
                            AnimatedContent(
                                targetState = shownPage,
                                contentKey = { it.key },
                                transitionSpec = {
                                    when {
                                        reducedMotion -> fadeIn(tween(110)).togetherWith(fadeOut(tween(90)))
                                        // Same tab, detail pushed or popped: shared axis X (forward in, back out).
                                        targetState.destination == initialState.destination ->
                                            sharedAxisX(forward = targetState.depth >= initialState.depth)
                                        // Top-level destinations: fade through, as bottom navigation specifies.
                                        else -> fadeThrough()
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .hazeSource(hazeState),
                                label = "mainTabTransition"
                            ) { nav ->
                                CompositionLocalProvider(LocalTopBarRoom provides topBarRoom, LocalPageEdges provides pageEdges) {
                                Box(Modifier.fillMaxSize().belowTopBar(topBarRoom)) {
                                pageStates.SaveableStateProvider(nav.key) {
                                // Render the snapshot this content was created for, so an outgoing
                                // detail screen keeps its content while it animates away.
                                val destination = nav.destination
                                val selectedAlbumId = nav.albumId
                                val selectedArtistId = nav.artistId
                                val selectedGenreName = nav.genreName
                                val selectedFolderPath = nav.folderPath
                                val openHomeShelf = nav.shelf
                                val selectedPlaylistId = nav.playlistId
                                if (searchQuery.isNotBlank() && destination != PrimaryDestination.SETTINGS) {
                                    SmartDynamicSearchScreen(
                                        searchQuery = searchQuery,
                                        allTracks = allTracks,
                                        allAlbums = allAlbums,
                                        allArtists = allArtists,
                                        matchedTracks = tracks,
                                        matchedAlbums = albums,
                                        matchedArtists = artists,
                                        matchedPlaylists = playlists,
                                        matchedGenres = genres,
                                        matchedFolders = folders,
                                        lyricHits = lyricHits,
                                        catalogTracks = catalogResults,
                                        currentTrackId = currentTrack?.id,
                                        isPlaying = isPlaying,
                                        selectedAlbumId = selectedAlbumId,
                                        selectedArtistId = selectedArtistId,
                                        selectedGenreName = selectedGenreName,
                                        selectedFolderPath = selectedFolderPath,
                                        onUpdateQuery = viewModel::updateSearchQuery,
                                        onClearSearch = { viewModel.updateSearchQuery("") },
                                        onCloseSearch = { viewModel.updateSearchQuery(""); searchOpen = false },
                                        // Opening or playing a result is what puts the search on the recent list.
                                        onPlayTrack = { track, queueCtx -> viewModel.rememberSearch(); startTrack(track, queueCtx) },
                                        onToggleStarTrack = viewModel::toggleStarTrack,
                                        onOpenAlbum = { if (it != null) viewModel.rememberSearch(); viewModel.openAlbumDetail(it) },
                                        onPlayAlbum = { id, shuffle -> viewModel.rememberSearch(); startAlbum(id, shuffle) },
                                        onOpenArtist = { if (it != null) viewModel.rememberSearch(); viewModel.openArtistDetail(it) },
                                        onOpenGenre = { if (it != null) viewModel.rememberSearch(); viewModel.openGenreDetail(it) },
                                        onOpenFolder = { if (it != null) viewModel.rememberSearch(); viewModel.openFolderDetail(it) },
                                        onPlayPlaylist = { viewModel.rememberSearch(); startPlaylist(it) }
                                    )
                                } else if (searchOpen && destination != PrimaryDestination.SETTINGS) {
                                    RecentSearchesPanel(
                                        searches = recentSearches,
                                        onPick = viewModel::updateSearchQuery,
                                        onRemove = viewModel.recentSearches::remove,
                                        onClearAll = viewModel.recentSearches::clear,
                                        onClose = { searchOpen = false }
                                    )
                                } else when (destination) {
                                    PrimaryDestination.HOME -> {
                                        ListenNowHomeScreen(
                                            albums = albums,
                                            tracks = tracks,
                                            selectedListType = selectedListType,
                                            activeEqPreset = eqPreset,
                                            currentTrackId = currentTrack?.id,
                                            isPlaying = isPlaying,
                                            shuffleMode = shuffleMode,
                                            selectedAlbumId = selectedAlbumId,
                                            onSelectListType = viewModel::selectAlbumListType,
                                            onOpenAlbum = { albumId ->
                                                viewModel.openAlbumDetail(albumId)
                                            },
                                            onCloseAlbumDetail = {
                                                viewModel.openAlbumDetail(null)
                                            },
                                            onPlayAlbum = ::startAlbum,
                                            onPlayTrack = { track -> startTrack(track, tracks) },
                                            onToggleStarTrack = viewModel::toggleStarTrack,
                                            onOpenSonicLab = { viewModel.setSonicLabSheetOpen(true) },
                                            onStartSmartShuffle = { viewModel.playYourMix().also { openPlayerIfAsked() } },
                                            onNewYourMix = { viewModel.playYourMix(fresh = true) },
                                            onOpenPlayerFromMix = {
                                                playerSheet.fromHero = true
                                                viewModel.setPlayerExpanded(true)
                                            },
                                            homeSections = customizationSettings.homeSections,
                                            soundPlays = soundPlays,
                                            onPlaySound = { viewModel.playWithSound(it); openPlayerIfAsked() },
                                            onOpenSoundProfiles = { viewModel.setSoundProfilesOpen(true) },
                                            onSetHomeSections = viewModel.settings::setHomeSections,
                                            onResetHomeSections = viewModel.settings::resetHomeSections,
                                            onPullProgressChange = { homePullProgress = it },
                                            onQuickSync = viewModel::triggerQuickSync,
                                            shelves = homeShelves,
                                            scrollToTopSignal = scrollToTopSignal,
                                            openShelf = openHomeShelf,
                                            onOpenShelf = viewModel::openHomeShelf,
                                            onPlayTrackFrom = { track, queue -> startTrack(track, queue) },
                                            availableUpdate = availableUpdate,
                                            onViewUpdate = viewModel.updates::showUpdateDetails,
                                            onLaterUpdate = viewModel.updates::dismissUpdate,
                                            updateFolded = updateBannerFolded,
                                            showDownloadsHint = showDownloadsHint,
                                            onShowDownloads = {
                                                viewModel.dismissDownloadsHint()
                                                filterSheetOpen = true
                                            },
                                            onDismissDownloadsHint = viewModel::dismissDownloadsHint,
                                            listState = homeListState,
                                            heroLaunch = heroLaunch,
                                            settings = customizationSettings,
                                            look = remember(viewModel, pendingThemeUri) { viewModel.settings.lookActions(viewModel.themeController, themeSnackbar, pendingThemeUri) { pendingThemeUri = null } },
                                            onPlayMix = { viewModel.playMix(it); openPlayerIfAsked() },
                                            onMakeAMix = { viewModel.setMixSeedOpen(true) }
                                        )
                                    }

                                    PrimaryDestination.LIBRARY -> {
                                        LibraryCollectionScreen(
                                            sourceFilters = collectionSourceFilters,
                                            serverName = activeServer.name,
                                            partialAlbums = if (libraryFilters.downloadedOnly) offlineSummary.partialAlbums else emptyMap(),
                                            albums = albums,
                                            artists = artists,
                                            tracks = tracks,
                                            playlists = playlists,
                                            genres = genres,
                                            folders = folders,
                                            activeTab = libraryFilterTab,
                                            shortcuts = libraryShortcuts,
                                            onOpenPage = ::openNavEntry,
                                            scrollToTopSignal = scrollToTopSignal,
                                            viewMode = libraryViewMode,
                                            sortOption = librarySortOption,
                                            tabDisplayPreferences = tabDisplayPreferences,
                                            fallbackArtistToAlbumArt = customizationSettings.fallbackArtistToAlbumArt,
                                            selectedAlbumId = selectedAlbumId,
                                            selectedArtistId = selectedArtistId,
                                            selectedGenreName = selectedGenreName,
                                            selectedFolderPath = selectedFolderPath,
                                            currentTrackId = currentTrack?.id,
                                            isPlaying = isPlaying,
                                            onSelectTab = viewModel::selectLibraryFilterTab,
                                            onSetViewMode = viewModel::setLibraryViewMode,
                                            onSetSortOption = viewModel::setLibrarySortOption,
                                            onToggleSortDirection = { viewModel.toggleCategorySortDirection(libraryFilterTab.name) },
                                            onSetGridColumns = { cols -> viewModel.setCategoryGridColumns(libraryFilterTab.name, cols) },
                                            onOpenAlbum = viewModel::openAlbumDetail,
                                            onOpenArtist = viewModel::openArtistDetail,
                                            onOpenGenre = viewModel::openGenreDetail,
                                            onOpenFolder = viewModel::openFolderDetail,
                                            onPlayAlbum = ::startAlbum,
                                            onPlayTrack = ::startTrack,
                                            onToggleStarTrack = viewModel::toggleStarTrack,
                                            onPlayPlaylist = ::startPlaylist,
                                            onCreatePlaylist = viewModel::createPlaylist,
                                            onDeletePlaylist = viewModel::deletePlaylist,
                                            downloadsMap = downloadsMap,
                                            onDownloadTrack = viewModel::downloadTrackForOffline,
                                            onDownloadAlbum = viewModel::downloadAlbumForOffline,
                                            onRemoveDownload = viewModel::removeOfflineDownload,
                                            onPlayTrackNext = viewModel.playback::playTrackNext,
                                            onAddTrackToQueue = viewModel.playback::addTrackToQueue
                                        )
                                    }

                                    PrimaryDestination.ARTISTS -> {
                                        val artistsKey = LibraryFilterTab.ARTISTS.name
                                        LibraryCollectionScreen(
                                            sourceFilters = collectionSourceFilters,
                                            serverName = activeServer.name,
                                            partialAlbums = if (libraryFilters.downloadedOnly) offlineSummary.partialAlbums else emptyMap(),
                                            albums = albums,
                                            artists = artists,
                                            tracks = tracks,
                                            playlists = playlists,
                                            genres = genres,
                                            folders = folders,
                                            activeTab = LibraryFilterTab.ARTISTS,
                                            scrollToTopSignal = scrollToTopSignal,
                                            artistsOnly = true,
                                            viewMode = viewModel.getTabPreference(artistsKey).viewMode,
                                            sortOption = viewModel.getTabPreference(artistsKey).sortOption,
                                            tabDisplayPreferences = tabDisplayPreferences,
                                            fallbackArtistToAlbumArt = customizationSettings.fallbackArtistToAlbumArt,
                                            selectedAlbumId = selectedAlbumId,
                                            selectedArtistId = selectedArtistId,
                                            selectedGenreName = null,
                                            selectedFolderPath = null,
                                            currentTrackId = currentTrack?.id,
                                            isPlaying = isPlaying,
                                            onSelectTab = {},
                                            onSetViewMode = { viewModel.setCategoryViewMode(artistsKey, it) },
                                            onSetSortOption = { viewModel.setCategorySortOption(artistsKey, it) },
                                            onToggleSortDirection = { viewModel.toggleCategorySortDirection(artistsKey) },
                                            onSetGridColumns = { cols -> viewModel.setCategoryGridColumns(artistsKey, cols) },
                                            onOpenAlbum = viewModel::openAlbumDetail,
                                            onOpenArtist = viewModel::openArtistDetail,
                                            onOpenGenre = viewModel::openGenreDetail,
                                            onOpenFolder = viewModel::openFolderDetail,
                                            onPlayAlbum = ::startAlbum,
                                            onPlayTrack = ::startTrack,
                                            onToggleStarTrack = viewModel::toggleStarTrack,
                                            onPlayPlaylist = ::startPlaylist,
                                            onCreatePlaylist = viewModel::createPlaylist,
                                            onDeletePlaylist = viewModel::deletePlaylist,
                                            downloadsMap = downloadsMap,
                                            onDownloadTrack = viewModel::downloadTrackForOffline,
                                            onDownloadAlbum = viewModel::downloadAlbumForOffline,
                                            onRemoveDownload = viewModel::removeOfflineDownload,
                                            onPlayTrackNext = viewModel.playback::playTrackNext,
                                            onAddTrackToQueue = viewModel.playback::addTrackToQueue
                                        )
                                    }

                                    PrimaryDestination.PLAYLISTS -> {
                                        PlaylistsCollectionScreen(
                                            sourceFilters = collectionSourceFilters,
                                            playlists = playlists,
                                            tracks = tracks,
                                            currentTrackId = currentTrack?.id,
                                            isPlaying = isPlaying,
                                            onPlayPlaylist = ::startPlaylist,
                                            onCreatePlaylist = viewModel::createPlaylist,
                                            onDeletePlaylist = viewModel::deletePlaylist,
                                            onToggleStarTrack = viewModel::toggleStarTrack,
                                            serverName = activeServer.name,
                                            isRefreshing = isRefreshingPlaylists,
                                            onRefresh = viewModel::refreshServerPlaylists.takeIf { activeServer.source == SourceType.SUBSONIC && !activeServer.isDemoServer },
                                            selectedPlaylistId = selectedPlaylistId,
                                            onOpenPlaylist = viewModel::openPlaylistDetail,
                                            viewMode = tabDisplayPreferences["PLAYLISTS"]?.viewMode ?: LibraryViewMode.LIST,
                                            onSetViewMode = { viewModel.setCategoryViewMode("PLAYLISTS", it) },
                                            scrollToTopSignal = scrollToTopSignal
                                        )
                                    }

                                    PrimaryDestination.FAVOURITES -> {
                                        FavouritesCollectionScreen(
                                            sourceFilters = collectionSourceFilters,
                                            tracks = tracks,
                                            albums = albums,
                                            activeFilter = favouritesFilterTab,
                                            currentTrackId = currentTrack?.id,
                                            isPlaying = isPlaying,
                                            selectedAlbumId = selectedAlbumId,
                                            onSelectFilter = viewModel::selectFavouritesFilterTab,
                                            onPlayTrack = { trk, ctx -> startTrack(trk, ctx) },
                                            onToggleStarTrack = viewModel::toggleStarTrack,
                                            onOpenAlbum = { albumId ->
                                                viewModel.openAlbumDetail(albumId)
                                            },
                                            onCloseAlbumDetail = {
                                                viewModel.openAlbumDetail(null)
                                            },
                                            onPlayAlbum = ::startAlbum,
                                            onSmartShuffleTracks = { favTracks ->
                                                viewModel.playback.startSmartShuffleSession(favTracks)
                                            },
                                            viewMode = tabDisplayPreferences["FAVOURITES"]?.viewMode ?: LibraryViewMode.LIST,
                                            onSetViewMode = { viewModel.setCategoryViewMode("FAVOURITES", it) },
                                            sortPreference = tabDisplayPreferences["FAVOURITES"] ?: viewModel.getTabPreference("FAVOURITES"),
                                            onSetSortOption = { viewModel.setCategorySortOption("FAVOURITES", it) },
                                            onToggleSortDirection = { viewModel.toggleCategorySortDirection("FAVOURITES") },
                                            scrollToTopSignal = scrollToTopSignal
                                        )
                                    }

                                    PrimaryDestination.SETTINGS -> {
                                        SettingsCustomizationScreen(
                                            openSection = settingsSection,
                                            onOpenSection = { settingsSection = it },
                                            settings = customizationSettings,
                                            speedPitchState = speedPitchState,
                                            reverbState = reverbState,
                                            sleepTimerState = sleepTimerState,
                                            activeEqPreset = eqPreset,
                                            lastBackupMs = lastBackupMs,
                                            onWriteBackup = viewModel::writeBackup,
                                            onReadBackup = viewModel::readBackup,
                                            listenBrainz = listenBrainz,
                                            savedSounds = savedSounds,
                                            onSetAutoApplySoundProfiles = viewModel.settings::setAutoApplySoundProfiles,
                                            onSetKeepSoundHistory = viewModel.settings::setKeepSoundHistory,
                                            onPlaySavedSound = { viewModel.playSavedSound(it); openPlayerIfAsked() },
                                            onForgetSavedSound = { viewModel.forgetSoundProfile(it.profile) },
                                            onOpenSoundProfiles = { viewModel.setSoundProfilesOpen(true) },
                                            castSupported = viewModel.cast.supported,
                                            onSetCastEnabled = viewModel::setCastEnabled,
                                            onListenBrainzSignIn = viewModel.listenBrainz::signIn,
                                            onListenBrainzSignOut = viewModel.listenBrainz::signOut,
                                            onSetListenBrainzEnabled = viewModel.listenBrainz::setEnabled,
                                            servers = servers,
                                            activeServer = activeServer,
                                            pingDiagnostic = pingDiagnostic,
                                            isSyncing = isSyncing,
                                            onSetAppIconVariant = viewModel::setAppIconVariant,
                                            onOpenAppIconSettings = { viewModel.setAppIconSettingsOpen(true) },
                                            onSetDockStyle = viewModel.settings::setDockStyle,
                                            onSetHideMiniPlayerOnScroll = viewModel.settings::setHideMiniPlayerOnScroll,
                                            onSetThemeMode = viewModel::setThemeMode,
                                            onSetCornerStylePreset = viewModel.settings::setCornerStylePreset,
                                            onSetPlayerBackgroundStyle = viewModel.settings::setPlayerBackgroundStyle,
                                            onSetHeaderFont = viewModel.settings::setHeaderFont,
                                            onSetBodyFont = viewModel.settings::setBodyFont,
                                            onSetAppColorSource = viewModel.settings::setAppColorSource,
                                            onSetHomeSections = viewModel.settings::setHomeSections,
                                            onResetHomeSections = viewModel.settings::resetHomeSections,
                                            onSetAnimatedSquiggly = viewModel.settings::setAnimatedSquigglyWave,
                                            onSetHapticFeedback = viewModel.settings::setHapticFeedbackEnabled,
                                            look = remember(viewModel, pendingThemeUri) { viewModel.settings.lookActions(viewModel.themeController, themeSnackbar, pendingThemeUri) { pendingThemeUri = null } },
                                            shelves = homeShelves,
                                            onSetHighRefreshRate120Hz = viewModel::setHighRefreshRate120Hz,
                                            shuffleMode = shuffleMode,
                                            onSetShuffleMode = viewModel.playback::setShuffleMode,
                                            onSetSmartShuffleProfile = viewModel::setSmartShuffleProfile,
                                            onSelectReverbPreset = viewModel.sound::selectReverbPreset,
                                            onSetCrossfadeSeconds = viewModel.settings::setCrossfadeSeconds,
                                            onSetGapless = viewModel.settings::setGaplessPlayback,
                                            onSetAutoplay = viewModel.settings::setAutoplaySimilar,
                                            onSetFindLyricsOnline = viewModel.settings::setFindLyricsOnline,
                                            onSetIndexServerLyrics = viewModel::setIndexServerLyrics,
                                            motionCacheBytes = motionCacheBytes,
                                            motionLibraryRun = motionLibraryRun,
                                            onSetMotionArtwork = viewModel::setMotionArtwork,
                                            onClearMotionArtwork = viewModel::clearMotionArtwork,
                                            onLookForMotionArtwork = viewModel::lookForMotionArtworkNow,
                                            onSetDolbyPassthrough = viewModel.settings::setDolbyPassthrough,
                                            onSetSongAnalysis = viewModel::setSongAnalysis,
                                            songAnalysisStatus = "${songFeatures.size} of ${downloadsMap.values.count { it.isCompleted } + allServerTracks.count { it.isOnDevice }} songs on this $deviceWord analysed",
                                            onSetReplayGain = viewModel.settings::setReplayGainMode,
                                            onSetAutoScrobble = viewModel.settings::setAutoScrobble,
                                            onSetPauseOnHeadphoneDisconnect = viewModel::setPauseOnHeadphoneDisconnect,
                                            onSetFallbackArtistToAlbumArt = viewModel.settings::setFallbackArtistToAlbumArt,
                                            onSetStreamQuality = viewModel::setStreamQuality,
                                            onSetDownloadSpeedLimit = viewModel::setDownloadSpeedLimit,
                                            onSetReadAheadBuffer = viewModel.settings::setReadAheadBuffer,
                                            onSetWidgetLayoutMode = viewModel::setWidgetLayoutMode,
                                            onSetWidgetThemeMode = viewModel::setWidgetThemeMode,
                                            onSetWidgetShowArtwork = viewModel.settings::setWidgetShowArtwork,
                                            onSetWidgetShowFavoriteButton = viewModel.settings::setWidgetShowFavoriteButton,
                                            onSetWidgetShowLyrics = viewModel.settings::setWidgetShowLyrics,
                                            onSetCheckForUpdates = viewModel::setCheckForUpdates,
                                            availableUpdate = availableUpdate,
                                            updateCheckStatus = updateCheckStatus,
                                            onCheckForUpdatesNow = viewModel.updates::checkForUpdatesNow,
                                            onShowWhatsNew = viewModel.updates::showWhatsNew,
                                            onSetUpdateNotifications = viewModel.updates::setUpdateNotifications,
                                            onSetUpdatePrereleases = viewModel.updates::setUpdatePrereleases,
                                            previousVersion = previousVersion,
                                            onGoBackVersion = viewModel.updates::openRollback.takeIf { viewModel.updates.canGoBack },
                                            onAllVersions = { runCatching { uriHandler.openUri(ALL_VERSIONS_URL) } },
                                            onViewUpdate = viewModel.updates::showUpdateDetails,
                                            onRestoreDefaults = viewModel::restoreDefaultCustomizationSettings,
                                            onOpenSonicLab = { viewModel.setSonicLabSheetOpen(true) },
                                            onOpenSpeedPitchSheet = { viewModel.setSpeedPitchSheetOpen(true) },
                                            onOpenSleepTimerSheet = { viewModel.setSleepTimerSheetOpen(true) },
                                            onStartSleepTimerMinutes = { mins -> viewModel.playback.startSleepTimerDuration(mins) },
                                            onStartSleepTimerEndOfTrack = viewModel.playback::startSleepTimerEndOfTrack,
                                            onCancelSleepTimer = viewModel.playback::cancelSleepTimer,
                                            onSelectEqPreset = viewModel.sound::selectEqualizerPreset,
                                            offlineStorageSummary = offlineStorageSummary,
                                            songsAhead = songsAhead,
                                            coversSaved = coversSaved,
                                            onClearOfflineDownloads = viewModel::clearAllOfflineDownloads,
                                            onManageDownloads = { showDownloads = true },
                                            onClearTempAudioCache = viewModel::clearTemporaryAudioCache,
                                            onBack = { viewModel.selectDestination(PrimaryDestination.HOME) },
                                            onActivateServer = viewModel::activateExistingServer,
                                            onTestAndSaveServer = viewModel::testAndSaveServer,
                                            musicFolders = MusicFolders(
                                                folders = localFolders,
                                                scan = folderScan,
                                                rescanOnLaunch = customizationSettings.rescanFoldersOnLaunch,
                                                onAdd = viewModel.musicFolders::addMusicFolder,
                                                onRemove = viewModel.musicFolders::removeMusicFolder,
                                                onRescan = viewModel.musicFolders::rescanMusicFolder,
                                                onRescanAll = viewModel.musicFolders::rescanAllMusicFolders,
                                                onCancelScan = viewModel.musicFolders::cancelFolderScan,
                                                onSetRescanOnLaunch = viewModel::setRescanFoldersOnLaunch,
                                                backgroundScanHours = customizationSettings.librarySyncHours,
                                                onSetBackgroundScanHours = viewModel::setLibrarySyncHours
                                            )
                                        )
                                    }
                                }
                            }
                                }
                                }
                            }

                            if (navBeside && miniTrack != null) {
                                // It ends above Android's own bar; a tablet's taskbar used to cover it.
                                Box(if (tabletDevice) Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)) else Modifier) {
                                PlaybackPosition(viewModel) { positionMs, durationMs ->
                                    FloatingExpressiveMiniPlayer(
                                        track = miniTrack,
                                        isPlaying = isPlaying,
                                        isBuffering = isBuffering,
                                        positionMs = positionMs,
                                        durationMs = durationMs,
                                        onTogglePlay = viewModel.playback::togglePlayPause,
                                        onSkipNext = viewModel.playback::skipNext,
                                        onExpand = { viewModel.setPlayerExpanded(true) },
                                        sheet = playerSheet
                                    )
                                }
                                }
                            }
                        }
                        if (pageOptions.nav.railOnRight) rail() else sidePanel()
                    }
                }

                // Pull-to-sync indicator, dropping in just under the top bar
                PullSyncIndicator(
                    pullProgress = homePullProgress,
                    // Once syncing, progress lives in the banner; floating here it covered the banner.
                    isSyncing = false,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(top = 84.dp)
                )

                // The Your Mix zoom again, above the app bars: Home's button is clipped to its list,
                // which left the bars (and, once they moved, the shelf behind the dock) showing at
                // the end. Same centre, curve and progress, so it is the same circle, swallowing the
                // top bar, dock and rail as it reaches them. Drawn from 0.25, when the play arrow
                // inside the button has faded and the two are indistinguishable.
                val heroZoomColor = MaterialTheme.colorScheme.primaryContainer
                var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned { overlayOrigin = it.positionInRoot() }
                ) {
                    val t = heroLaunch.progress
                    val centre = heroLaunch.centre
                    if (t < 0.25f || centre.isUnspecified) return@Canvas
                    drawCircle(
                        color = heroZoomColor,
                        radius = HeroButtonRadius.toPx() * heroZoom(t, heroLaunch.maxZoom),
                        center = centre - overlayOrigin
                    )
                }

                // The full player, grown out of the mini player (or the Your Mix zoom) as far as
                // [playerSheet] says.
                if (playerShown) Box(Modifier.fillMaxSize().then(playerSheet.containerModifier())) {
                    val activeTrack = currentTrack
                    // Its colours follow each new cover with a fade; the rest of the app switches at once.
                    // In the light theme the player follows its cover: on a dark one it
                    // turns dark, so the title sits on the cover's own colour, not on white.
                    val lightApp = MaterialTheme.colorScheme.surface.luminance() > 0.5f
                    val coverIsDark = (artworkPalette.swatches.firstOrNull() ?: artworkPalette.seed).luminance() < 0.4f
                    val playerScheme = if (lightApp && coverIsDark) rememberSeededScheme(
                        artworkPalette.seedHex, isDark = true, isAmoled = false,
                        customizationSettings.paletteStyle, customizationSettings.contrast
                    ) else songScheme
                    if (activeTrack != null) MaterialTheme(colorScheme = playerScheme) { FadingColors {
                        PlaybackPosition(viewModel) { positionMs, durationMs ->
                            NowPlayingStudioOverlay(
                                sheet = playerSheet,
                                audioQuality = audioQuality.takeIf { customizationSettings.showTechnicalFormatBadge },
                                spatialAudio = viewModel::spatialAudioActive,
                                dolbyDecoders = viewModel.dolbyDecoders,
                                track = activeTrack,
                                isPlaying = isPlaying,
                                isBuffering = isBuffering,
                                positionMs = positionMs,
                                audiblePositionMs = viewModel::audiblePositionMs,
                                durationMs = durationMs,
                                speedPitchState = speedPitchState,
                                reverbState = reverbState,
                                sleepTimerState = sleepTimerState,
                                shuffleEnabled = shuffleEnabled,
                                shuffleMode = shuffleMode,
                                smartShuffleProfile = customizationSettings.smartShuffleProfile,
                                repeatMode = repeatMode,
                                animatedWaveEnabled = customizationSettings.animatedSquigglyWave,
                                showRemainingTime = customizationSettings.showRemainingTime,
                                showPlayerStarButton = customizationSettings.showPlayerStarButton,
                                backgroundAnimationStyle = customizationSettings.playerBackgroundStyle,
                                activeTab = nowPlayingTab,
                                lyrics = currentLyrics,
                                lyricsResult = currentLyricsResult,
                                lyricsSource = lyricsSource,
                                lyricsSearch = lyricsSearch,
                                onSearchLyrics = viewModel.lyrics::searchLyrics,
                                onChooseLyrics = viewModel.lyrics::chooseLyrics,
                                onUseServerLyrics = viewModel.lyrics::useServerLyrics,
                                onRestoreLyrics = viewModel.lyrics::restorePreviousLyrics,
                                download = if (!activeTrack.canDownload) null else remember(activeTrack.id, downloadsMap[activeTrack.id]) {
                                    PlayerDownload(
                                        state = downloadsMap[activeTrack.id],
                                        onDownload = { viewModel.downloadTrackForOffline(activeTrack) },
                                        onCancel = { viewModel.cancelOfflineDownload(activeTrack.id) },
                                        onResume = { viewModel.resumeOfflineDownloads(listOf(activeTrack.id)) },
                                        onRemove = { viewModel.removeOfflineDownload(activeTrack.id) }
                                    )
                                },
                                queue = playbackQueue,
                                eqPreset = eqPreset,
                                onCollapse = { viewModel.setPlayerExpanded(false) },
                                onSelectTab = viewModel::selectNowPlayingTab,
                                onTogglePlay = viewModel.playback::togglePlayPause,
                                onSkipPrevious = viewModel.playback::skipPrevious,
                                onSwipePrevious = { viewModel.playback.skipPrevious(restartIfPlayed = false) },
                                onSkipNext = viewModel.playback::skipNext,
                                onSeek = viewModel::seekTo,
                                onToggleShuffle = viewModel.playback::toggleShuffle,
                                onCycleRepeat = { viewModel.playback.cycleRepeatMode() },
                                onToggleStar = { viewModel.toggleStarTrack(activeTrack) },
                                onOpenSpeedPitchSheet = { viewModel.setSpeedPitchSheetOpen(true) },
                                onResetSpeedPitch = viewModel::resetSoundByHand,
                                showSpeedResetHint = showSpeedResetHint,
                                onSpeedResetHintShown = viewModel.sound::markSpeedResetHintShown,
                                onOpenSleepTimerSheet = { viewModel.setSleepTimerSheetOpen(true) },
                                readAudioLevels = viewModel::readAudioLevels,
                                onWantAudioLevels = viewModel::setAudioLevelsWanted,
                                onShareSong = { viewModel.setShareSongOpen(true) },
                                castSupported = viewModel.cast.supported,
                                castOn = customizationSettings.castEnabled,
                                castState = castState,
                                soundOffer = soundOffer,
                                soundGlide = soundGlide,
                                onApplySoundOffer = viewModel.soundProfiles::applyOffer,
                                onDismissSoundOffer = viewModel.soundProfiles::dismissOffer,
                                onOpenArtist = { viewModel.openArtistFromTrack(activeTrack) },
                                onOpenSonicLab = { viewModel.setSonicLabSheetOpen(true) },
                                onPlayQueueTrack = { viewModel.playback.playFromQueue(it) },
                                onRemoveQueueTrack = viewModel.playback::removeTrackFromQueue,
                                onMoveQueueTrack = viewModel.playback::moveQueueTrack,
                                liveSound = liveRecipeSound,
                                loopUi = loopUi,
                                onSoundChange = viewModel.sound::updateLiveSound,
                                onShortcutReset = viewModel.sound::resetShortcut,
                                onResetAllSound = viewModel::resetAllSound,
                                onPlayPress = { viewModel.loops.press() },
                                onLoopFire = { viewModel.loops.fire() },
                                onLoopLength = viewModel.loops::setLength,
                                onLoopRepeats = viewModel.loops::setRepeats,
                                onLoopRemember = viewModel.loops::setRemember,
                                onLoopStop = viewModel.loops::stop,
                                onLoopMove = viewModel.loops::moveTo,
                                onLoopHere = { viewModel.loops.loopHere() },
                                loadWaveform = viewModel::currentSongWaveform,
                                onAllSounds = { sonicLabAtEffects = true; viewModel.setSonicLabSheetOpen(true) }
                            )
                        }
                    } }
                }

                // Speed, Dynamic Pitch & Live Studio Reverb Modal Sheet
                AnimatedVisibility(
                    visible = isSpeedPitchOpen,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    SpeedPitchStudioModal(
                        state = speedPitchState,
                        reverbState = reverbState,
                        tempo = currentTempo,
                        pendingSave = pendingSoundSave,
                        saveTrackTitle = currentTrack?.title.orEmpty(),
                        saveAlbumTitle = currentTrack?.album.orEmpty(),
                        onSaveSoundForTrack = { viewModel.saveSoundProfile(SoundProfileScope.TRACK) },
                        onSaveSoundForAlbum = { viewModel.saveSoundProfile(SoundProfileScope.ALBUM) },
                        onDismissSoundSave = viewModel.sound::dismissPendingSave,
                        onSetSpeed = viewModel.sound::setPlaybackSpeed,
                        onSetPitchMode = viewModel.sound::setPitchCorrectionMode,
                        onSetIndependentSemitones = viewModel.sound::setIndependentSemitones,
                        onSetIndependentPitchRatio = viewModel.sound::setIndependentPitchRatio,
                        onSetReverbEnabled = viewModel.sound::setReverbEnabled,
                        onSelectReverbPreset = viewModel.sound::selectReverbPreset,
                        onSetReverbWetDryMix = viewModel.sound::setReverbWetDryMix,
                        onSetReverbRoomSize = viewModel.sound::setReverbRoomSize,
                        onSetReverbDecay = viewModel.sound::setReverbDecay,
                        onSetReverbDamping = viewModel.sound::setReverbDamping,
                        onResetReverb = viewModel.sound::resetReverbToDry,
                        onReset = viewModel::resetSoundByHand,
                        onClose = { viewModel.setSpeedPitchSheetOpen(false) }
                    )
                }

                // Sleep Timer Modal Sheet (Accessible via Now Playing screen)
                AnimatedVisibility(
                    visible = isSleepTimerOpen,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    SleepTimerModal(
                        state = sleepTimerState,
                        currentTrackTitle = currentTrack?.title ?: "Current Track",
                        onStartDuration = viewModel.playback::startSleepTimerDuration,
                        onStartEndOfTrack = viewModel.playback::startSleepTimerEndOfTrack,
                        onAddFiveMinutes = { viewModel.playback.addSleepTimerMinutes(5) },
                        onUpdateOptions = viewModel.playback::updateSleepTimerOptions,
                        onCancel = viewModel.playback::cancelSleepTimer,
                        onClose = { viewModel.setSleepTimerSheetOpen(false) }
                    )
                }

                // Equalizer & Bitrate-Performance Modal Sheet
                AnimatedVisibility(
                    visible = isSonicLabOpen,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    val onMobileData = remember { viewModel.onMobileData() }
                    SonicLabModalOverlay(
                        startAtEffects = sonicLabAtEffects,
                        liveSound = liveRecipeSound,
                        tempoBpm = currentTrack?.bpm?.takeIf { it > 0 }?.toFloat(),
                        effectsAvailable = localEffectsSupported && !castState.connected,
                        onUpdateLiveSound = viewModel.sound::updateLiveSound,
                        moodMixes = homeShelves.mixes.filter { it.key.startsWith("mood:") },
                        songAnalysisOn = customizationSettings.songAnalysis,
                        activePreset = eqPreset,
                        customBandsDb = customEqBands,
                        bassDb = eqBassDb,
                        trebleDb = eqTrebleDb,
                        onUpdateBass = viewModel.sound::updateBassDb,
                        onUpdateTreble = viewModel.sound::updateTrebleDb,
                        streamQuality = customizationSettings.streamQuality(onMobileData),
                        onMobileData = onMobileData,
                        onSetStreamQuality = { viewModel.setStreamQuality(onMobileData, it) },
                        onSelectPreset = viewModel.sound::selectEqualizerPreset,
                        onUpdateBand = viewModel.sound::updateCustomEqBand,
                        savedEqCurves = savedEqCurves,
                        onSaveEqCurve = viewModel.sound::saveEqCurve,
                        onApplyEqCurve = viewModel.sound::applyEqCurve,
                        onDeleteEqCurve = viewModel.sound::deleteEqCurve,
                        crossfeed = customizationSettings.crossfeed,
                        onSetCrossfeed = viewModel::setCrossfeed,
                        vinylMode = customizationSettings.vinylMode,
                        onSetVinylMode = viewModel::setVinylMode,
                        onPlayMix = { viewModel.playMix(it); openPlayerIfAsked() },
                        onEnableSongAnalysis = { viewModel.setSongAnalysis(true) },
                        onClose = { viewModel.setSonicLabSheetOpen(false) }
                    )
                }

                // Sound Profiles: saved sounds, and the plays that changed one.
                AnimatedVisibility(
                    visible = soundProfilesOpen,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    SoundProfilesSheet(
                        saved = savedSounds,
                        plays = soundPlaysAll,
                        autoApply = customizationSettings.autoApplySoundProfiles,
                        keepHistory = customizationSettings.keepSoundHistory,
                        onSetAutoApply = viewModel.settings::setAutoApplySoundProfiles,
                        onSetKeepHistory = viewModel.settings::setKeepSoundHistory,
                        onPlaySaved = { viewModel.playSavedSound(it); openPlayerIfAsked() },
                        onForget = { viewModel.forgetSoundProfile(it.profile) },
                        onPlaySound = { viewModel.playWithSound(it); openPlayerIfAsked() },
                        onClearHistory = viewModel::clearSoundHistory,
                        onOpenListeningStats = { viewModel.setListeningStatsOpen(true) },
                        onClose = { viewModel.setSoundProfilesOpen(false) }
                    )
                }

                // A mix made to order.
                AnimatedVisibility(
                    visible = mixSeedOpen,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    MixSeedSheet(
                        decades = libraryDecades,
                        genres = libraryGenres.take(14).map { it.name },
                        energyUnavailable = !customizationSettings.songAnalysis,
                        onPlay = { viewModel.playMixSeed(it); openPlayerIfAsked() },
                        onEnableSongAnalysis = { viewModel.setSongAnalysis(true) },
                        onClose = { viewModel.setMixSeedOpen(false) }
                    )
                }

                // A picture of what is playing, in the song's own colours.
                val sharing = currentTrack
                AnimatedVisibility(
                    visible = shareSongOpen && sharing != null,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    if (sharing != null) ShareSongSheet(
                        track = sharing,
                        palette = artworkPalette,
                        lyricLine = remember(sharing?.id, shareSongOpen) { viewModel.currentLyricLine() },
                        onClose = { viewModel.setShareSongOpen(false) },
                        onFailed = { viewModel.showBanner(it) }
                    )
                }

                // Your listening: worked out here, sent nowhere.
                AnimatedVisibility(
                    visible = listeningStatsOpen,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    ListeningStatsSheet(
                        stats = listeningStats,
                        totals = libraryTotals,
                        window = statsWindow,
                        countingSince = countingSince,
                        onSelectWindow = viewModel::setStatsWindow,
                        onClose = { viewModel.setListeningStatsOpen(false) }
                    )
                }

                when (val target = held) {
                    null -> Unit
                    is HoldTarget.Song -> TrackOptionsSheet(
                        tracks = listOf(target.track),
                        downloads = downloadsMap,
                        onSelect = null,
                        onDismiss = { held = null }
                    )
                    else -> CollectionOptionsSheet(target, downloadsMap, onDismiss = { held = null })
                }

                if (selectionSheetOpen && trackSelection.active) {
                    TrackOptionsSheet(
                        tracks = trackSelection.tracks,
                        downloads = downloadsMap,
                        onSelect = null,
                        onDismiss = {
                            selectionSheetOpen = false
                            trackSelection.clear()
                        }
                    )
                }

                if (filterSheetOpen) {
                    LibraryFilterSheet(
                        filters = libraryFilters,
                        sources = librarySources,
                        offline = offlineSummary,
                        serverName = activeServer.name,
                        trackCount = allServerTracks.size,
                        isSyncing = isSyncing,
                        onChange = viewModel::setLibraryFilters,
                        onSync = { viewModel.triggerQuickSync() },
                        onSwitchServer = {
                            filterSheetOpen = false
                            viewModel.setUserServerSheetOpen(true)
                        },
                        onOpenDownloads = {
                            filterSheetOpen = false
                            showDownloads = true
                        },
                        onDismiss = { filterSheetOpen = false }
                    )
                }

                // Server information & sync modal (from the filter sheet's "Switch server")
                AnimatedVisibility(
                    visible = isUserServerOpen,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                    ) + fadeOut()
                ) {
                    UserServerInfoModal(
                        activeServer = activeServer,
                        streamProfile = customizationSettings.streamQuality(viewModel.onMobileData()).badge,
                        servers = servers,
                        pingDiagnostic = pingDiagnostic,
                        isSyncing = isSyncing,
                        songsAhead = songsAhead,
                        coversSaved = coversSaved,
                        onQuickSync = {
                            viewModel.triggerQuickSync()
                        },
                        onActivateServer = viewModel::activateExistingServer,
                        onOpenOnboarding = {
                            viewModel.setUserServerSheetOpen(false)
                            viewModel.setShowServerOnboarding(true)
                        },
                        onOpenSettings = {
                            viewModel.setUserServerSheetOpen(false)
                            viewModel.selectDestination(PrimaryDestination.SETTINGS)
                        },
                        onClose = { viewModel.setUserServerSheetOpen(false) }
                    )
                }

                // Full-screen App Icon Settings & Preview Gallery Overlay
                AnimatedVisibility(
                    visible = isAppIconSettingsOpen,
                    enter = slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                    ) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut()
                ) {
                    AppIconSettingsScreen(
                        selectedVariant = customizationSettings.appIconVariant,
                        onSelectVariant = viewModel::setAppIconVariant,
                        iconFollowsTheme = customizationSettings.iconFollowsTheme,
                        onSetIconFollowsTheme = viewModel::setIconFollowsTheme,
                        onClose = { viewModel.setAppIconSettingsOpen(false) }
                    )
                }

                // First launch after a major/minor update (1.1, 2.0): what changed.
                // A release with pages (2.2) gets them full screen; any other gets the dialog.
                // Left unseen when skipped for a notification or file, so it waits for the next open.
                whatsNew?.takeIf { !showServerOnboarding && (!straightToDestination || whatsNewAsked) && !introPlaying }?.let { notes ->
                    val pages = notes.pages
                    val youTubeSignIn by viewModel.youTubeSignIn.collectAsStateWithLifecycle()
                    if (pages != null) ReleaseIntro(
                        notes.version, pages, onDone = viewModel.updates::dismissWhatsNew,
                        youTube = youTubeSignIn, onYouTubeSignIn = viewModel::signInToYouTubeMusic
                    )
                    else WhatsNewDialog(notes, onDismiss = viewModel.updates::dismissWhatsNew)
                }

                // Once the library has mixes, and after setup and any "What's new".
                val homeIntroSeen by viewModel.homeIntroSeen.collectAsStateWithLifecycle()
                val introsClear = !showServerOnboarding && whatsNew == null && !isPlayerExpanded && !introPlaying
                if (!homeIntroSeen && introsClear && homeShelves.mixes.isNotEmpty()) {
                    HomeIntro(
                        mixes = homeShelves.mixes,
                        autoplay = customizationSettings.autoplaySimilar,
                        onAutoplayChange = viewModel.settings::setAutoplaySimilar,
                        songAnalysis = customizationSettings.songAnalysis,
                        onSongAnalysisChange = viewModel::setSongAnalysis,
                        onDone = viewModel::dismissHomeIntro
                    )
                }

                // Lyric search, once there is a library to search: never stacked on another intro.
                val lyricIntroSeen by viewModel.lyricIntroSeen.collectAsStateWithLifecycle()
                if (!lyricIntroSeen && homeIntroSeen && introsClear && allTracks.isNotEmpty()) {
                    LyricsSearchIntro(
                        indexServerLyrics = customizationSettings.indexServerLyrics,
                        onIndexServerLyricsChange = viewModel::setIndexServerLyrics,
                        onDone = viewModel::dismissLyricIntro
                    )
                }

                if (showDownloads) {
                    DownloadsSheet(
                        downloads = downloadsMap.values,
                        order = downloadComparator,
                        trackFor = tracksById::get,
                        onCancel = viewModel::cancelOfflineDownloads,
                        onPause = viewModel::pauseOfflineDownloads,
                        onResume = viewModel::resumeOfflineDownloads,
                        onRetry = viewModel::retryOfflineDownloads,
                        onRemove = viewModel::removeOfflineDownloads,
                        onOpenTrack = { trackId ->
                            showDownloads = false
                            downloadsSeenAt = System.currentTimeMillis()
                            viewModel.openAndPlayDownloadedTrack(trackId)
                        },
                        onDismiss = {
                            showDownloads = false
                            downloadsSeenAt = System.currentTimeMillis()
                        }
                    )
                }

                availableUpdate?.takeIf { updateDetailsOpen }?.let { update ->
                    UpdateDetailsSheet(
                        update,
                        installedVersion = BuildConfig.VERSION_NAME,
                        source = viewModel.updates.installSource,
                        install = updateInstall,
                        onUpdate = viewModel.updates::startUpdate,
                        onAllowInstalls = { runCatching { context.startActivity(AppUpdateInstaller.allowInstallsIntent(context)) } },
                        onInstall = { apk -> runCatching { context.startActivity(AppUpdateInstaller.installIntent(context, apk)) } },
                        onCancel = viewModel.updates::cancelUpdate,
                        onOpenLink = { url -> runCatching { uriHandler.openUri(url) } },
                        onDismiss = viewModel.updates::closeUpdateDetails
                    )
                }
                rollback?.let { state ->
                    RollbackDialog(
                        state,
                        onStart = viewModel.updates::startRollback,
                        onRemove = { runCatching { context.startActivity(AppUpdateInstaller.uninstallIntent(context)) } },
                        onClose = viewModel.updates::closeRollback
                    )
                }
                // Downloaded and allowed: open Android's installer, which asks to confirm.
                LaunchedEffect(updateInstall) {
                    (updateInstall as? UpdateInstallState.Ready)?.let { ready ->
                        runCatching { context.startActivity(AppUpdateInstaller.installIntent(context, ready.apk)) }
                    }
                }
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    viewModel.updates.resumeUpdateInstall()
                    viewModel.updates.refreshUpdateInfo() // each time the app comes to the front
                }

                // Application Introduction / Server Details Onboarding Modal
                // Leaving onboarding zooms in: the screen grows towards you and fades while Home
                // scales up into place behind it.
                AnimatedVisibility(
                    visible = showServerOnboarding,
                    enter = fadeIn() + scaleIn(initialScale = 0.96f),
                    exit = fadeOut(tween(520, easing = FastOutSlowInEasing)) +
                        scaleOut(targetScale = 1.18f, animationSpec = tween(620, easing = FastOutSlowInEasing))
                ) {
                    ServerOnboardingIntroModal(
                        activeServer = activeServer,
                        onConnectServer = { name, url, user, pass, tokenAuth, type ->
                            viewModel.connectServerDuringOnboarding(
                                name = name,
                                baseUrl = url,
                                username = user,
                                passwordOrToken = pass,
                                useTokenAuth = tokenAuth,
                                sourceType = type
                            )
                        },
                        onContinueWithDemo = {
                            viewModel.completeServerOnboarding()
                        },
                        syncState = onboardingSync
                    )
                }

                if (showBatteryPrompt) BackgroundPlaybackPrompt(onDismiss = { showBatteryPrompt = false })

                // Process-Once Animated Launch Introduction Overlay (Distinct from Server Onboarding)
                val reducedMotion = LocalReducedMotion.current
                remember { OndaluneLaunchIntroTracker.shouldPlayIntroOnColdStart(reducedMotion) }
                // Ends early, too, when a notification is tapped while it plays.
                val showLaunchIntro by OndaluneLaunchIntroTracker.playing.collectAsStateWithLifecycle()
                // A crash last time: asked once the intro is out of the way.
                val shellContext = androidx.compose.ui.platform.LocalContext.current
                var pendingCrash by remember {
                    mutableStateOf(io.github.roggzuay.ondalune.data.diagnostics.Diagnostics.pendingCrash(shellContext) != null)
                }
                var crashReportOpen by remember { mutableStateOf(false) }
                // After the launch intro and any release pages, never on top of them.
                if (pendingCrash && !showLaunchIntro && whatsNew == null && !straightToDestination) {
                    io.github.roggzuay.ondalune.ui.components.CrashReportPrompt(
                        onReport = { pendingCrash = false; crashReportOpen = true },
                        onDismiss = {
                            pendingCrash = false
                            io.github.roggzuay.ondalune.data.diagnostics.Diagnostics.dismissCrash(shellContext)
                        }
                    )
                }
                if (crashReportOpen) io.github.roggzuay.ondalune.ui.components.ReportProblemSheet(
                    onDismiss = { crashReportOpen = false },
                    afterCrash = true
                )
                if (showLaunchIntro) {
                    OndaluneAnimatedLaunchIntroOverlay(onFinished = OndaluneLaunchIntroTracker::markCompleted)
                }
            }
        }
        }
    }
}

/** One launch ring, in the icon's 108-unit viewport: radius, stroke width and opacity. */
internal data class LaunchRing(val radius: Float, val stroke: Float, val alpha: Float)

/**
 * Ring [index] (0 inner, 1 outer) at progress [t]. At 0 it is exactly the icon's groove, so the
 * first moving frame lines up with the still splash; it then travels [travel] units outward,
 * brightens a little and fades to nothing at 1.
 */
internal fun launchRing(index: Int, t: Float, travel: Float): LaunchRing {
    val p = t.coerceIn(0f, 1f)
    val start = if (index == 0) LauncherIconGeometry.INNER_GROOVE_RADIUS else LauncherIconGeometry.OUTER_GROOVE_RADIUS
    val swell = 1f + 1.5f * kotlin.math.sin(Math.PI.toFloat() * p)
    return LaunchRing(
        radius = start + travel * p,
        stroke = LauncherIconGeometry.GROOVE_STROKE,
        alpha = LauncherIconGeometry.GROOVE_ALPHA * swell * (1f - p)
    )
}

/**
 * Android 12+'s splash icon view is 160dp and shows the adaptive icon's visible middle: 72 of
 * its 108 units. The splash centres it in the window.
 */
private val SplashIconViewSize = 160.dp
private const val SPLASH_ICON_VIEW_UNITS = 72f

/**
 * How long the intro waits for word of a splash. None by then means there isn't one (some
 * launchers, test runners), and the intro steps aside at once instead of holding the app back.
 */
private const val SPLASH_CALLBACK_WAIT_MS = 900L

/** A splash that has started to leave is gone well within this; past it the intro plays anyway. */
private const val SPLASH_EXIT_WAIT_MS = 1_500L

/**
 * The intro's timeline, about 2 s. The name arrives while the rings travel outward, then
 * the waves return and the logo recedes as Home arrives.
 */
internal const val INTRO_RINGS_MS = 1_200
internal const val INTRO_WORD_DELAY_MS = 360L
internal const val INTRO_WORD_MS = 520
internal const val INTRO_HOLD_MS = 80L
internal const val INTRO_EXIT_MS = 680

/** Rings ease out like something set down rather than thrown. */
private val IntroRingEasing = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Longest the still splash picture waits for the app to draw at an even pace. */
private const val INTRO_STEADY_WAIT_MS = 450L

/** Slower than this between frames is a stutter (60 Hz is 16.7 ms; this allows half a frame over). */
private const val INTRO_STEADY_FRAME_NS = 25_000_000L

/**
 * Suspends until [count] frames in a row arrive no further apart than [INTRO_STEADY_FRAME_NS],
 * [frameTime] giving each frame's time.
 */
internal suspend fun awaitSteadyFrames(count: Int = 4, frameTime: suspend () -> Long) {
    var last = frameTime()
    var steady = 0
    while (steady < count) {
        val now = frameTime()
        steady = if (now - last <= INTRO_STEADY_FRAME_NS) steady + 1 else 0
        last = now
    }
}

/**
 * Launch intro, once per cold start from the app icon (~2 s). Its first frame is the splash:
 * the Lunar O and its two grooves at the same centre and scale on the same colour. The grooves
 * expand as the wordmark arrives, then return into the receding logo as Home settles into place.
 */
@Composable
fun OndaluneAnimatedLaunchIntroOverlay(onFinished: () -> Unit) {
    var completed by remember { mutableStateOf(false) }
    val latestOnFinished by rememberUpdatedState(onFinished)
    val finish = {
        if (!completed) {
            completed = true
            latestOnFinished()
        }
    }
    val rings = remember { Animatable(0f) }
    val word = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    val splashIcon by OndaluneLaunchIntroTracker.splashIcon.collectAsStateWithLifecycle()
    var origin by remember { mutableStateOf(Offset.Zero) }
    val background = androidx.compose.ui.res.colorResource(io.github.roggzuay.ondalune.R.color.splash_background)
    val glyph = Color(LauncherIconGeometry.GLYPH)
    val lunarO = androidx.compose.ui.res.painterResource(io.github.roggzuay.ondalune.R.drawable.ic_launcher_fg_moonlight)
    val density = androidx.compose.ui.platform.LocalDensity.current

    // Light bar icons while the dark intro shows; the theme's own choice comes back after.
    androidx.compose.runtime.DisposableEffect(Unit) {
        io.github.roggzuay.ondalune.ui.theme.DarkFullScreen.active.value = true
        onDispose {
            io.github.roggzuay.ondalune.ui.theme.DarkFullScreen.active.value = false
            // Taken off screen early (a rotation, a notification): it does not start again.
            finish()
        }
    }

    androidx.activity.compose.BackHandler {}

    LaunchedEffect(Unit) {
        // Start the clock only once frames are being drawn, so a busy cold start can't skip it.
        repeat(2) { withFrameNanos { } }
        // The splash covers this until it has gone. With no splash at all, nothing to hand over:
        // the intro gets out of the way rather than stand between the user and the app.
        if (!OndaluneLaunchIntroTracker.splashGone.value) {
            val splash = withTimeoutOrNull(SPLASH_CALLBACK_WAIT_MS) {
                combine(OndaluneLaunchIntroTracker.splashExiting, OndaluneLaunchIntroTracker.splashGone) { leaving, gone -> leaving || gone }
                    .first { it }
            }
            if (splash == null) {
                exit.animateTo(1f, tween(150))
                finish()
                return@LaunchedEffect
            }
            withTimeoutOrNull(SPLASH_EXIT_WAIT_MS) { OndaluneLaunchIntroTracker.splashGone.first { it } }
        }
        // The first frames after a cold start come unevenly while Home is put together underneath;
        // rings started then stutter. This frame is the splash's own picture, so holding it a
        // moment longer can't be seen, and the rings start once frames come evenly.
        withTimeoutOrNull(INTRO_STEADY_WAIT_MS) { awaitSteadyFrames { withFrameNanos { it } } }
        coroutineScope {
            launch { rings.animateTo(IntroOutwardProgress, tween(INTRO_RINGS_MS, easing = IntroRingEasing)) }
            launch {
                delay(INTRO_WORD_DELAY_MS)
                word.animateTo(1f, tween(INTRO_WORD_MS, easing = FastOutSlowInEasing))
            }
        }
        delay(INTRO_HOLD_MS)
        exit.animateTo(1f, tween(INTRO_EXIT_MS, easing = androidx.compose.animation.core.LinearEasing)) {
            OndaluneLaunchIntroTracker.homeReveal = value
        }
        finish()
    }

    // The splash's icon view in this overlay's coordinates: where Android reported it, else
    // where it puts it (the window's centre), so even the very first frame lines up.
    val window = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
    val iconViewSide = splashIcon?.let { minOf(it.width(), it.height()) } ?: with(density) { SplashIconViewSize.toPx() }
    val iconCenter = splashIcon?.let { Offset(it.centerX() - origin.x, it.centerY() - origin.y) }
        ?: Offset(window.width / 2f - origin.x, window.height / 2f - origin.y)
    val unit = iconViewSide / SPLASH_ICON_VIEW_UNITS
    val iconSide = unit * LauncherIconGeometry.VIEWPORT

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Full window, so this is (0, 0) in practice; measured in case a parent ever pads it.
            .onGloballyPositioned { origin = it.positionInWindow() }
            .drawBehind {
                val fade = ((exit.value - 0.08f) / 0.78f).coerceIn(0f, 1f)
                drawRect(background.copy(alpha = 1f - fade))
            }
            // About a second long: nothing underneath takes a tap or Back meanwhile.
            .pointerInput(Unit) {
                awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } }
            }
            .testTag("ondalune_launch_intro_overlay")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Far enough for the outer ring to reach most of the way to the screen's short edge.
            val travel = (minOf(size.width, size.height) * 0.46f / unit - LauncherIconGeometry.OUTER_GROOVE_RADIUS)
                .coerceAtLeast(8f)
            for (i in 0..1) {
                val ring = returningLaunchRing(i, rings.value, exit.value, travel)
                val logoScale = introLogoScale(exit.value)
                val logoAlpha = 1f - ((exit.value - 0.62f) / 0.38f).coerceIn(0f, 1f)
                if (ring.alpha > 0f) drawCircle(
                    color = glyph.copy(alpha = ring.alpha * logoAlpha),
                    radius = ring.radius * unit * logoScale,
                    center = iconCenter,
                    style = Stroke(width = ring.stroke * unit * logoScale)
                )
            }
            // The same vector the launcher and splash draw, over the same 108-unit box.
            val side = iconSide * introLogoScale(exit.value)
            val logoAlpha = 1f - ((exit.value - 0.62f) / 0.38f).coerceIn(0f, 1f)
            translate(iconCenter.x - side / 2f, iconCenter.y - side / 2f) {
                with(lunarO) { draw(androidx.compose.ui.geometry.Size(side, side), alpha = logoAlpha) }
            }
        }
        Text(
            text = "Ondalune",
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 3.sp),
            color = glyph,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset {
                    androidx.compose.ui.unit.IntOffset(
                        0,
                        (iconCenter.y + LauncherIconGeometry.DISC_RADIUS * unit + 36.dp.toPx()).toInt()
                    )
                }
                .graphicsLayer {
                    alpha = word.value * (1f - (exit.value / 0.55f).coerceIn(0f, 1f))
                    scaleX = introLogoScale(exit.value); scaleY = scaleX
                }
        )
    }
}

/**
 * Reads the 15Hz playback position in its own small recomposition scope, so position ticks only
 * re-run the progress UI that needs them instead of the whole app shell.
 */
@Composable
private fun PlaybackPosition(
    viewModel: OndaluneViewModel,
    content: @Composable (positionMs: Long, durationMs: Long) -> Unit
) {
    val positionMs by viewModel.positionMs.collectAsStateWithLifecycle()
    val durationMs by viewModel.durationMs.collectAsStateWithLifecycle()
    content(positionMs, durationMs)
}

/** What the shell's content area shows: a tab plus whichever detail screen is open in it. */
private data class ShellNavState(
    val destination: PrimaryDestination,
    val albumId: String?,
    val artistId: String?,
    val genreName: String?,
    val folderPath: String?,
    val shelf: HomeShelfKind?,
    val playlistId: String?
) {
    val route: String get() = destination.route
    /** One key per page: the tab, plus the detail shown on top of it. */
    val key: String get() = "$route/$detailKey"
    val detailKey: String? get() = albumId?.let { "album:$it" } ?: artistId?.let { "artist:$it" }
        ?: genreName?.let { "genre:$it" } ?: folderPath?.let { "folder:$it" } ?: playlistId?.let { "playlist:$it" }
        ?: shelf?.let { "shelf:${it.name}" }

    /** Navigation depth inside the tab (shelf page, then a detail on top), for slide direction. */
    val depth: Int get() = (if (shelf != null) 1 else 0) +
        (if (albumId != null || artistId != null || genreName != null || folderPath != null || playlistId != null) 1 else 0)
}

/**
 * Keeps this list to the detail pages Back can still reach from [page], and drops the saved state of
 * every page left behind. Tab pages are never in it: they keep their place across tab switches.
 */
private fun MutableList<String>.follow(page: ShellNavState, states: SaveableStateHolder) {
    val keep = if (page.detailKey == null) 0 else indexOf(page.key).let { if (it < 0) size else it + 1 }
    subList(keep, size).apply { forEach(states::removeState); clear() }
    if (page.detailKey != null && lastOrNull() != page.key) add(page.key)
}

/** Material fade through: outgoing fades fast, incoming fades and settles up from 92% scale. */
private fun fadeThrough(): ContentTransform =
    (fadeIn(tween(210, delayMillis = 90, easing = LinearOutSlowInEasing)) +
        scaleIn(tween(210, delayMillis = 90, easing = FastOutSlowInEasing), initialScale = 0.92f))
        .togetherWith(fadeOut(tween(90, easing = FastOutLinearInEasing)))

/** Material shared axis X: both screens slide together along the axis of travel and cross-fade. */
private fun sharedAxisX(forward: Boolean): ContentTransform {
    val slide = tween<IntOffset>(300, easing = FastOutSlowInEasing)
    val dir = if (forward) 1 else -1
    return (slideInHorizontally(slide) { dir * it / 8 } + fadeIn(tween(210, delayMillis = 90, easing = LinearOutSlowInEasing)))
        .togetherWith(slideOutHorizontally(slide) { -dir * it / 8 } + fadeOut(tween(90, easing = FastOutLinearInEasing)))
}

/** Every release of Ondalune, for picking a version by hand. */
private const val ALL_VERSIONS_URL = "https://github.com/Roggzuay/ondalune/releases"
