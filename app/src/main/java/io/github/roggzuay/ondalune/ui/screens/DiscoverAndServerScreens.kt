@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package io.github.roggzuay.ondalune.ui.screens

import io.github.roggzuay.ondalune.ui.components.isTabletDevice
import io.github.roggzuay.ondalune.data.model.deviceWord
import io.github.roggzuay.ondalune.ui.theme.LocalStyleSpec
import io.github.roggzuay.ondalune.ui.components.tileColumns
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import io.github.roggzuay.ondalune.ui.components.LocalHapticFeedbackManager
import io.github.roggzuay.ondalune.ui.components.LocalHold
import io.github.roggzuay.ondalune.data.repository.OndaluneRepository
import io.github.roggzuay.ondalune.data.model.countOf
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.ytm.YouTubeMusic
import io.github.roggzuay.ondalune.data.model.StreamQualities
import io.github.roggzuay.ondalune.data.model.StreamQuality
import io.github.roggzuay.ondalune.data.model.streamQuality
import io.github.roggzuay.ondalune.ui.components.BackgroundPlaybackSettingsRow
import io.github.roggzuay.ondalune.ui.components.SupportDeveloperCard
import io.github.roggzuay.ondalune.ui.components.AboutLicencesRow
import io.github.roggzuay.ondalune.ui.components.PrivacyPolicyRow
import io.github.roggzuay.ondalune.ui.components.UpdatesCard
import io.github.roggzuay.ondalune.data.network.AppUpdate
import io.github.roggzuay.ondalune.BuildConfig
import io.github.roggzuay.ondalune.data.network.UpdateCheckStatus
import io.github.roggzuay.ondalune.ui.theme.OndaluneStyle
import io.github.roggzuay.ondalune.data.model.HomeSection
import io.github.roggzuay.ondalune.ui.viewmodel.HomeShelves
import io.github.roggzuay.ondalune.data.model.AppFont
import io.github.roggzuay.ondalune.data.model.LibraryViewMode
import io.github.roggzuay.ondalune.ui.components.ViewModeMenuButton
import io.github.roggzuay.ondalune.ui.components.collectionEntries
import io.github.roggzuay.ondalune.ui.components.LocalTrackSelection
import io.github.roggzuay.ondalune.ui.components.SelectableTracks
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import io.github.roggzuay.ondalune.ui.theme.LocalCornerScale
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import io.github.roggzuay.ondalune.ui.theme.cornerShape
import androidx.graphics.shapes.Morph
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TimerOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.ui.text.style.TextAlign
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import io.github.roggzuay.ondalune.data.motion.MotionArtworkMode
import io.github.roggzuay.ondalune.data.motion.MotionArtworkSettings
import io.github.roggzuay.ondalune.data.motion.MotionFetchScope
import io.github.roggzuay.ondalune.ui.components.sizeLabel
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import io.github.roggzuay.ondalune.data.motion.MotionArtworkRepository
import androidx.compose.material.icons.filled.Animation
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.roggzuay.ondalune.data.lyrics.LyricsIndexWorker
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.AppIconVariant
import io.github.roggzuay.ondalune.data.model.AppThemeMode
import io.github.roggzuay.ondalune.data.model.CornerStylePreset
import io.github.roggzuay.ondalune.data.model.DockStyle
import io.github.roggzuay.ondalune.data.model.DownloadSpeedLimit
import io.github.roggzuay.ondalune.data.model.CrossfeedLevel
import io.github.roggzuay.ondalune.data.model.VinylMode
import io.github.roggzuay.ondalune.data.model.EqualizerPreset
import io.github.roggzuay.ondalune.data.model.PingDiagnosticResult
import io.github.roggzuay.ondalune.data.model.PitchCorrectionMode
import io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.data.model.ReplayGainMode
import io.github.roggzuay.ondalune.data.model.ReverbPreset
import io.github.roggzuay.ondalune.data.model.ReverbState
import io.github.roggzuay.ondalune.data.model.ShuffleMode
import io.github.roggzuay.ondalune.data.model.SleepTimerState
import io.github.roggzuay.ondalune.data.model.SmartShuffleProfile
import io.github.roggzuay.ondalune.data.model.SpeedPitchState
import io.github.roggzuay.ondalune.data.model.SubsonicAlbum
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.LibraryMix
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.WidgetLayoutMode
import io.github.roggzuay.ondalune.data.model.WidgetThemeMode
import io.github.roggzuay.ondalune.ui.components.ExpressiveBounceIconButton
import io.github.roggzuay.ondalune.ui.components.SpringPressableSurface
import io.github.roggzuay.ondalune.ui.components.OndaluneBrandEmblem
import io.github.roggzuay.ondalune.ui.theme.parseHexColor
import io.github.roggzuay.ondalune.ui.viewmodel.FavouritesFilterTab
import io.github.roggzuay.ondalune.ui.viewmodel.LibraryQueries
import io.github.roggzuay.ondalune.data.model.LibrarySortOption
import io.github.roggzuay.ondalune.data.model.TabDisplayPreference
import io.github.roggzuay.ondalune.widget.OndaluneMediaBridge
import java.util.Locale
import kotlin.math.exp
import kotlin.math.ln
import io.github.roggzuay.ondalune.audio.OndaluneEqDsp
import kotlin.math.roundToInt
import io.github.roggzuay.ondalune.data.model.TempoInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalUriHandler

/**
 * Expandable Settings Section IDs for the Accordion List view in Settings.
 */
enum class SettingsExpandableSection(
    val title: String,
    private val about: String,
    val icon: ImageVector
) {
    APP_ICON(
        title = "App icon",
        about = "Colours, shapes and themed icons",
        icon = Icons.Filled.Apps
    ),
    EQ_BITRATE(
        title = "Sound & streaming",
        about = "Equalizer, quality, downloads & cache",
        icon = Icons.Filled.Equalizer
    ),
    APPEARANCE_THEME(
        title = "Appearance",
        about = "Colours, shapes, fonts, lists, player background, motion, haptics",
        icon = Icons.Filled.Palette
    ),
    PLAYBACK_DSP(
        title = "Playback",
        about = "Speed & pitch, shuffle, autoplay, song analysis, refresh rate",
        icon = Icons.Filled.Tune
    ),
    LYRICS(
        title = "Lyrics",
        about = "Find lyrics online, change a song's lyrics",
        icon = Icons.Filled.Lyrics
    ),
    MOTION_ARTWORK(
        title = "Motion artwork",
        about = "Moving covers in the player, when they're looked up, storage",
        icon = Icons.Filled.Animation
    ),
    WIDGET_NOTIFICATION(
        title = "Widget & notification",
        about = "Home screen widget and media controls",
        icon = Icons.Filled.Widgets
    ),
    SOUND_PROFILES(
        title = "Sound Profiles",
        about = "Songs you have saved a sound for, and whether they come on by themselves",
        icon = Icons.Filled.GraphicEq
    ),
    BACKUP(
        title = "Backup",
        about = "Save how Ondalune is set up, and put it back",
        icon = Icons.Filled.Backup
    ),

    /**
     * Music sources is last because the list draws it last. The order of this enum IS the order
     * on screen: the first and last entries get the rounded ends of the block, so an entry added
     * in the wrong place leaves one row square where the block should close and another rounded
     * in the middle of it.
     */
    SERVER_HUB(
        title = "Music sources",
        about = "Servers, music on this phone, library sync",
        icon = Icons.Filled.Dns
    );

    val subtitle: String get() = about.replace("phone", deviceWord)
}


/**
 * Dedicated Favourites Screen (4th Primary Tab).
 */
@Composable
fun FavouritesCollectionScreen(
    sourceFilters: @Composable () -> Unit = {},
    tracks: List<SubsonicTrack>,
    albums: List<SubsonicAlbum>,
    activeFilter: FavouritesFilterTab,
    currentTrackId: String?,
    isPlaying: Boolean,
    selectedAlbumId: String? = null,
    onSelectFilter: (FavouritesFilterTab) -> Unit,
    onPlayTrack: (SubsonicTrack, List<SubsonicTrack>) -> Unit,
    onToggleStarTrack: (SubsonicTrack) -> Unit,
    onOpenAlbum: (String) -> Unit,
    onCloseAlbumDetail: () -> Unit = {},
    onPlayAlbum: (String, Boolean) -> Unit,
    onSmartShuffleTracks: (List<SubsonicTrack>) -> Unit = {},
    viewMode: LibraryViewMode = LibraryViewMode.LIST,
    onSetViewMode: (LibraryViewMode) -> Unit = {},
    sortPreference: TabDisplayPreference = TabDisplayPreference(),
    onSetSortOption: (LibrarySortOption) -> Unit = {},
    onToggleSortDirection: () -> Unit = {},
    scrollToTopSignal: Int = 0
) {
    val hold = LocalHold.current
    val activeAlbum = remember(albums, selectedAlbumId) {
        if (selectedAlbumId == null) null else albums.find { it.id == selectedAlbumId }
    }
    if (activeAlbum != null) {
        val albumTracks = remember(tracks, activeAlbum.id) {
            tracks.filter { it.albumId == activeAlbum.id }.sortedBy { it.trackNumber }
        }
        AlbumDetailSubScreen(
            album = activeAlbum,
            tracks = albumTracks,
            currentTrackId = currentTrackId,
            isPlaying = isPlaying,
            onBack = onCloseAlbumDetail,
            onPlayAll = { onPlayAlbum(activeAlbum.id, false) },
            onShuffleAll = { onPlayAlbum(activeAlbum.id, true) },
            onPlayTrack = { trk -> onPlayTrack(trk, albumTracks) },
            onToggleStar = onToggleStarTrack
        )
        return
    }

    val starredTracks = remember(tracks, sortPreference) { LibraryQueries.sortTracks(tracks.filter { it.starred }, sortPreference) }
    val starredAlbums = remember(albums) { albums.filter { it.starred } }
    var optionsTrack by remember { mutableStateOf<SubsonicTrack?>(null) }
    val selection = LocalTrackSelection.current
    SelectableTracks(if (activeFilter == FavouritesFilterTab.ALBUMS) emptyList() else starredTracks)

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
                .testTag("favourites_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (viewMode == LibraryViewMode.COMPACT_LIST) 2.dp else 12.dp * gap)
        ) {
            item(key = "fav_header") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${countOf(starredTracks.size, "song")} • ${countOf(starredAlbums.size, "album")}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        ViewModeMenuButton(
                            viewMode = viewMode,
                            onSetViewMode = onSetViewMode,
                            sortOptions = TabDisplayPreference.supportedSortOptionsFor("FAVOURITES"),
                            sortOption = sortPreference.sortOption,
                            ascending = sortPreference.ascending,
                            onSetSortOption = onSetSortOption,
                            onToggleSortDirection = onToggleSortDirection
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { starredTracks.firstOrNull()?.let { onPlayTrack(it, starredTracks) } },
                            enabled = starredTracks.isNotEmpty(),
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("favourites_play_all_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Play")
                        }
                        FilledTonalButton(
                            onClick = { onSmartShuffleTracks(starredTracks) },
                            enabled = starredTracks.isNotEmpty(),
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("favourites_shuffle_button")
                        ) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Shuffle")
                        }
                    }
                    LazyRow(
                        modifier = Modifier.testTag("collection_source_controls"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(FavouritesFilterTab.entries) { tab ->
                            FilterChip(
                                selected = tab == activeFilter,
                                onClick = { onSelectFilter(tab) },
                                label = { Text(tab.label, maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("fav_filter_${tab.name.lowercase()}")
                            )
                        }
                        item { sourceFilters() }
                    }
                }
            }

            if (starredTracks.isEmpty() && starredAlbums.isEmpty()) item(key = "fav_empty") {
                Text(
                    "Nothing here yet. Tap the heart on a song or an album and it shows up here, and on your server.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp).testTag("favourites_empty")
                )
            } else if ((activeFilter == FavouritesFilterTab.ALL || activeFilter == FavouritesFilterTab.ALBUMS) && starredAlbums.isNotEmpty()) {
                item(key = "fav_albums_title") { Text("Albums", style = MaterialTheme.typography.titleLarge) }
                collectionEntries(
                    starredAlbums.map { album -> album.toEntry({ onOpenAlbum(album.id) }, { onPlayAlbum(album.id, false) }, hold = hold, counts = counts) },
                    viewMode, columns
                )
            }

            if ((starredTracks.isNotEmpty() || starredAlbums.isNotEmpty()) && (activeFilter == FavouritesFilterTab.ALL || activeFilter == FavouritesFilterTab.TRACKS)) {
                item(key = "fav_tracks_title") { Text("Songs", style = MaterialTheme.typography.titleLarge) }
                trackCollection(
                    tracks = starredTracks,
                    mode = viewMode,
                    columns = columns,
                    currentTrackId = currentTrackId,
                    isPlaying = isPlaying,
                    onPlay = { onPlayTrack(it, starredTracks) },
                    onToggleStar = onToggleStarTrack,
                    onLongPress = { optionsTrack = it },
                    selection = selection,
                    keyPrefix = "fav_trk"
                )
            }

            item { Spacer(modifier = Modifier.height(160.dp)) }
        }
    }
    optionsTrack?.let { TrackOptionsPopup(it) { optionsTrack = null } }
}

/**
 * Expandable List Settings & Customization Hub Screen:
 * - Viewed as a clean vertical list where each section is expandable/collapsible (no pill-shaped category filter tabs).
 * - Includes:
 *   1. Equalizer & Bitrate Performance
 *   2. Theme, Material You Expressive Unified Color & Player Background Animation Style
 *   3. Music Player Behaviour, Smart Shuffle & Audio DSP
 *   4. Dynamic Media Notification & Home Screen Widget
 *   5. OpenSubsonic Server Hub
 */
@Composable
fun SettingsCustomizationScreen(
    openSection: SettingsExpandableSection?,
    onOpenSection: (SettingsExpandableSection?) -> Unit,
    settings: PlayerCustomizationSettings,
    speedPitchState: SpeedPitchState,
    reverbState: ReverbState = ReverbState(),
    sleepTimerState: SleepTimerState,
    activeEqPreset: EqualizerPreset,
    /** When the last backup was written; 0 when none has been. */
    lastBackupMs: Long = 0L,
    onWriteBackup: (android.net.Uri) -> Unit = {},
    onReadBackup: (android.net.Uri) -> Unit = {},
    /** Scrobbling to ListenBrainz: off until a token is put in. */
    listenBrainz: io.github.roggzuay.ondalune.ui.viewmodel.ListenBrainzState =
        io.github.roggzuay.ondalune.ui.viewmodel.ListenBrainzState(),
    /** Saved sounds, and the two switches that govern them. */
    savedSounds: List<io.github.roggzuay.ondalune.data.model.SavedSound> = emptyList(),
    onSetAutoApplySoundProfiles: (Boolean) -> Unit = {},
    onSetKeepSoundHistory: (Boolean) -> Unit = {},
    onPlaySavedSound: (io.github.roggzuay.ondalune.data.model.SavedSound) -> Unit = {},
    onForgetSavedSound: (io.github.roggzuay.ondalune.data.model.SavedSound) -> Unit = {},
    onOpenSoundProfiles: () -> Unit = {},
    /** This build has the Cast SDK, and whether casting has been switched on. */
    castSupported: Boolean = false,
    onSetCastEnabled: (Boolean) -> Unit = {},
    onListenBrainzSignIn: (String) -> Unit = {},
    onListenBrainzSignOut: () -> Unit = {},
    onSetListenBrainzEnabled: (Boolean) -> Unit = {},
    servers: List<SubsonicServerConfig>,
    activeServer: SubsonicServerConfig,
    pingDiagnostic: PingDiagnosticResult?,
    isSyncing: Boolean,
    onSetAppIconVariant: (AppIconVariant) -> Unit = {},
    onOpenAppIconSettings: () -> Unit = {},
    onSetDockStyle: (DockStyle) -> Unit,
    onSetHideMiniPlayerOnScroll: (Boolean) -> Unit = {},
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetCornerStylePreset: (CornerStylePreset) -> Unit = {},
    /**
     * What moves behind the player (see [PlayerBackgroundAnimationStyle]). No default: every
     * backdrop but one was unreachable for a release because nothing was obliged to wire this.
     */
    onSetPlayerBackgroundStyle: (PlayerBackgroundAnimationStyle) -> Unit,
    onSetHeaderFont: (AppFont) -> Unit = {},
    onSetBodyFont: (AppFont) -> Unit = {},
    onSetAppColorSource: (io.github.roggzuay.ondalune.data.model.AppColorSource) -> Unit = {},
    onSetHomeSections: (List<HomeSection>) -> Unit = {},
    onResetHomeSections: () -> Unit = {},
    onSetAnimatedSquiggly: (Boolean) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit = {},
    look: LookActions = LookActions(),
    shelves: HomeShelves = HomeShelves(),
    onSetHighRefreshRate120Hz: (Boolean) -> Unit = {},
    shuffleMode: ShuffleMode = ShuffleMode.OFF,
    onSetShuffleMode: (ShuffleMode) -> Unit = {},
    onSetSmartShuffleProfile: (SmartShuffleProfile) -> Unit = {},
    onSelectReverbPreset: (ReverbPreset) -> Unit = {},
    onSetCrossfadeSeconds: (Int) -> Unit,
    onSetGapless: (Boolean) -> Unit,
    onSetAutoplay: (Boolean) -> Unit = {},
    onSetFindLyricsOnline: (Boolean) -> Unit = {},
    onSetIndexServerLyrics: (Boolean) -> Unit = {},
    /** Space the saved moving artwork takes, in bytes; -1 while unknown. */
    motionCacheBytes: Long = -1L,
    motionLibraryRun: MotionArtworkRepository.LibraryRun? = null,
    onSetMotionArtwork: ((MotionArtworkSettings) -> MotionArtworkSettings) -> Unit = {},
    onClearMotionArtwork: () -> Unit = {},
    onLookForMotionArtwork: () -> Unit = {},
    onSetDolbyPassthrough: (Boolean) -> Unit = {},
    onSetSongAnalysis: (Boolean) -> Unit = {},
    /** "12 of 40 songs on this phone analysed", while song analysis is on. */
    songAnalysisStatus: String? = null,
    onSetReplayGain: (ReplayGainMode) -> Unit,
    onSetAutoScrobble: (Boolean) -> Unit,
    onSetPauseOnHeadphoneDisconnect: (Boolean) -> Unit = {},
    onSetFallbackArtistToAlbumArt: (Boolean) -> Unit = {},
    onSetStreamQuality: (mobile: Boolean, StreamQuality) -> Unit,
    onSetDownloadSpeedLimit: (DownloadSpeedLimit) -> Unit,
    onSetReadAheadBuffer: (Int) -> Unit,
    songsAhead: io.github.roggzuay.ondalune.audio.SongsAhead = io.github.roggzuay.ondalune.audio.SongsAhead(),
    coversSaved: io.github.roggzuay.ondalune.data.local.ArtworkStore.Progress = io.github.roggzuay.ondalune.data.local.ArtworkStore.Progress(),
    onSetWidgetLayoutMode: (WidgetLayoutMode) -> Unit = {},
    onSetWidgetThemeMode: (WidgetThemeMode) -> Unit = {},
    onSetWidgetShowArtwork: (Boolean) -> Unit = {},
    onSetWidgetShowFavoriteButton: (Boolean) -> Unit = {},
    onSetWidgetShowLyrics: (Boolean) -> Unit = {},
    onSetCheckForUpdates: (Boolean) -> Unit = {},
    availableUpdate: AppUpdate? = null,
    updateCheckStatus: UpdateCheckStatus = UpdateCheckStatus.IDLE,
    onCheckForUpdatesNow: () -> Unit = {},
    /** Opens this version's news again. */
    onShowWhatsNew: () -> Unit = {},
    onViewUpdate: () -> Unit = {},
    onSetUpdateNotifications: (Boolean) -> Unit = {},
    onSetUpdatePrereleases: (Boolean) -> Unit = {},
    previousVersion: AppUpdate? = null,
    onGoBackVersion: (() -> Unit)? = null,
    onAllVersions: () -> Unit = {},
    onRestoreDefaults: () -> Unit = {},
    onOpenSonicLab: () -> Unit,
    onOpenSpeedPitchSheet: () -> Unit,
    onOpenSleepTimerSheet: () -> Unit = {},
    onStartSleepTimerMinutes: (Int) -> Unit = {},
    onStartSleepTimerEndOfTrack: () -> Unit = {},
    onCancelSleepTimer: () -> Unit = {},
    onSelectEqPreset: (EqualizerPreset) -> Unit = {},
    onPinHomeWidget: () -> Unit = {},
    offlineStorageSummary: io.github.roggzuay.ondalune.data.model.OfflineStorageSummary = io.github.roggzuay.ondalune.data.model.OfflineStorageSummary(),
    onClearOfflineDownloads: () -> Unit = {},
    onManageDownloads: () -> Unit = {},
    onClearTempAudioCache: () -> Unit = {},
    onBack: () -> Unit = {},
    onActivateServer: (SubsonicServerConfig) -> Unit,
    onTestAndSaveServer: (String, String, String, String, Boolean, String, Int, SourceType) -> Unit,
    musicFolders: MusicFolders = MusicFolders()
) {
    val context = LocalContext.current
    var serverName by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("https://") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var useTokenAuth by remember { mutableStateOf(true) }
    var serverType by remember { mutableStateOf(SourceType.SUBSONIC) }

    // Track which expandable list sections are currently expanded
    val expandedMap = remember {
        mutableStateMapOf(
            SettingsExpandableSection.APP_ICON to true,
            SettingsExpandableSection.EQ_BITRATE to true,
            SettingsExpandableSection.APPEARANCE_THEME to true,
            SettingsExpandableSection.PLAYBACK_DSP to false,
            SettingsExpandableSection.LYRICS to false,
            SettingsExpandableSection.MOTION_ARTWORK to false,
            SettingsExpandableSection.WIDGET_NOTIFICATION to false,
            SettingsExpandableSection.SERVER_HUB to false,
            SettingsExpandableSection.SOUND_PROFILES to false,
            SettingsExpandableSection.BACKUP to false
        )
    }

    // Phone: a compact root list of categories; a tapped category opens as its own page.
    // Tablet: the list stays on the left and the chosen category fills the right.
    val tablet = isTabletWidth()
    val tabletDetail = openSection ?: SettingsExpandableSection.entries.first()
    BackHandler(enabled = openSection != null && !tablet) { onOpenSection(null) }

    val settingsPage: @Composable (SettingsExpandableSection?) -> Unit = { shownSection ->
    CompositionLocalProvider(LocalSettingsPage provides SettingsPageState(shownSection, onOpenSection, tabletDetail.takeIf { tablet })) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_customization_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(if (shownSection == null) 3.dp else 12.dp)
    ) {
        // 0. Expandable Section: Simplified App Icon Selector with Live Preview
        if (shownSection == null || shownSection == SettingsExpandableSection.APP_ICON) item {
            val isExpanded = expandedMap[SettingsExpandableSection.APP_ICON] == true
            val activeIcon = settings.appIconVariant
            val iconAccent = remember(activeIcon) { parseHexColor(activeIcon.accentHex) }

            ExpandableSettingsSectionCard(
                section = SettingsExpandableSection.APP_ICON,
                badgeText = activeIcon.shortLabel,
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedMap[SettingsExpandableSection.APP_ICON] = !isExpanded
                },
                testTag = "settings_section_app_icon"
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.testTag("settings_app_icon_content")
                ) {
                    // Simplified Live Icon Preview Card
                    Surface(
                        shape = cornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.5.dp,
                                color = iconAccent.copy(alpha = 0.55f),
                                shape = cornerShape(24.dp)
                            )
                            .testTag("settings_app_icon_live_preview")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            iconAccent.copy(alpha = 0.20f),
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                    )
                                )
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .border(
                                        width = 2.dp,
                                        color = iconAccent.copy(alpha = 0.75f),
                                        shape = RoundedCornerShape(percent = 24)
                                    )
                            ) {
                                OndaluneBrandEmblem(
                                    size = 86.dp,
                                    variant = activeIcon,
                                    modifier = Modifier.testTag("settings_app_icon_preview_image")
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeIcon.label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.testTag("settings_app_icon_preview_title")
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = activeIcon.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Simplified 2x3 Grid of Selectable App Icon Versions
                    val rows = remember { AppIconVariant.entries.chunked(3) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowVariants ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowVariants.forEach { variant ->
                                    val selected = variant == activeIcon
                                    val variantColor = parseHexColor(variant.accentHex)
                                    SpringPressableSurface(
                                        onClick = { onSetAppIconVariant(variant) },
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        cornerRadius = 20.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .border(
                                                width = if (selected) 2.dp else 1.dp,
                                                color = if (selected) {
                                                    variantColor
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                                },
                                                shape = cornerShape(20.dp)
                                            )
                                            .testTag("app_icon_option_${variant.name.lowercase()}")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(contentAlignment = Alignment.TopEnd) {
                                                OndaluneBrandEmblem(
                                                    size = 54.dp,
                                                    variant = variant
                                                )
                                                if (selected) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Filled.CheckCircle,
                                                                contentDescription = "Selected",
                                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = variant.shortLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Button to open the full dedicated 'App Icon Settings' Screen & Preview Gallery
                    SpringPressableSurface(
                        onClick = onOpenAppIconSettings,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_app_icon_screen_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Apps,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "All icons and shapes",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "Preview each icon in your launcher's shape, or let it follow the theme",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                            Surface(
                                shape = cornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Gallery",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1. Expandable Section: Equalizer & Bitrate Performance
        if (shownSection == null || shownSection == SettingsExpandableSection.EQ_BITRATE) item {
            val isExpanded = expandedMap[SettingsExpandableSection.EQ_BITRATE] == true
            ExpandableSettingsSectionCard(
                section = SettingsExpandableSection.EQ_BITRATE,
                badgeText = activeEqPreset.label,
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedMap[SettingsExpandableSection.EQ_BITRATE] = !isExpanded
                },
                testTag = "settings_section_eq_bitrate"
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.testTag("settings_eq_bitrate_menu_card")
                ) {
                    SpringPressableSurface(
                        onClick = onOpenSonicLab,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        cornerRadius = 22.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_sonic_lab_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = LocalContentColor.current,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Equalizer",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Preset: ${activeEqPreset.label} • Wi-Fi: ${settings.streamQuality(false).badge} • Mobile: ${settings.streamQuality(true).badge}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                shape = cornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = "Open EQ",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "EQ presets",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EqualizerPreset.entries) { preset ->
                            val selected = preset == activeEqPreset
                            SpringPressableSurface(
                                onClick = { onSelectEqPreset(preset) },
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                cornerRadius = 16.dp,
                                modifier = Modifier.height(40.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                ) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }

                    listOf(false, true).forEach { mobile ->
                        SettingChoiceRow(
                            title = if (mobile) "Streaming on mobile data" else "Streaming on Wi-Fi",
                            choices = StreamQualities,
                            selected = settings.streamQuality(mobile),
                            label = { it.label },
                            onSelect = { onSetStreamQuality(mobile, it) },
                            modifier = Modifier.testTag("${if (mobile) "mobile" else "wifi"}_quality_row")
                        )
                    }
                    SettingChoiceRow(
                        title = "Download speed limit",
                        choices = DownloadSpeedLimit.entries,
                        selected = settings.downloadSpeedLimit,
                        label = { it.label },
                        onSelect = onSetDownloadSpeedLimit
                    )
                    var customSaveAhead by remember { mutableStateOf(false) }
                    SettingChoiceRow(
                        title = "Save next songs",
                        choices = listOf(3, 5, 10),
                        selected = settings.readAheadTrackBuffer,
                        label = { "${countOf(it, "song")}" },
                        onSelect = onSetReadAheadBuffer,
                        onCustom = { customSaveAhead = true }
                    )
                    if (customSaveAhead) CustomAmountDialog(
                        title = "Save next songs",
                        explanation = "Up to this many of the songs coming up are saved on the $deviceWord. " +
                            "It's a most, not a target: only songs actually in the queue are saved.",
                        unit = "songs",
                        initial = settings.readAheadTrackBuffer,
                        range = SettingsStore.SAVE_AHEAD_RANGE,
                        onDone = { customSaveAhead = false; it?.let(onSetReadAheadBuffer) }
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        var confirmClearDownloads by remember { mutableStateOf(false) }
                        if (confirmClearDownloads) {
                            val count = offlineStorageSummary.completedTrackCount
                            androidx.compose.material3.AlertDialog(
                                onDismissRequest = { confirmClearDownloads = false },
                                title = { Text("Remove all downloads?") },
                                text = {
                                    Text(
                                        "$count ${if (count == 1) "song" else "songs"} (${offlineStorageSummary.formattedOfflineSize}) " +
                                            "will be removed from this $deviceWord. They stay on your server, and you can download them again."
                                    )
                                },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            confirmClearDownloads = false
                                            onClearOfflineDownloads()
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) { Text("Remove") }
                                },
                                dismissButton = {
                                    TextButton(onClick = { confirmClearDownloads = false }) { Text("Cancel") }
                                }
                            )
                        }
                        Text("Downloads & storage", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Downloaded: ${countOf(offlineStorageSummary.completedTrackCount, "song")} (${offlineStorageSummary.formattedOfflineSize})\n" +
                                "Next songs: ${offlineStorageSummary.formattedSongsAheadSize} • Covers: ${offlineStorageSummary.formattedArtworkSize} • Other cache: " +
                                "%.1f MB".format((offlineStorageSummary.temporaryCacheBytes - offlineStorageSummary.songsAheadBytes).coerceAtLeast(0L) / (1024.0 * 1024.0)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        PhoneCacheProgress(songsAhead, coversSaved)
                        androidx.compose.material3.FilledTonalButton(
                            onClick = onManageDownloads,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_manage_downloads_button")
                        ) {
                            Text("Manage downloads", style = MaterialTheme.typography.labelMedium)
                        }
                        // Side by side while the labels fit; stacked when the text is large.
                        androidx.compose.foundation.layout.FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.3f) 1 else 2
                        ) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = { confirmClearDownloads = true },
                                enabled = offlineStorageSummary.completedTrackCount > 0,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_clear_offline_downloads_button")
                            ) {
                                Text("Remove downloads", style = MaterialTheme.typography.labelMedium)
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onClearTempAudioCache,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_clear_temp_cache_button")
                            ) {
                                Text("Clear cache", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // 2. Expandable Section: light or dark, fonts, artwork, player and navigation
        if (shownSection == null || shownSection == SettingsExpandableSection.APPEARANCE_THEME) item {
            val isExpanded = expandedMap[SettingsExpandableSection.APPEARANCE_THEME] == true
            ExpandableSettingsSectionCard(
                section = SettingsExpandableSection.APPEARANCE_THEME,
                badgeText = settings.themeMode.label,
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedMap[SettingsExpandableSection.APPEARANCE_THEME] = !isExpanded
                },
                testTag = "settings_section_appearance"
            ) {
                AppearanceSettingsContent(
                    settings = settings,
                    onSetThemeMode = onSetThemeMode,
                    onSetAppColorSource = onSetAppColorSource,
                    onSetHeaderFont = onSetHeaderFont,
                    onSetBodyFont = onSetBodyFont,
                    onSetHomeSections = onSetHomeSections,
                    onResetHomeSections = onResetHomeSections,
                    onSetDockStyle = onSetDockStyle,
                    onSetHideMiniPlayerOnScroll = onSetHideMiniPlayerOnScroll,
                    onSetCornerStylePreset = onSetCornerStylePreset,
                    onSetPlayerBackgroundStyle = onSetPlayerBackgroundStyle,
                    onSetHapticFeedback = onSetHapticFeedback,
                    look = look,
                    shelves = shelves
                )
            }
        }

        // 3. Expandable Section: Music Player Behaviour & DSP
        if (shownSection == null || shownSection == SettingsExpandableSection.PLAYBACK_DSP) item {
            val isExpanded = expandedMap[SettingsExpandableSection.PLAYBACK_DSP] == true
            ExpandableSettingsSectionCard(
                section = SettingsExpandableSection.PLAYBACK_DSP,
                badgeText = if (settings.highRefreshRate120Hz) "120Hz • ${shuffleMode.shortLabel}" else shuffleMode.shortLabel,
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedMap[SettingsExpandableSection.PLAYBACK_DSP] = !isExpanded
                },
                testTag = "settings_section_playback_dsp"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    BackgroundPlaybackSettingsRow()
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    // Speed & Pitch DSP Card inside Settings
                    SpringPressableSurface(
                        onClick = onOpenSpeedPitchSheet,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        cornerRadius = 22.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_open_speed_pitch_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Speed & pitch",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "Speed %.2fx • Pitch %.2fx (%+.1f st) • Reverb: %s",
                                        speedPitchState.speed,
                                        speedPitchState.effectivePitch,
                                        speedPitchState.effectiveSemitones,
                                        reverbState.preset.label
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    Text(
                        text = "Reverb",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ReverbPreset.entries) { preset ->
                            val selected = reverbState.preset == preset
                            SpringPressableSurface(
                                onClick = { onSelectReverbPreset(preset) },
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                cornerRadius = 16.dp,
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("settings_reverb_preset_${preset.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // Smart Shuffle Mode & Personalization Profile
                    Surface(
                        shape = cornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "Shuffle",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = shuffleMode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ShuffleMode.entries.forEach { mode ->
                                    val selected = mode == shuffleMode
                                    SpringPressableSurface(
                                        onClick = { onSetShuffleMode(mode) },
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        cornerRadius = 14.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .testTag("settings_shuffle_mode_${mode.name.lowercase()}")
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            Text(
                                                text = mode.shortLabel,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "What Smart shuffle favours",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )

                            SmartShuffleProfile.entries.forEach { profile ->
                                val selected = settings.smartShuffleProfile == profile
                                SpringPressableSurface(
                                    onClick = { onSetSmartShuffleProfile(profile) },
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    cornerRadius = 16.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("smart_shuffle_profile_${profile.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = profile.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            Text(
                                                text = profile.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = LocalContentColor.current.copy(alpha = 0.78f)
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = LocalContentColor.current,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Crossfade between songs",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (settings.crossfadeSeconds == 0) "Off" else "${settings.crossfadeSeconds} s",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = settings.crossfadeSeconds.toFloat(),
                            onValueChange = { onSetCrossfadeSeconds(it.toInt()) },
                            valueRange = 0f..12f,
                            steps = 5
                        )
                        Text(
                            text = "Each song fades into the next. Songs that follow each other on the same album play gaplessly instead.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SettingsToggleRow(
                        title = "Gapless playback",
                        subtitle = "Buffers the next song so it starts on the very next beat, with no silence in between",
                        checked = settings.gaplessPlayback,
                        onCheckedChange = onSetGapless,
                        testTag = "toggle_gapless"
                    )

                    SettingsToggleRow(
                        title = "Play Dolby audio with the $deviceWord's Dolby engine",
                        subtitle = "Used only when the $deviceWord and its current output support it. EQ, effects and speed don't apply to those songs. Dolby songs stream as the original file, even on mobile data",
                        checked = settings.dolbyPassthrough,
                        onCheckedChange = onSetDolbyPassthrough,
                        testTag = "toggle_dolby_passthrough"
                    )

                    SettingsToggleRow(
                        title = "Autoplay similar songs",
                        subtitle = "When the queue ends, keep going with songs like the last ones from your library, leaving out what you just heard",
                        checked = settings.autoplaySimilar,
                        onCheckedChange = onSetAutoplay,
                        testTag = "toggle_autoplay"
                    )

                    SettingsToggleRow(
                        title = "Song analysis",
                        subtitle = "Off unless you turn it on. Reads up to 45 seconds of each song stored on this $deviceWord (downloads and your own music), on the $deviceWord, to estimate tempo and energy for mood mixes and smoother autoplay. Nothing is uploaded, and turning it off deletes the results.",
                        checked = settings.songAnalysis,
                        onCheckedChange = onSetSongAnalysis,
                        testTag = "toggle_song_analysis"
                    )
                    if (settings.songAnalysis && songAnalysisStatus != null) {
                        Text(
                            text = songAnalysisStatus,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SettingsToggleRow(
                        title = "Animated progress wave",
                        subtitle = "The progress line waves while music plays",
                        checked = settings.animatedSquigglyWave,
                        onCheckedChange = onSetAnimatedSquiggly,
                        testTag = "toggle_squiggly"
                    )

                    SettingsToggleRow(
                        title = "Highest refresh rate",
                        subtitle = "Runs at the fastest rate your screen supports, for smoother scrolling and waves",
                        checked = settings.highRefreshRate120Hz,
                        onCheckedChange = onSetHighRefreshRate120Hz,
                        testTag = "toggle_120hz_refresh"
                    )

                    SettingsToggleRow(
                        title = "Report plays to your server",
                        subtitle = "Your server sees what you play, for its play counts and history",
                        checked = settings.autoScrobble,
                        onCheckedChange = onSetAutoScrobble,
                        testTag = "toggle_scrobble"
                    )

                    Text(
                        text = "ReplayGain (volume levelling)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Uses the ReplayGain tags your server reads from your files. Songs without them play unchanged, and loud songs are never pushed into clipping.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ReplayGainMode.entries.forEach { rg ->
                        val selected = settings.replayGainMode == rg
                        SpringPressableSurface(
                            onClick = { onSetReplayGain(rg) },
                            color = if (selected) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            cornerRadius = 16.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = rg.label, style = MaterialTheme.typography.bodyMedium)
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = LocalContentColor.current,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Lyrics: the online lookup switch, and how to change what a song shows.
        if (shownSection == null || shownSection == SettingsExpandableSection.LYRICS) item {
            val isExpanded = expandedMap[SettingsExpandableSection.LYRICS] == true
            ExpandableSettingsSectionCard(
                section = SettingsExpandableSection.LYRICS,
                badgeText = when {
                    settings.indexServerLyrics && settings.findLyricsOnline -> "Online · Collecting"
                    settings.indexServerLyrics -> "Collecting"
                    settings.findLyricsOnline -> "Online"
                    else -> "Server only"
                },
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedMap[SettingsExpandableSection.LYRICS] = !isExpanded
                },
                testTag = "settings_section_lyrics"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsToggleRow(
                        title = "Find missing lyrics online",
                        subtitle = "When your server has no lyrics, or none timed to the words, looks the song up on LRCLIB by title, artist, album and length. Never sends the audio. Off: only your server's lyrics",
                        checked = settings.findLyricsOnline,
                        onCheckedChange = onSetFindLyricsOnline,
                        testTag = "toggle_find_lyrics_online"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    SettingsToggleRow(
                        title = "Collect your server's lyrics",
                        subtitle = "Search finds a song by a line of its words once Ondalune has those words. Playing a song fetches them; this asks your server for the rest of your library too, a song at a time, in the background. Only your server is asked",
                        checked = settings.indexServerLyrics,
                        onCheckedChange = onSetIndexServerLyrics,
                        testTag = "toggle_index_server_lyrics"
                    )
                    if (settings.indexServerLyrics) {
                        val indexing by LyricsIndexWorker.progress.collectAsStateWithLifecycle()
                        Text(
                            text = when {
                                indexing.remaining > 0 -> "${indexing.saved} songs' lyrics saved · ${indexing.remaining} to go"
                                indexing.saved > 0 -> "${indexing.saved} songs' lyrics saved. New songs are collected as they appear"
                                indexing.finished -> "Nothing left to ask your server for"
                                else -> "Starts as soon as there's a network"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("lyric_index_status")
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("lyrics_change_instructions")
                    ) {
                        Text(text = "Change a song's lyrics", style = MaterialTheme.typography.titleSmall)
                        SettingsStepRow(1, "Play the song and open the full player.")
                        SettingsStepRow(2, "Tap the lyrics button at the bottom left.")
                        SettingsStepRow(
                            3,
                            "Tap the label under the lyrics (for example \"Your server · Line synced\") to search LRCLIB, preview a version and use it, go back to your server's lyrics, or undo."
                        )
                        Text(
                            text = "Lyrics you pick are kept on this $deviceWord; your server's files aren't changed. Typing your own words or timings isn't available yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Motion artwork: what the player's cover does, when artwork is looked up, and storage.
        if (shownSection == null || shownSection == SettingsExpandableSection.MOTION_ARTWORK) item {
            val isExpanded = expandedMap[SettingsExpandableSection.MOTION_ARTWORK] == true
            ExpandableSettingsSectionCard(
                section = SettingsExpandableSection.MOTION_ARTWORK,
                badgeText = settings.motionArtwork.mode.label,
                isExpanded = isExpanded,
                onToggleExpand = { expandedMap[SettingsExpandableSection.MOTION_ARTWORK] = !isExpanded },
                testTag = "settings_section_motion_artwork"
            ) {
                MotionArtworkSettingsBody(settings.motionArtwork, motionCacheBytes, motionLibraryRun, onSetMotionArtwork, onClearMotionArtwork, onLookForMotionArtwork)
            }
        }

        // 4. Expandable Section: Dynamic Notification & Home Screen Widget
        if (shownSection == null || shownSection == SettingsExpandableSection.WIDGET_NOTIFICATION) item {
            val isExpanded = expandedMap[SettingsExpandableSection.WIDGET_NOTIFICATION] == true
            ExpandableSettingsSectionCard(
                section = SettingsExpandableSection.WIDGET_NOTIFICATION,
                badgeText = "Active",
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedMap[SettingsExpandableSection.WIDGET_NOTIFICATION] = !isExpanded
                },
                testTag = "settings_section_widget_notification"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "The notification player and the home screen widget take their colour from the playing song's cover.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Widget layout",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetLayoutMode.entries.forEach { mode ->
                            val selected = settings.widgetLayoutMode == mode
                            SpringPressableSurface(
                                onClick = { onSetWidgetLayoutMode(mode) },
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("widget_layout_${mode.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Text(
                                        text = mode.label.split(" ").first(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LocalContentColor.current
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Widget look",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WidgetThemeMode.entries.forEach { wTheme ->
                            val selected = settings.widgetThemeMode == wTheme
                            SpringPressableSurface(
                                onClick = { onSetWidgetThemeMode(wTheme) },
                                color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                cornerRadius = 14.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("widget_theme_${wTheme.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                    Text(
                                        text = wTheme.label.split(" ").first(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LocalContentColor.current
                                    )
                                }
                            }
                        }
                    }

                    SettingsToggleRow(
                        title = "Show the cover on the widget",
                        subtitle = "Display rounded album cover art in the home screen widget",
                        checked = settings.widgetShowArtwork,
                        onCheckedChange = onSetWidgetShowArtwork,
                        testTag = "toggle_widget_artwork"
                    )

                    SettingsToggleRow(
                        title = "Show favourite button on the widget",
                        subtitle = "A heart to favourite the playing track from your home screen",
                        checked = settings.widgetShowFavoriteButton,
                        onCheckedChange = onSetWidgetShowFavoriteButton,
                        testTag = "toggle_widget_favorite"
                    )

                    SettingsToggleRow(
                        title = "Show lyrics on big widgets",
                        subtitle = "Tall widgets show the current lyric line, synced to the song",
                        checked = settings.widgetShowLyrics,
                        onCheckedChange = onSetWidgetShowLyrics,
                        testTag = "toggle_widget_lyrics"
                    )

                    Button(
                        onClick = {
                            OndaluneMediaBridge.requestPinHomeScreenWidget(context)
                            onPinHomeWidget()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pin_home_widget_button")
                    ) {
                        Icon(Icons.Filled.Widgets, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add widget to home screen", maxLines = 1)
                    }
                }
            }
        }

        // 5. Expandable Section: OpenSubsonic Server Hub
        if (shownSection == null || shownSection == SettingsExpandableSection.SOUND_PROFILES) item {
            val isExpanded = expandedMap[SettingsExpandableSection.SOUND_PROFILES] == true
            ExpandableSettingsSectionCard(
                section = SettingsExpandableSection.SOUND_PROFILES,
                badgeText = if (savedSounds.isEmpty()) "None yet" else "${savedSounds.size} saved",
                isExpanded = isExpanded,
                onToggleExpand = { expandedMap[SettingsExpandableSection.SOUND_PROFILES] = !isExpanded },
                testTag = "settings_section_sound_profiles"
            ) {
                SavedSoundsSettings(
                    saved = savedSounds,
                    autoApply = settings.autoApplySoundProfiles,
                    keepHistory = settings.keepSoundHistory,
                    onSetAutoApply = onSetAutoApplySoundProfiles,
                    onSetKeepHistory = onSetKeepSoundHistory,
                    onPlaySaved = onPlaySavedSound,
                    onForget = onForgetSavedSound,
                    onOpenEveryPlay = onOpenSoundProfiles
                )
            }
        }

        if (shownSection == null || shownSection == SettingsExpandableSection.BACKUP) item {
            val isExpanded = expandedMap[SettingsExpandableSection.BACKUP] == true
            ExpandableSettingsSectionCard(
                section = SettingsExpandableSection.BACKUP,
                badgeText = if (lastBackupMs > 0) friendlyDate(lastBackupMs) else "Never saved",
                isExpanded = isExpanded,
                onToggleExpand = { expandedMap[SettingsExpandableSection.BACKUP] = !isExpanded },
                testTag = "settings_section_backup"
            ) {
                BackupCard(
                    lastBackupMs = lastBackupMs,
                    onWriteBackup = onWriteBackup,
                    onReadBackup = onReadBackup
                )
            }
        }

        if (shownSection == null || shownSection == SettingsExpandableSection.SERVER_HUB) item {
            val isExpanded = expandedMap[SettingsExpandableSection.SERVER_HUB] == true
            ExpandableSettingsSectionCard(
                section = SettingsExpandableSection.SERVER_HUB,
                badgeText = activeServer.name,
                isExpanded = isExpanded,
                onToggleExpand = {
                    expandedMap[SettingsExpandableSection.SERVER_HUB] = !isExpanded
                },
                testTag = "settings_section_server"
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (castSupported) CastSettingsCard(
                        enabled = settings.castEnabled,
                        onSetEnabled = onSetCastEnabled
                    )
                    ListenBrainzCard(
                        state = listenBrainz,
                        onSignIn = onListenBrainzSignIn,
                        onSignOut = onListenBrainzSignOut,
                        onSetEnabled = onSetListenBrainzEnabled
                    )
                    // The server in use shows once: in the list below when it's there.
                    if (servers.none { it.id == activeServer.id }) Surface(
                        shape = cornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeServer.name,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = activeServer.baseUrl,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                }
                            }

                            val diag = pingDiagnostic?.takeIf { it.showsWith(activeServer) }
                            if (diag != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = diag.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (diag.success) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    servers.forEach { srv ->
                        val isCurrent = srv.id == activeServer.id
                        SpringPressableSurface(
                            onClick = { onActivateServer(srv) },
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("server_node_${srv.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Dns,
                                    contentDescription = null,
                                    tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = srv.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${srv.baseUrl} • user: ${srv.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LocalContentColor.current.copy(alpha = 0.78f)
                                    )
                                    // Only the result about this source: a switch still under way keeps
                                    // the previous source's result, and that's not about this row.
                                    val diag = pingDiagnostic?.takeIf { it.isAbout(srv) }
                                    if (diag != null) {
                                        Text(
                                            text = diag.statusMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (diag.success) LocalContentColor.current else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                                if (isCurrent && isSyncing) {
                                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                                } else if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "In use",
                                        tint = LocalContentColor.current
                                    )
                                } else if (OndaluneRepository.isCompanion(srv)) {
                                    // YouTube Music joins the server in use; it's in the library too.
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "In your library",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    MusicFoldersCard(musicFolders)

                    BackgroundScanCard(musicFolders)

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                    Text(
                        text = "Connect a server",
                        style = MaterialTheme.typography.titleMedium
                    )

                    ServerTypePicker(serverType) { serverType = it }

                    if (serverType == SourceType.YOUTUBE_MUSIC) YouTubeMusic.SignInButton { cookies ->
                        onTestAndSaveServer(
                            "YouTube Music", YouTubeMusic.BASE_URL, "youtube", cookies, false,
                            activeServer.transcodeFormat, activeServer.maxBitRate, SourceType.YOUTUBE_MUSIC
                        )
                    }

                    if (serverType != SourceType.YOUTUBE_MUSIC) {
                    OutlinedTextField(
                        value = serverName,
                        onValueChange = { serverName = it },
                        label = { Text("Server name (e.g. Home Navidrome)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_name_input")
                    )

                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("Server address (https://...)") },
                        singleLine = true,
                        supportingText = if (serverUrl.trim().startsWith("http://", ignoreCase = true)) {
                            { Text("Plain HTTP isn't encrypted. Fine on your home network; use https:// over the internet.") }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_url_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("server_username_input")
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password / Token") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("server_password_input")
                        )
                    }

                    // Jellyfin signs in with a password; only Subsonic has the token option.
                    if (serverType == SourceType.SUBSONIC) Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Secure sign-in (token)",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "Standard OpenSubsonic v1.16.1 authentication",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = useTokenAuth,
                            onCheckedChange = { useTokenAuth = it },
                            modifier = Modifier.testTag("token_auth_switch")
                        )
                    }

                    Button(
                        onClick = {
                            onTestAndSaveServer(
                                serverName,
                                serverUrl,
                                username,
                                password,
                                useTokenAuth,
                                activeServer.transcodeFormat,
                                activeServer.maxBitRate,
                                serverType
                            )
                        },
                        enabled = serverUrl.length > 8 && username.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("test_and_save_server_button")
                    ) {
                        Icon(Icons.Filled.Speed, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Connect ${serverType.label} server")
                    }
                    }
                }
            }
        }

        if (shownSection == null) item {
            Spacer(modifier = Modifier.height(12.dp))
            SupportDeveloperCard()
            Spacer(modifier = Modifier.height(12.dp))
            if (BuildConfig.SELF_UPDATE) UpdatesCard(
                available = availableUpdate,
                status = updateCheckStatus,
                autoCheck = settings.checkForUpdates,
                onCheckNow = onCheckForUpdatesNow,
                onView = onViewUpdate,
                onSetAutoCheck = onSetCheckForUpdates,
                notify = settings.updateNotifications,
                onSetNotify = onSetUpdateNotifications,
                prereleases = settings.updatePrereleases,
                onSetPrereleases = onSetUpdatePrereleases,
                previous = previousVersion,
                onGoBack = onGoBackVersion,
                onAllVersions = onAllVersions
            )
            Spacer(modifier = Modifier.height(12.dp))
            val version = io.github.roggzuay.ondalune.ui.components.majorMinor(BuildConfig.VERSION_NAME)
            if (io.github.roggzuay.ondalune.ui.components.newsOf(version) != null) {
                io.github.roggzuay.ondalune.ui.components.WhatsNewRow(version, onShowWhatsNew)
                Spacer(modifier = Modifier.height(12.dp))
            }
            io.github.roggzuay.ondalune.ui.components.ReportProblemRow()
            Spacer(modifier = Modifier.height(12.dp))
            AboutLicencesRow()
            Spacer(modifier = Modifier.height(12.dp))
            PrivacyPolicyRow()
        }

        // Restore Default Appearance & DSP Settings (Preserves Servers & Library)
        if (shownSection == null) item {
            Spacer(modifier = Modifier.height(12.dp))
            SpringPressableSurface(
                onClick = onRestoreDefaults,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                cornerRadius = 22.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("restore_defaults_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Restore default settings",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(160.dp)) }
    }
    }
    }

    if (tablet) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(380.dp).fillMaxHeight()) { settingsPage(null) }
            AnimatedContent(
                targetState = tabletDetail,
                transitionSpec = { fadeIn(tween(210, delayMillis = 60)).togetherWith(fadeOut(tween(90))) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                contentAlignment = Alignment.TopCenter,
                label = "settingsDetail"
            ) { section ->
                Box(Modifier.widthIn(max = 720.dp).fillMaxHeight()) { settingsPage(section) }
            }
        }
    } else {
        AnimatedContent(
            targetState = openSection,
            transitionSpec = {
                val forward = targetState != null
                val slide = tween<IntOffset>(300, easing = FastOutSlowInEasing)
                (slideInHorizontally(slide) { if (forward) it / 8 else -it / 8 } + fadeIn(tween(210, delayMillis = 90)))
                    .togetherWith(slideOutHorizontally(slide) { if (forward) -it / 8 else it / 8 } + fadeOut(tween(90)))
            },
            label = "settingsPage"
        ) { shownSection -> settingsPage(shownSection) }
    }
}

/** [selected]: on a tablet, the category shown beside the list, highlighted in it. */
private class SettingsPageState(
    val open: SettingsExpandableSection?,
    val onOpen: (SettingsExpandableSection?) -> Unit,
    val selected: SettingsExpandableSection? = null
)

private val LocalSettingsPage = compositionLocalOf { SettingsPageState(null, {}) }

/**
 * Expandable List Section Card used in Settings:
 * Presents each settings group as a clean list item row with an animated chevron and
 * smoothly expands/collapses its inner settings controls when tapped.
 */
@Composable
private fun ExpandableSettingsSectionCard(
    section: SettingsExpandableSection,
    @Suppress("UNUSED_PARAMETER") badgeText: String,
    @Suppress("UNUSED_PARAMETER") isExpanded: Boolean,
    @Suppress("UNUSED_PARAMETER") onToggleExpand: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val page = LocalSettingsPage.current
    if (page.open == section) {
        // Opened as its own page: just the controls, on one quiet surface.
        Surface(
            shape = cornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth().testTag(testTag)
        ) {
            Box(modifier = Modifier.padding(16.dp)) { content() }
        }
        return
    }

    // Root list: one compact row per category, grouped into a single rounded block.
    val first = section == SettingsExpandableSection.entries.first()
    val last = section == SettingsExpandableSection.entries.last()
    val big = 24.dp * LocalCornerScale.current
    val small = 6.dp * LocalCornerScale.current
    Surface(
        onClick = { page.onOpen(section) },
        shape = RoundedCornerShape(
            topStart = if (first) big else small, topEnd = if (first) big else small,
            bottomStart = if (last) big else small, bottomEnd = if (last) big else small
        ),
        color = if (page.selected == section) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag("${testTag}_header"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(section.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = section.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = section.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    // The list beside an open category is narrow, and has the height for two.
                    maxLines = if (page.selected != null && isTabletDevice()) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SettingsStepRow(number: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "$number.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
internal fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

/**
 * Material 3 Expressive Swipe-Down-to-Dismiss Modal Container.
 * Allows users to slide down from the top drag handle/header OR pull down when the inner
 * LazyColumn is at the top of its scroll to intuitively dismiss any modal sheet.
 */
@Composable
internal fun SwipeDownDismissModalContainer(
    onClose: () -> Unit,
    testTag: String,
    containerColor: Color = MaterialTheme.colorScheme.background,
    content: @Composable () -> Unit
) {
    var verticalDragOffset by remember { mutableFloatStateOf(0f) }
    val animatedDragOffset by animateFloatAsState(
        targetValue = verticalDragOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "modalSwipeOffset"
    )

    val nestedScrollConnection = remember(onClose) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (verticalDragOffset > 0f && available.y < 0f) {
                    val consumed = available.y.coerceAtLeast(-verticalDragOffset)
                    verticalDragOffset = (verticalDragOffset + consumed).coerceAtLeast(0f)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f) {
                    verticalDragOffset = (verticalDragOffset + available.y * 0.85f).coerceIn(0f, 800f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (verticalDragOffset > 115f || (verticalDragOffset > 45f && available.y > 900f)) {
                    verticalDragOffset = 0f
                    onClose()
                    return available
                }
                verticalDragOffset = 0f
                return Velocity.Zero
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = animatedDragOffset
            }
            .nestedScroll(nestedScrollConnection)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (verticalDragOffset > 115f) {
                            verticalDragOffset = 0f
                            onClose()
                        } else {
                            verticalDragOffset = 0f
                        }
                    },
                    onDragCancel = {
                        verticalDragOffset = 0f
                    },
                    onVerticalDrag = { _, dragAmount ->
                        val next = verticalDragOffset + dragAmount
                        verticalDragOffset = next.coerceIn(0f, 800f)
                    }
                )
            }
            .testTag(testTag),
        color = containerColor,
        shape = RoundedCornerShape(
            topStart = if (animatedDragOffset > 4f) 32.dp else 0.dp,
            topEnd = if (animatedDragOffset > 4f) 32.dp else 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 600.dp)
        ) {
            // Top Swipe-Down Handle Pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onClose() }
                    .padding(top = 10.dp, bottom = 4.dp)
                    .testTag("${testTag}_drag_handle"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 46.dp, height = 5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                )
            }
            content()
        }
    }
}

/**
 * Speed (0.80x..2.00x) & Dynamic Pitch Correction Modal Sheet.
 */
/** The tempo under the speed: the real BPM at this speed, or that it is being measured. */
@Composable
private fun TempoReadout(tempo: TempoInfo, speed: Float) {
    val style = MaterialTheme.typography.labelSmall
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    when (tempo) {
        is TempoInfo.Known -> Text("${(tempo.bpm * speed).roundToInt()} BPM", style = style, color = color)
        TempoInfo.Analysing -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Analysing this song's tempo" }
        ) {
            CircularProgressIndicator(modifier = Modifier.size(10.dp), strokeWidth = 1.5.dp, color = color)
            Text("Analysing tempo…", style = style, color = color)
        }
        TempoInfo.Queued -> Text("Tempo analysis queued", style = style, color = color)
        TempoInfo.Unknown -> Unit
    }
}

/**
 * "Save this sound?" — shown inside the Speed & Pitch sheet once the song's sound has been
 * changed. It never saves anything by itself, and "Not now" holds until the next song.
 */
@Composable
private fun SaveSoundCard(
    summary: String,
    trackTitle: String,
    albumTitle: String,
    onSaveForTrack: () -> Unit,
    onSaveForAlbum: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = cornerShape(26.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("save_sound_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Save this sound for \u201c$trackTitle\u201d?",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onSaveForTrack,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_sound_for_track")
                ) { Text("Save for this song") }
                TextButton(
                    onClick = onDismiss,
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    modifier = Modifier.testTag("dismiss_sound_save")
                ) { Text("Not now") }
            }
            if (albumTitle.isNotEmpty()) TextButton(
                onClick = onSaveForAlbum,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .testTag("save_sound_for_album")
            ) { Text("Save for all of \u201c$albumTitle\u201d") }
        }
    }
}

@Composable
fun SpeedPitchStudioModal(
    state: SpeedPitchState,
    reverbState: ReverbState = ReverbState(),
    /** The sound to offer to save, or null when nothing has been changed for this song. */
    pendingSave: io.github.roggzuay.ondalune.data.model.SoundSnapshot? = null,
    /** The playing song and its album, for the save card's wording. */
    saveTrackTitle: String = "",
    saveAlbumTitle: String = "",
    onSaveSoundForTrack: () -> Unit = {},
    onSaveSoundForAlbum: () -> Unit = {},
    onDismissSoundSave: () -> Unit = {},
    /** The playing song's tempo, when it is actually known; nothing is shown otherwise. */
    tempo: TempoInfo = TempoInfo.Unknown,
    onSetSpeed: (Float) -> Unit,
    onSetPitchMode: (PitchCorrectionMode) -> Unit,
    onSetIndependentSemitones: (Float) -> Unit,
    onSetIndependentPitchRatio: (Float) -> Unit,
    onSetReverbEnabled: (Boolean) -> Unit = {},
    onSelectReverbPreset: (ReverbPreset) -> Unit = {},
    onSetReverbWetDryMix: (Float) -> Unit = {},
    onSetReverbRoomSize: (Float) -> Unit = {},
    onSetReverbDecay: (Float) -> Unit = {},
    onSetReverbDamping: (Float) -> Unit = {},
    onResetReverb: () -> Unit = {},
    onReset: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val speedPresets = listOf(0.80f, 0.90f, 1.00f, 1.10f, 1.25f, 1.50f, 1.75f, 2.00f)

    SwipeDownDismissModalContainer(
        onClose = onClose,
        testTag = "speed_pitch_studio_modal",
        containerColor = MaterialTheme.colorScheme.background
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Speed & Dynamic Pitch DSP",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Studio-precision time-stretch & varispeed engine",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveBounceIconButton(
                    onClick = onReset,
                    size = 48.dp,
                    modifier = Modifier.testTag("reset_speed_pitch_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reset to 1.0x")
                }
                ExpressiveBounceIconButton(
                    onClick = onClose,
                    size = 48.dp,
                    modifier = Modifier.testTag("close_speed_pitch_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
                // Live Telemetry Readout Card
                item {
                    Surface(
                        shape = cornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "SPEED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2fx", state.speed),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TempoReadout(tempo, state.speed)
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "EFFECTIVE PITCH",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%.2fx", state.effectivePitch),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = String.format(Locale.US, "%+.2f semitones", state.effectiveSemitones),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Save this sound: appears between the readout and the speed card, once the
                // song's sound has actually been changed, and goes away when it is saved or waved off.
                item {
                    AnimatedVisibility(
                        visible = pendingSave != null && saveTrackTitle.isNotEmpty(),
                        enter = expandVertically(animationSpec = tween(260, easing = FastOutSlowInEasing)) + fadeIn(tween(220)),
                        exit = shrinkVertically(animationSpec = tween(200)) + fadeOut(tween(140))
                    ) {
                        SaveSoundCard(
                            summary = pendingSave?.summary.orEmpty(),
                            trackTitle = saveTrackTitle,
                            albumTitle = saveAlbumTitle,
                            onSaveForTrack = onSaveSoundForTrack,
                            onSaveForAlbum = onSaveSoundForAlbum,
                            onDismiss = onDismissSoundSave
                        )
                    }
                }

                // Speed Control Card (0.80x .. 2.00x)
                item {
                    Surface(
                        shape = cornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Playback Speed (0.80x – 2.00x)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExpressiveBounceIconButton(
                                        onClick = { onSetSpeed(state.speed - 0.05f) },
                                        size = 38.dp,
                                        modifier = Modifier.testTag("speed_minus_button")
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "-0.05x", modifier = Modifier.size(18.dp))
                                    }
                                    ExpressiveBounceIconButton(
                                        onClick = { onSetSpeed(state.speed + 0.05f) },
                                        size = 38.dp,
                                        modifier = Modifier.testTag("speed_plus_button")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "+0.05x", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Slider(
                                value = state.speed,
                                onValueChange = onSetSpeed,
                                valueRange = 0.80f..2.00f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("speed_slider")
                            )

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(speedPresets) { preset ->
                                    val selected = kotlin.math.abs(state.speed - preset) < 0.01f
                                    SpringPressableSurface(
                                        onClick = { onSetSpeed(preset) },
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        cornerRadius = 14.dp,
                                        modifier = Modifier.testTag("speed_preset_${preset}")
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.2fx", preset),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Dynamic Pitch Correction Modes (Architecture)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Dynamic Pitch Correction Mode",
                            style = MaterialTheme.typography.titleLarge
                        )
                        PitchCorrectionMode.entries.forEach { mode ->
                            val selected = state.pitchMode == mode
                            SpringPressableSurface(
                                onClick = { onSetPitchMode(mode) },
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                cornerRadius = 22.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pitch_mode_${mode.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        tint = if (selected) LocalContentColor.current else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = mode.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LocalContentColor.current.copy(alpha = 0.78f)
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = LocalContentColor.current
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Independent Semitone & Concert Pitch Card
                item {
                    Surface(
                        shape = cornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Semitone & Concert Pitch Shift",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "Current Shift: %+.2f semitones (%.3fx)",
                                            state.effectiveSemitones,
                                            state.effectivePitch
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExpressiveBounceIconButton(
                                        onClick = { onSetIndependentSemitones(state.effectiveSemitones - 1f) },
                                        size = 38.dp
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "-1 semitone", modifier = Modifier.size(18.dp))
                                    }
                                    ExpressiveBounceIconButton(
                                        onClick = { onSetIndependentSemitones(state.effectiveSemitones + 1f) },
                                        size = 38.dp
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "+1 semitone", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Slider(
                                value = state.effectiveSemitones.coerceIn(-12f, 12f),
                                onValueChange = { onSetIndependentSemitones(it) },
                                valueRange = -12f..12f,
                                steps = 23,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SpringPressableSurface(
                                    onClick = { onSetIndependentPitchRatio(432f / 440f) },
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                        Text("432 Hz Natural (-0.32 st)", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                SpringPressableSurface(
                                    onClick = { onSetIndependentSemitones(0f) },
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                                        Text("440 Hz Standard (0 st)", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Studio Reverb DSP Engine Card (Simultaneous with Speed & Dynamic Pitch)
                item {
                    Surface(
                        shape = cornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reverb_dsp_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Live Studio Reverb DSP",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (reverbState.isActivelyProcessing) {
                                            "${reverbState.preset.label} • ${(reverbState.wetDryMix * 100).roundToInt()}% Wet • Room ${(reverbState.roomSize * 100).roundToInt()}%"
                                        } else {
                                            "Clean Dry Signal (Zero DSP coloration)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (reverbState.isActivelyProcessing) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                                Switch(
                                    checked = reverbState.enabled,
                                    onCheckedChange = onSetReverbEnabled,
                                    modifier = Modifier.testTag("reverb_enable_switch")
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ReverbPreset.entries) { preset ->
                                    val selected = reverbState.preset == preset
                                    SpringPressableSurface(
                                        onClick = { onSelectReverbPreset(preset) },
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                        cornerRadius = 14.dp,
                                        modifier = Modifier.testTag("reverb_preset_${preset.name.lowercase()}")
                                    ) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Wet / Dry Mix", style = MaterialTheme.typography.labelMedium)
                                    Text("${(reverbState.wetDryMix * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = reverbState.wetDryMix,
                                    onValueChange = onSetReverbWetDryMix,
                                    valueRange = 0f..1f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reverb_wet_dry_slider")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Room Size", style = MaterialTheme.typography.labelMedium)
                                    Text("${(reverbState.roomSize * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = reverbState.roomSize,
                                    onValueChange = onSetReverbRoomSize,
                                    valueRange = 0f..1f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reverb_room_size_slider")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Decay Time (RT60)", style = MaterialTheme.typography.labelMedium)
                                    Text("${(reverbState.decay * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = reverbState.decay,
                                    onValueChange = onSetReverbDecay,
                                    valueRange = 0f..1f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reverb_decay_slider")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("High-Frequency Damping", style = MaterialTheme.typography.labelMedium)
                                    Text("${(reverbState.damping * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = reverbState.damping,
                                    onValueChange = onSetReverbDamping,
                                    valueRange = 0f..1f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("reverb_damping_slider")
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(40.dp)) }
            }
        }
}

/**
 * Full-Screen Opaque Sleep Timer Modal Sheet with Swipe-Down-to-Close.
 * Supports stopping playback after a specified duration (5..120 min) OR at the end of the current track.
 */
@Composable
fun SleepTimerModal(
    state: SleepTimerState,
    currentTrackTitle: String,
    onStartDuration: (Int, Boolean, Boolean) -> Unit,
    onStartEndOfTrack: () -> Unit,
    onAddFiveMinutes: () -> Unit,
    onUpdateOptions: (Boolean, Boolean) -> Unit,
    onCancel: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var customMinutes by remember { mutableFloatStateOf(state.totalDurationMinutes.toFloat().coerceIn(5f, 120f)) }

    SwipeDownDismissModalContainer(
        onClose = onClose,
        testTag = "sleep_timer_modal",
        containerColor = MaterialTheme.colorScheme.background
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Bedtime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Sleep Timer",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "Slide down anywhere to close • Auto-pause playback",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ExpressiveBounceIconButton(
                onClick = onClose,
                size = 48.dp,
                modifier = Modifier.testTag("close_sleep_timer_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close Sleep Timer")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
                // Active Status Banner
                item {
                    Surface(
                        shape = cornerShape(28.dp),
                        color = if (state.isActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (state.isActive) "SLEEP TIMER ACTIVE" else "SLEEP TIMER INACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = state.statusBadgeText,
                                style = MaterialTheme.typography.displaySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (state.isActive) {
                                Text(
                                    text = if (state.stopAtEndOfCurrentTrack || state.waitingForTrackEnd) {
                                        "Stopping after \"$currentTrackTitle\" finishes"
                                    } else {
                                        "Playback will gently pause when countdown reaches 0:00"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LocalContentColor.current.copy(alpha = 0.78f)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SpringPressableSurface(
                                        onClick = onAddFiveMinutes,
                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        cornerRadius = 16.dp,
                                        modifier = Modifier.testTag("sleep_add_5_min_button")
                                    ) {
                                        Text(
                                            text = "+5 Minutes",
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                        )
                                    }
                                    SpringPressableSurface(
                                        onClick = onCancel,
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        cornerRadius = 16.dp,
                                        modifier = Modifier.testTag("sleep_cancel_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.TimerOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Cancel Timer",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Mode 1: Stop at End of Current Track
                item {
                    SpringPressableSurface(
                        onClick = onStartEndOfTrack,
                        color = if (state.isActive && state.stopAtEndOfCurrentTrack) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        cornerRadius = 24.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sleep_end_of_track_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = LocalContentColor.current
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Stop at End of Current Track",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Finish playing \"$currentTrackTitle\" and pause before the next track starts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LocalContentColor.current.copy(alpha = 0.78f)
                                )
                            }
                            if (state.isActive && state.stopAtEndOfCurrentTrack) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = LocalContentColor.current
                                )
                            }
                        }
                    }
                }

                // Mode 2: Quick Duration Presets
                item {
                    Surface(
                        shape = cornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Quick Duration Presets",
                                style = MaterialTheme.typography.titleMedium
                            )

                            val presetRows = listOf(
                                listOf(5, 15, 30),
                                listOf(45, 60, 90)
                            )
                            presetRows.forEach { rowMins ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowMins.forEach { mins ->
                                        val active = state.isActive && !state.stopAtEndOfCurrentTrack && state.totalDurationMinutes == mins
                                        SpringPressableSurface(
                                            onClick = {
                                                customMinutes = mins.toFloat()
                                                onStartDuration(mins, state.finishLastTrackOnExpiry, state.gentleFadeOut)
                                            },
                                            color = if (active) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            cornerRadius = 18.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("sleep_preset_${mins}m")
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                                Text(
                                                    text = "$mins min",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Custom Duration Slider
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Custom Duration: ${customMinutes.roundToInt()} min",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                SpringPressableSurface(
                                    onClick = {
                                        onStartDuration(
                                            customMinutes.roundToInt(),
                                            state.finishLastTrackOnExpiry,
                                            state.gentleFadeOut
                                        )
                                    },
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    cornerRadius = 14.dp
                                ) {
                                    Text(
                                        text = "Start ${customMinutes.roundToInt()}m Timer",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            Slider(
                                value = customMinutes,
                                onValueChange = { customMinutes = it },
                                valueRange = 1f..120f,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Sleep Timer Options
                item {
                    Surface(
                        shape = cornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SettingsToggleRow(
                                title = "Finish Current Track When Timer Ends",
                                subtitle = "Wait for the active track to complete instead of cutting off mid-song",
                                checked = state.finishLastTrackOnExpiry,
                                onCheckedChange = { onUpdateOptions(it, state.gentleFadeOut) },
                                testTag = "toggle_sleep_finish_track"
                            )

                            SettingsToggleRow(
                                title = "Gentle 10-Second Volume Fade-Out",
                                subtitle = "Smoothly attenuate audio output during the final seconds of the countdown",
                                checked = state.gentleFadeOut,
                                onCheckedChange = { onUpdateOptions(state.finishLastTrackOnExpiry, it) },
                                testTag = "toggle_sleep_fade_out"
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(40.dp)) }
            }
        }
}

/**
 * Your own equalizer curves: shape the five bands, give the shape a name, and it waits here.
 */
@Composable
private fun SavedCurvesCard(
    curves: List<io.github.roggzuay.ondalune.ui.viewmodel.EqCurve>,
    bands: List<Float>,
    onSaveCurve: (String) -> Unit,
    onApplyCurve: (io.github.roggzuay.ondalune.ui.viewmodel.EqCurve) -> Unit,
    onDeleteCurve: (String) -> Unit
) {
    var naming by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val flat = bands.all { kotlin.math.abs(it) < 0.05f }

    Surface(
        shape = cornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().testTag("saved_curves_card")
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Your curves", style = MaterialTheme.typography.titleMedium)
            if (curves.isEmpty() && !naming) Text(
                text = "Move the bands above into a shape you like, then keep it here under a name.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (curves.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(curves) { curve ->
                    FilterChip(
                        selected = curve.bandsDb == bands,
                        onClick = { onApplyCurve(curve) },
                        label = { Text(curve.name) },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Delete ${curve.name}",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onDeleteCurve(curve.name) }
                            )
                        },
                        modifier = Modifier.testTag("eq_curve_${curve.name}")
                    )
                }
            }
            if (naming) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(28) },
                    label = { Text("Name this curve") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("eq_curve_name")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onSaveCurve(name)
                            name = ""
                            naming = false
                        },
                        enabled = name.isNotBlank(),
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.testTag("eq_curve_confirm")
                    ) { Text("Keep it") }
                    TextButton(
                        onClick = { naming = false; name = "" },
                        shapes = ButtonDefaults.shapes()
                    ) { Text("Cancel") }
                }
            } else {
                FilledTonalButton(
                    onClick = { naming = true },
                    enabled = !flat,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.testTag("eq_curve_save")
                ) { Text(if (flat) "Move a band first" else "Save this curve") }
            }
        }
    }
}

/**
 * Headphone crossfeed: a little of each side sent to the other ear, so hard-panned records stop
 * splitting your head in two.
 */
@Composable
private fun CrossfeedCard(crossfeed: CrossfeedLevel, onSetCrossfeed: (CrossfeedLevel) -> Unit) {
    Surface(
        shape = cornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().testTag("crossfeed_card")
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Headphone crossfeed", style = MaterialTheme.typography.titleMedium)
            Text(
                text = crossfeed.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(CrossfeedLevel.entries) { level ->
                    FilterChip(
                        selected = level == crossfeed,
                        onClick = { onSetCrossfeed(level) },
                        label = { Text(level.label) },
                        modifier = Modifier.testTag("crossfeed_${level.name}")
                    )
                }
            }
            Text(
                text = "For headphones. On speakers it does nothing worth hearing, so leave it off there.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Vinyl mode: a record under the music. The platter drifts, the groove hisses, the needle lands
 * with a pop at the start of every song.
 */
@Composable
private fun VinylCard(mode: VinylMode, onSetMode: (VinylMode) -> Unit) {
    Surface(
        shape = cornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth().testTag("vinyl_card")
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Vinyl", style = MaterialTheme.typography.titleMedium)
            Text(
                text = mode.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(VinylMode.entries) { level ->
                    FilterChip(
                        selected = level == mode,
                        onClick = { onSetMode(level) },
                        label = { Text(level.label) },
                        modifier = Modifier.testTag("vinyl_${level.name}")
                    )
                }
            }
            if (mode != VinylMode.OFF) Text(
                text = "The needle lands at the start of every song, and neither the deepest bass " +
                    "nor the last of the top survives the cut.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Casting, in Settings. Off until you ask for it.
 *
 * Looking for a Cast device means Google Play services sending messages around your network to
 * see what is on it. Ondalune will not do that behind your back on a phone whose owner chose this
 * app partly because it keeps to itself, so the switch is off until you turn it on, and the card
 * says what turning it on does.
 */
@Composable
private fun CastSettingsCard(enabled: Boolean, onSetEnabled: (Boolean) -> Unit) {
    Surface(
        shape = cornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().testTag("cast_settings_card")
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Play on another device", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Chromecast, a speaker or a TV on your network",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onSetEnabled,
                    modifier = Modifier.testTag("toggle_cast")
                )
            }
            Text(
                text = "On, Google Play services looks around your network for devices, and a Cast " +
                    "button appears in the player. Off, none of that happens at all.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "A device plays the song from your server itself, so the speed, pitch, " +
                    "reverb and equalizer stay on this $deviceWord while it does. Music stored on this " +
                    "$deviceWord cannot be cast at all.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "New, and not yet tried on every kind of device. If a device never finishes " +
                    "connecting, turning this off costs you nothing else.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

/**
 * Full-screen Opaque Sonic Lab Modal Sheet.
 */
@Composable
fun SonicLabModalOverlay(
    liveSound: io.github.roggzuay.ondalune.data.recipe.RecipeSound = io.github.roggzuay.ondalune.data.recipe.RecipeSound(),
    tempoBpm: Float? = null,
    effectsAvailable: Boolean = true,
    onUpdateLiveSound: ((io.github.roggzuay.ondalune.data.recipe.RecipeSound) -> io.github.roggzuay.ondalune.data.recipe.RecipeSound) -> Unit = {},
    moodMixes: List<LibraryMix>,
    songAnalysisOn: Boolean,
    activePreset: EqualizerPreset,
    customBandsDb: List<Float>,
    bassDb: Float = 0f,
    trebleDb: Float = 0f,
    onUpdateBass: (Float) -> Unit = {},
    onUpdateTreble: (Float) -> Unit = {},
    /** Curves you shaped and named yourself. */
    savedEqCurves: List<io.github.roggzuay.ondalune.ui.viewmodel.EqCurve> = emptyList(),
    onSaveEqCurve: (String) -> Unit = {},
    onApplyEqCurve: (io.github.roggzuay.ondalune.ui.viewmodel.EqCurve) -> Unit = {},
    onDeleteEqCurve: (String) -> Unit = {},
    crossfeed: CrossfeedLevel = CrossfeedLevel.OFF,
    onSetCrossfeed: (CrossfeedLevel) -> Unit = {},
    vinylMode: VinylMode = VinylMode.OFF,
    onSetVinylMode: (VinylMode) -> Unit = {},
    /** The quality set for the network the phone is on now ([onMobileData]). */
    streamQuality: StreamQuality,
    onMobileData: Boolean,
    onSetStreamQuality: (StreamQuality) -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onUpdateBand: (Int, Float) -> Unit,
    onPlayMix: (LibraryMix) -> Unit,
    onEnableSongAnalysis: () -> Unit,
    onClose: () -> Unit,
    startAtEffects: Boolean = false
) {
    BackHandler(onBack = onClose)
    val bandLabels = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

    SwipeDownDismissModalContainer(
        onClose = onClose,
        testTag = "sonic_lab_modal_sheet",
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Equalizer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Equalizer & Bitrate Performance",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "5-Band Parametric Equalizer & OpenSubsonic Stream Bitrate",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            ExpressiveBounceIconButton(
                onClick = onClose,
                size = 48.dp,
                modifier = Modifier.testTag("close_sonic_lab_button")
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close Equalizer")
            }
        }

        LazyColumn(
            state = rememberLazyListState(initialFirstVisibleItemIndex = if (startAtEffects) 3 else 0),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
                // Bitrate & Streaming Performance Quick Selector
                item {
                    Surface(
                        shape = cornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Bitrate & Streaming Performance",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (onMobileData) "On mobile data now" else "On Wi-Fi now",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = streamQuality.badge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            LazyRow(
                                state = rememberLazyListState(StreamQualities.indexOf(streamQuality).coerceAtLeast(0)),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(StreamQualities) { quality ->
                                    val selected = streamQuality == quality
                                    SpringPressableSurface(
                                        onClick = { onSetStreamQuality(quality) },
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainer
                                        },
                                        cornerRadius = 18.dp,
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        ) {
                                            Text(
                                                text = quality.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        shape = cornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Frequency Response Curve",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = activePreset.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            EqResponseCurveCanvas(
                                bandsDb = customBandsDb,
                                bassDb = bassDb,
                                trebleDb = trebleDb,
                                primaryColor = MaterialTheme.colorScheme.primary,
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            customBandsDb.forEachIndexed { idx, dbValue ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = bandLabels[idx],
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(56.dp)
                                    )
                                    // Moves only from its handle, so scrolling the sheet past it can't.
                                    io.github.roggzuay.ondalune.ui.components.ThumbSlider(
                                        value = dbValue,
                                        onValueChange = { onUpdateBand(idx, it) },
                                        valueRange = -12f..12f,
                                        modifier = Modifier.weight(1f).semantics {
                                            contentDescription = "${bandLabels[idx]} gain"
                                        }
                                    )
                                    Text(
                                        text = "%+.1f dB".format(dbValue),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(58.dp)
                                    )
                                }
                            }
                            listOf(Triple("Bass", bassDb, onUpdateBass), Triple("Treble", trebleDb, onUpdateTreble)).forEach { (label, value, update) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(56.dp))
                                    io.github.roggzuay.ondalune.ui.components.ThumbSlider(value = value, onValueChange = update, valueRange = -12f..12f,
                                        modifier = Modifier.weight(1f).testTag("eq_${label.lowercase()}_slider").semantics {
                                            contentDescription = "$label gain"
                                        })
                                    Text("%+.1f dB".format(value), style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(58.dp))
                                }
                            }
                        }
                    }
                }

                // Your own curves, and the crossfeed, under the bands they belong with.
                item {
                    SavedCurvesCard(
                        curves = savedEqCurves,
                        bands = customBandsDb,
                        onSaveCurve = onSaveEqCurve,
                        onApplyCurve = onApplyEqCurve,
                        onDeleteCurve = onDeleteEqCurve
                    )
                }

                item {
                    if (effectsAvailable) {
                        io.github.roggzuay.ondalune.ui.screens.sound.EffectsPanel(liveSound, tempoBpm, onUpdateLiveSound)
                    } else {
                        Text(
                            "These effects need Ondalune’s sound engine. Casting, Dolby passthrough and the compatibility player use their own audio processing.",
                            modifier = Modifier.testTag("effects_unavailable_note"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    CrossfeedCard(crossfeed = crossfeed, onSetCrossfeed = onSetCrossfeed)
                }

                item {
                    VinylCard(mode = vinylMode, onSetMode = onSetVinylMode)
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Studio Acoustic Profiles",
                            style = MaterialTheme.typography.titleLarge
                        )
                        EqualizerPreset.entries.forEach { preset ->
                            val selected = preset == activePreset
                            SpringPressableSurface(
                                onClick = { onSelectPreset(preset) },
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                cornerRadius = 22.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("eq_preset_${preset.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = null,
                                        tint = if (selected) LocalContentColor.current else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = preset.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = LocalContentColor.current.copy(alpha = 0.78f)
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = LocalContentColor.current
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    MoodMixesPanel(
                        moodMixes = moodMixes,
                        songAnalysisOn = songAnalysisOn,
                        onPlayMix = { onPlayMix(it); onClose() },
                        onEnableSongAnalysis = onEnableSongAnalysis
                    )
                }

                item { Spacer(modifier = Modifier.height(40.dp)) }
            }
        }
}

/**
 * Mood mixes made by song analysis (Upbeat, Calm). With analysis off, one card offers to switch it
 * on; with it on but too few songs analysed yet, a line says the mixes are on their way.
 */
@Composable
private fun MoodMixesPanel(
    moodMixes: List<LibraryMix>,
    songAnalysisOn: Boolean,
    onPlayMix: (LibraryMix) -> Unit,
    onEnableSongAnalysis: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(text = "Mood mixes", style = MaterialTheme.typography.titleLarge)
        when {
            !songAnalysisOn -> SpringPressableSurface(
                onClick = onEnableSongAnalysis,
                color = MaterialTheme.colorScheme.secondaryContainer,
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth().testTag("mood_mix_enable_analysis")
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Get mood mixes", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Turn on song analysis to sort the songs on this $deviceWord into upbeat and calm. It runs on this $deviceWord, and nothing is uploaded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            moodMixes.isEmpty() -> Text(
                "Mood mixes appear once enough songs on this $deviceWord are analysed. Downloading more songs, or adding the $deviceWord's own music, gets them sooner.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            else -> Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                moodMixes.forEachIndexed { i, mix ->
                    val container = if (i % 2 == 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer
                    SpringPressableSurface(
                        onClick = { onPlayMix(mix) },
                        color = container,
                        cornerRadius = 24.dp,
                        modifier = Modifier.weight(1f).testTag("mood_mix_${mix.key.substringAfter(':')}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            MixCollage(mix.covers, Modifier.fillMaxWidth().aspectRatio(1f))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(mix.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${countOf(mix.tracks.size, "song")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/** OpenSubsonic or Jellyfin (and YouTube Music in the GitHub build), for the add-server forms. */
@Composable
private fun ServerTypePicker(selected: SourceType, onSelect: (SourceType) -> Unit) {
    val types = listOfNotNull(
        SourceType.SUBSONIC,
        SourceType.JELLYFIN,
        SourceType.YOUTUBE_MUSIC.takeIf { YouTubeMusic.AVAILABLE }
    )
    io.github.roggzuay.ondalune.ui.components.MusicSourcePicker(selected, types, onSelect)
}

@Composable
private fun EqResponseCurveCanvas(
    bandsDb: List<Float>,
    bassDb: Float = 0f,
    trebleDb: Float = 0f,
    primaryColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val b0 by animateFloatAsState(bandsDb.getOrElse(0) { 0f }, spring(stiffness = Spring.StiffnessLow), label = "eq0")
    val b1 by animateFloatAsState(bandsDb.getOrElse(1) { 0f }, spring(stiffness = Spring.StiffnessLow), label = "eq1")
    val b2 by animateFloatAsState(bandsDb.getOrElse(2) { 0f }, spring(stiffness = Spring.StiffnessLow), label = "eq2")
    val b3 by animateFloatAsState(bandsDb.getOrElse(3) { 0f }, spring(stiffness = Spring.StiffnessLow), label = "eq3")
    val b4 by animateFloatAsState(bandsDb.getOrElse(4) { 0f }, spring(stiffness = Spring.StiffnessLow), label = "eq4")
    val animatedBands = listOf(b0, b1, b2, b3, b4)
    val bass by animateFloatAsState(bassDb, spring(stiffness = Spring.StiffnessLow), label = "eqBass")
    val treble by animateFloatAsState(trebleDb, spring(stiffness = Spring.StiffnessLow), label = "eqTreble")
    val eq = remember { OndaluneEqDsp() }

    Canvas(
        modifier = modifier
            .clip(cornerShape(18.dp))
            .background(Color(0xFF12101B))
            .padding(12.dp)
    ) {
        val w = size.width
        val h = size.height
        val midY = h / 2f

        drawLine(
            color = Color.White.copy(alpha = 0.14f),
            start = Offset(0f, midY),
            end = Offset(w, midY),
            strokeWidth = 1.5.dp.toPx()
        )

        // The curve the engine really applies: every band is its own bell, sitting where its
        // slider says, with the turn-down that keeps a boost from clipping already in it.
        eq.set(animatedBands, bass, treble)
        val lowHz = 20f
        val highHz = 20_000f
        val octaves = ln(highHz / lowHz)
        fun xAt(hz: Float) = (ln(hz / lowHz) / octaves) * w
        fun yAt(hz: Float): Float {
            val y = midY - (eq.responseDbAt(hz) / OndaluneEqDsp.MaxDb) * (h * 0.44f)
            return y.coerceIn(h * 0.04f, h * 0.96f)
        }

        val path = Path()
        val steps = 96
        for (n in 0..steps) {
            val hz = lowHz * exp(octaves * n / steps)
            val x = xAt(hz)
            val y = yAt(hz)
            if (n == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            // unslopovich-ignore gradient-text: the EQ curve's stroke, not text
            brush = Brush.horizontalGradient(listOf(primaryColor, accentColor)),
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        // A dot on the curve at each band's own centre.
        OndaluneEqDsp.CentresHz.forEach { hz ->
            drawCircle(
                color = primaryColor,
                radius = 5.dp.toPx(),
                center = Offset(xAt(hz), yAt(hz))
            )
        }
    }
}

/**
 * User & Server Information Modal Sheet:
 * Opened when clicking the Circle User Icon in the top bar.
 * Displays active user & server details, quick Sync Library action, saved server nodes,
 * and a shortcut to add/configure a new OpenSubsonic server.
 */
@Composable
fun UserServerInfoModal(
    activeServer: SubsonicServerConfig,
    /** The streaming quality for the network the phone is on now. */
    streamProfile: String,
    servers: List<SubsonicServerConfig>,
    pingDiagnostic: PingDiagnosticResult?,
    isSyncing: Boolean,
    songsAhead: io.github.roggzuay.ondalune.audio.SongsAhead = io.github.roggzuay.ondalune.audio.SongsAhead(),
    coversSaved: io.github.roggzuay.ondalune.data.local.ArtworkStore.Progress = io.github.roggzuay.ondalune.data.local.ArtworkStore.Progress(),
    onQuickSync: () -> Unit,
    onActivateServer: (SubsonicServerConfig) -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    SwipeDownDismissModalContainer(
        onClose = onClose,
        testTag = "user_server_info_modal",
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = LocalContentColor.current
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Account & Server Node",
                        style = MaterialTheme.typography.headlineSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                ExpressiveBounceIconButton(
                    onClick = onClose,
                    size = 48.dp,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("close_user_server_modal_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Surface(
                        shape = cornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = activeServer.name,
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                        Text(
                                            text = activeServer.baseUrl,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                if (isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = cornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Active User",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = activeServer.username,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                }

                                Surface(
                                    shape = cornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Stream Profile",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = streamProfile,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                }
                            }

                            val diag = pingDiagnostic?.takeIf { it.showsWith(activeServer) }
                            if (diag != null) {
                                Text(
                                    text = "${diag.serverType} • ${diag.latencyMs}ms • ${diag.statusMessage}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (diag.success) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SpringPressableSurface(
                                    onClick = onQuickSync,
                                    color = MaterialTheme.colorScheme.primary,
                                    cornerRadius = 18.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("user_modal_sync_now_button")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (isSyncing) "Syncing…" else "Sync Library Now",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }

                                SpringPressableSurface(
                                    onClick = onOpenOnboarding,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    cornerRadius = 18.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("user_modal_configure_server_button")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Dns,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Enter Server",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                            PhoneCacheProgress(songsAhead, coversSaved)
                        }
                    }
                }

                item {
                    Text(
                        text = "Saved OpenSubsonic Nodes",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                items(servers, key = { "modal_srv_${it.id}" }) { srv ->
                    val isCurrent = srv.id == activeServer.id
                    SpringPressableSurface(
                        onClick = { onActivateServer(srv) },
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        cornerRadius = 22.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("user_modal_server_${srv.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Dns,
                                contentDescription = null,
                                tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = srv.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${srv.baseUrl} • user: ${srv.username}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LocalContentColor.current.copy(alpha = 0.78f)
                                )
                            }
                            if (isCurrent) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Active",
                                    tint = LocalContentColor.current
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Application Introduction & OpenSubsonic Server Setup Overlay:
 * Welcomes the user to Ondalune and lets them enter their OpenSubsonic / Navidrome / Gonic
 * server credentials immediately or explore with the built-in lossless studio server.
 */
@Composable
fun ServerOnboardingIntroModal(
    activeServer: SubsonicServerConfig,
    onConnectServer: (String, String, String, String, Boolean, SourceType) -> Unit,
    onContinueWithDemo: () -> Unit,
    syncState: OndaluneViewModel.OnboardingSync? = null
) {
    val syncing = syncState != null && syncState.phase != OndaluneViewModel.OnboardingSync.Phase.FAILED
    var serverName by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("https://") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var useTokenAuth by remember { mutableStateOf(true) }
    var serverType by remember { mutableStateOf(SourceType.SUBSONIC) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxSize()
            .testTag("server_onboarding_intro_modal")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OndaluneBrandEmblem(size = 72.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Welcome to Ondalune",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Material 3 Expressive OpenSubsonic Audiophile Player",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (syncing) item(key = "onboarding_sync") {
                OnboardingSyncPanel(syncState!!, serverName.ifBlank { "your server" })
            }

            if (!syncing) item {
                Surface(
                    shape = cornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (syncState?.phase == OndaluneViewModel.OnboardingSync.Phase.FAILED) {
                            Text(
                                text = "Couldn't connect: ${syncState.error.orEmpty().ifBlank { "check the address and your login" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("onboarding_connect_error")
                            )
                        }
                        Text(
                            text = "Enter your server details",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Connect to Navidrome, Gonic, Airsonic-Advanced, Ampache or Jellyfin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        ServerTypePicker(serverType) { serverType = it }

                        if (serverType == SourceType.YOUTUBE_MUSIC) YouTubeMusic.SignInButton { cookies ->
                            serverName = "YouTube Music"
                            onConnectServer("YouTube Music", YouTubeMusic.BASE_URL, "youtube", cookies, false, SourceType.YOUTUBE_MUSIC)
                        }

                        if (serverType != SourceType.YOUTUBE_MUSIC) {
                        OutlinedTextField(
                            value = serverName,
                            onValueChange = { serverName = it },
                            label = { Text("Server name (e.g. Home Navidrome)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_server_name_input")
                        )

                        OutlinedTextField(
                            value = serverUrl,
                            onValueChange = { serverUrl = it },
                            label = { Text("Server address (https://...)") },
                            singleLine = true,
                            supportingText = if (serverUrl.trim().startsWith("http://", ignoreCase = true)) {
                                { Text("Plain HTTP isn't encrypted. Fine on your home network; use https:// over the internet.") }
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_server_url_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Username") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("onboarding_username_input")
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                label = { Text("Password / Token") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("onboarding_password_input")
                            )
                        }

                        if (serverType == SourceType.SUBSONIC) Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Secure sign-in (token)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = "Recommended for OpenSubsonic v1.16.1",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = useTokenAuth,
                                onCheckedChange = { useTokenAuth = it }
                            )
                        }

                        Button(
                            onClick = {
                                onConnectServer(
                                    serverName,
                                    serverUrl,
                                    username,
                                    password,
                                    useTokenAuth,
                                    serverType
                                )
                            },
                            enabled = serverUrl.length > 8 && username.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("onboarding_connect_server_button")
                        ) {
                            Icon(Icons.Filled.CloudDone, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Connect & Sync Server")
                        }
                        }
                    }
                }
            }

            if (!syncing) item {
                SpringPressableSurface(
                    onClick = onContinueWithDemo,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    cornerRadius = 24.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_continue_demo_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Explore with ${activeServer.name}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Start immediately with pre-loaded 24-bit/96kHz FLAC studio tracks & synced lyrics",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = cornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "Start Listening",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * First sync on the onboarding screen: a ring that fills with the share of the library already
 * copied, the live song count, and a check at 100% just before onboarding zooms into Home.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun OnboardingSyncPanel(state: OndaluneViewModel.OnboardingSync, serverName: String) {
    val phase = state.phase
    val fraction = state.fraction
    val animated by animateFloatAsState(fraction ?: 0f, animationSpec = tween(420), label = "onboardingSyncProgress")
    Surface(
        shape = cornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("onboarding_sync_panel")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(168.dp)) {
                if (fraction == null) {
                    CircularWavyProgressIndicator(modifier = Modifier.fillMaxSize())
                } else {
                    CircularWavyProgressIndicator(progress = { animated }, modifier = Modifier.fillMaxSize())
                }
                if (phase == OndaluneViewModel.OnboardingSync.Phase.DONE) {
                    // The end of setup is what people remember: the check springs in with a
                    // confirming tap instead of just replacing the percentage.
                    val landed = remember { Animatable(0f) }
                    val doneHaptics = LocalHapticFeedbackManager.current
                    LaunchedEffect(Unit) {
                        doneHaptics?.performToggleOption(true)
                        landed.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow))
                    }
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "Sync complete",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp).graphicsLayer {
                            val s = 0.5f + 0.5f * landed.value
                            scaleX = s
                            scaleY = s
                            alpha = landed.value.coerceIn(0f, 1f)
                        }
                    )
                } else {
                    Text(
                        text = if (fraction != null) "${(animated * 100).roundToInt()}%" else "…",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = when (phase) {
                    OndaluneViewModel.OnboardingSync.Phase.CONNECTING -> "Connecting to $serverName"
                    OndaluneViewModel.OnboardingSync.Phase.DONE -> "Your library is ready"
                    else -> "Syncing your library"
                },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    phase == OndaluneViewModel.OnboardingSync.Phase.CONNECTING -> "Checking the server and your login"
                    state.total != null -> "%,d of %,d songs".format(state.found, state.total)
                    else -> "%,d songs so far".format(state.found)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("onboarding_sync_count")
            )
            if (phase != OndaluneViewModel.OnboardingSync.Phase.DONE) Text(
                text = "Big libraries take a minute the first time. After this, only changes are synced.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** What is saved on the phone so far: the next songs in the queue, and the library's covers. */
@Composable
internal fun PhoneCacheProgress(
    songsAhead: io.github.roggzuay.ondalune.audio.SongsAhead,
    coversSaved: io.github.roggzuay.ondalune.data.local.ArtworkStore.Progress
) {
    @Composable
    fun line(label: String, done: Int, total: Int, active: Boolean) {
        if (total <= 0) return
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    if (done >= total) "All $total saved" else "$done of $total",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            androidx.compose.material3.LinearProgressIndicator(
                progress = { done / total.toFloat() },
                modifier = Modifier.fillMaxWidth(),
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
            )
        }
    }
    line("Next songs", songsAhead.ready, songsAhead.total, songsAhead.active)
    line("Covers & artist photos", coversSaved.saved, coversSaved.total, coversSaved.active)
}


/** A setting with a few choices: its name and current value, with the choices in a menu under it. */
@Composable
private fun <T> SettingChoiceRow(
    title: String,
    choices: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    /** Adds a "Custom…" choice at the end, for a value of the user's own. */
    onCustom: (() -> Unit)? = null
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cornerShape(12.dp))
                .clickable { open = true }
                .padding(horizontal = 4.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(label(selected), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            }
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            choices.forEach { choice ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(label(choice)) },
                    onClick = {
                        open = false
                        onSelect(choice)
                    },
                    trailingIcon = if (choice == selected) {
                        { Icon(Icons.Filled.Check, contentDescription = "Selected") }
                    } else {
                        null
                    }
                )
            }
            if (onCustom != null) {
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Custom…") },
                    onClick = {
                        open = false
                        onCustom()
                    },
                    trailingIcon = if (selected !in choices) {
                        { Icon(Icons.Filled.Check, contentDescription = "Selected") }
                    } else {
                        null
                    }
                )
            }
        }
    }
}

/**
 * Asks for a number of the user's own within [range]; [onDone] gets it, or null when cancelled.
 * Out-of-range or non-numeric input keeps the button off and says what fits.
 */
@Composable
private fun CustomAmountDialog(
    title: String,
    explanation: String,
    unit: String,
    initial: Int,
    range: IntRange,
    onDone: (Int?) -> Unit
) {
    // Selected, so typing replaces the current number.
    var text by remember {
        val start = initial.toString()
        mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(start, androidx.compose.ui.text.TextRange(0, start.length)))
    }
    val value = text.text.trim().toIntOrNull()?.takeIf { it in range }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { onDone(null) },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(explanation, style = MaterialTheme.typography.bodyMedium)
                androidx.compose.material3.OutlinedTextField(
                    value = text,
                    onValueChange = { new -> text = new.copy(text = new.text.filter { it.isDigit() }.take(6)) },
                    singleLine = true,
                    suffix = { Text(unit) },
                    isError = value == null,
                    supportingText = { Text("From ${range.first} to ${range.last}") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("custom_amount_field")
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onDone(value) }, enabled = value != null) { Text("Set") }
        },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text("Cancel") } }
    )
}

@Composable
private fun MotionArtworkSettingsBody(
    motion: MotionArtworkSettings,
    cacheBytes: Long,
    libraryRun: MotionArtworkRepository.LibraryRun?,
    onSet: ((MotionArtworkSettings) -> MotionArtworkSettings) -> Unit,
    onClear: () -> Unit,
    onLookAgain: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "The player shows an album's moving cover when it has one: an animated WebP or GIF set as the album cover on your server, or a cover.mp4, cover.webm, animated cover.webp or cover.gif next to the songs in a music folder on this $deviceWord. Hold the cover in the player to see where it came from.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "Ondalune never fetches artwork from anywhere else: it only reads what is already in your library. Your server has to hand the cover over as it was stored — a server that resizes or re-encodes covers turns an animated one into a still picture.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val uriHandler = LocalUriHandler.current
        androidx.compose.material3.TextButton(
            onClick = { uriHandler.openUri("https://github.com/Roggzuay/ondalune/blob/main/docs/motion-artwork.md") },
            modifier = Modifier.testTag("settings_motion_guide_link")
        ) {
            Text("How moving artwork works, and how to make it", style = MaterialTheme.typography.labelMedium)
        }
        MotionChoiceList(
            title = "In the player",
            options = MotionArtworkMode.entries,
            selected = motion.mode,
            label = { it.label },
            detail = { it.detail },
            tag = { "motion_mode_${it.name.lowercase()}" },
            onPick = { picked -> onSet { it.copy(mode = picked) } }
        )
        if (motion.mode != MotionArtworkMode.DISABLED) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
            SettingsToggleRow(
                title = "Look for moving artwork",
                subtitle = "Checks your server's album covers by itself. Off: only artwork already saved, or kept in a music folder on this $deviceWord",
                checked = motion.autoRetrieve,
                onCheckedChange = { on -> onSet { it.copy(autoRetrieve = on) } },
                testTag = "toggle_motion_auto_retrieve"
            )
            if (motion.autoRetrieve) {
                // The setting below already does this; it is off by default and nothing says so,
                // which is why the first play of an album is the one that waits.
                if (motion.fetchScope == MotionFetchScope.WHEN_PLAYED) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().testTag("motion_preload_tip")
                    ) {
                        Column(Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 6.dp)) {
                            Text(
                                "Covers load the first time you play an album",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "Pre-load them instead and Ondalune goes through the whole library in the background, once a day and never on low battery, so a moving cover is ready before you press play.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                androidx.compose.material3.FilledTonalButton(
                                    onClick = { onSet { it.copy(fetchScope = MotionFetchScope.WHOLE_LIBRARY) } },
                                    modifier = Modifier.testTag("motion_preload_tip_enable")
                                ) {
                                    Text("Pre-load the library", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
                MotionChoiceList(
                    title = "When to look",
                    options = MotionFetchScope.entries,
                    selected = motion.fetchScope,
                    label = { it.label },
                    detail = { it.detail },
                    tag = { "motion_scope_${it.name.lowercase()}" },
                    onPick = { picked -> onSet { it.copy(fetchScope = picked) } }
                )
                SettingsToggleRow(
                    title = "Wi-Fi only",
                    subtitle = "Never uses mobile data to look up or download moving artwork",
                    checked = motion.wifiOnly,
                    onCheckedChange = { on -> onSet { it.copy(wifiOnly = on) } },
                    testTag = "toggle_motion_wifi_only"
                )
                var lookedAgain by remember { mutableStateOf(false) }
                androidx.compose.material3.FilledTonalButton(
                    onClick = { onLookAgain(); lookedAgain = true },
                    modifier = Modifier.fillMaxWidth().testTag("settings_motion_look_again_button")
                ) {
                    Text("Look again now", style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    text = if (lookedAgain) {
                        if (motion.fetchScope == MotionFetchScope.WHOLE_LIBRARY) "Checking the song playing now, then the whole library in the background."
                        else "Checking the song playing now. Other albums are checked again when they play."
                    } else {
                        "Changed a cover on your server? Albums that had no moving artwork are checked again."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        Text("Storage", style = MaterialTheme.typography.titleSmall)
        val limitBytes = motion.cacheLimitMb * 1024L * 1024L
        Text(
            text = (if (cacheBytes < 0) "…" else if (cacheBytes == 0L) "0 MB" else sizeLabel(cacheBytes)) +
                " of ${limitLabel(motion.cacheLimitMb)}",
            style = MaterialTheme.typography.bodyMedium
        )
        androidx.compose.material3.LinearProgressIndicator(
            progress = { if (cacheBytes <= 0) 0f else (cacheBytes.toFloat() / limitBytes).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().testTag("motion_cache_meter"),
            drawStopIndicator = {}
        )
        if (libraryRun != null) Text(
            text = "Going through your library: album ${libraryRun.done + 1} of ${libraryRun.total}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("motion_library_progress")
        )
        Text(
            text = "The limit is the most it may take, not space set aside: only artwork actually found is saved. " +
                "Looking through the whole library stops when it's full; past it, the artwork shown longest ago goes first. " +
                "Artwork in your music folders isn't copied or counted.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        var customLimit by remember { mutableStateOf(false) }
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MotionArtworkSettings.CACHE_LIMITS_MB.forEach { mb ->
                androidx.compose.material3.FilterChip(
                    selected = motion.cacheLimitMb == mb,
                    onClick = { onSet { it.copy(cacheLimitMb = mb) } },
                    label = { Text(limitLabel(mb)) },
                    modifier = Modifier.testTag("motion_cache_$mb")
                )
            }
            val custom = motion.cacheLimitMb !in MotionArtworkSettings.CACHE_LIMITS_MB
            androidx.compose.material3.FilterChip(
                selected = custom,
                onClick = { customLimit = true },
                label = { Text(if (custom) "Custom: ${limitLabel(motion.cacheLimitMb)}" else "Custom…") },
                modifier = Modifier.testTag("motion_cache_custom")
            )
        }
        if (customLimit) CustomAmountDialog(
            title = "Moving artwork limit",
            explanation = "The most space saved moving artwork may take. Nothing is set aside: it only fills as artwork is found.",
            unit = "MB",
            initial = motion.cacheLimitMb,
            range = MotionArtworkSettings.CUSTOM_LIMIT_MB,
            onDone = { mb -> customLimit = false; if (mb != null) onSet { it.copy(cacheLimitMb = mb) } }
        )
        androidx.compose.material3.OutlinedButton(
            onClick = onClear,
            enabled = cacheBytes != 0L,
            modifier = Modifier.fillMaxWidth().testTag("settings_clear_motion_cache_button")
        ) {
            Text("Clear moving artwork", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun <T> MotionChoiceList(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    detail: (T) -> String,
    tag: (T) -> String,
    onPick: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        options.forEach { option ->
            val isSelected = option == selected
            SpringPressableSurface(
                onClick = { onPick(option) },
                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                cornerRadius = 16.dp,
                modifier = Modifier.fillMaxWidth().testTag(tag(option))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(text = label(option), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = detail(option),
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalContentColor.current.copy(alpha = 0.72f)
                        )
                    }
                    if (isSelected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LocalContentColor.current, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/** "250 MB", "1 GB", "1.5 GB". */
internal fun limitLabel(mb: Int): String = when {
    mb < 1000 -> "$mb MB"
    mb % 1000 == 0 -> "${mb / 1000} GB"
    else -> "%.1f GB".format(mb / 1000.0)
}
