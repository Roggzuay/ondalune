package io.github.roggzuay.ondalune.ui.viewmodel

import io.github.roggzuay.ondalune.data.model.deviceWord
import io.github.roggzuay.ondalune.data.model.countOf
import io.github.roggzuay.ondalune.data.model.overrideFor
import io.github.roggzuay.ondalune.data.model.withOverride
import io.github.roggzuay.ondalune.data.model.source
import io.github.roggzuay.ondalune.data.model.SourceType
import io.github.roggzuay.ondalune.ui.components.YouTubeSignInState
import kotlinx.coroutines.withTimeoutOrNull
import android.app.Application
import android.os.SystemClock
import coil.imageLoader
import coil.request.ImageRequest
import io.github.roggzuay.ondalune.ui.theme.artworkCacheKey
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.roggzuay.ondalune.audio.OndaluneAudioEngine
import io.github.roggzuay.ondalune.data.local.ArtworkStore
import io.github.roggzuay.ondalune.data.local.AppUpdateInstaller
import io.github.roggzuay.ondalune.data.local.DemoSubsonicCatalog
import io.github.roggzuay.ondalune.data.local.RollbackState
import io.github.roggzuay.ondalune.data.local.UpdateInstallState
import kotlinx.coroutines.CancellationException
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.local.OndaluneDownloadManager
import io.github.roggzuay.ondalune.data.model.AlbumListType
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.flow.collectLatest
import io.github.roggzuay.ondalune.data.motion.MotionArtworkService
import io.github.roggzuay.ondalune.data.motion.MotionArtworkSettings
import io.github.roggzuay.ondalune.data.motion.MotionArtworkWorker
import io.github.roggzuay.ondalune.data.motion.MotionIdentity
import kotlinx.coroutines.flow.distinctUntilChangedBy
import io.github.roggzuay.ondalune.ui.theme.buildOndaluneColorScheme
import androidx.compose.ui.graphics.toArgb
import io.github.roggzuay.ondalune.data.model.AppIconVariant
import io.github.roggzuay.ondalune.data.model.OfflineDownloadState
import io.github.roggzuay.ondalune.data.model.AppThemeMode
import io.github.roggzuay.ondalune.data.model.DownloadSpeedLimit
import io.github.roggzuay.ondalune.data.model.EqualizerPreset
import io.github.roggzuay.ondalune.data.model.LibrarySortOption
import io.github.roggzuay.ondalune.data.model.LibraryViewMode
import io.github.roggzuay.ondalune.data.model.LyricLine
import io.github.roggzuay.ondalune.data.model.LyricsAvailability
import io.github.roggzuay.ondalune.data.model.OfflineStorageSummary
import io.github.roggzuay.ondalune.data.model.PingDiagnosticResult
import io.github.roggzuay.ondalune.data.model.PitchCorrectionMode
import io.github.roggzuay.ondalune.data.model.PlayerBackgroundAnimationStyle
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import io.github.roggzuay.ondalune.data.model.ReverbPreset
import io.github.roggzuay.ondalune.data.model.ReverbState
import io.github.roggzuay.ondalune.data.model.ShuffleMode
import io.github.roggzuay.ondalune.data.model.SmartShuffleProfile
import io.github.roggzuay.ondalune.data.model.yourMix
import io.github.roggzuay.ondalune.playback.PlaybackCoordinator
import io.github.roggzuay.ondalune.data.local.AnalysisInput
import io.github.roggzuay.ondalune.data.local.analysisInputs
import io.github.roggzuay.ondalune.data.model.isLocalSource
import io.github.roggzuay.ondalune.data.model.isOnDevice
import io.github.roggzuay.ondalune.data.model.canDownload
import io.github.roggzuay.ondalune.data.source.LocalMusicSource
import kotlinx.coroutines.flow.drop
import io.github.roggzuay.ondalune.playback.PlaybackEngine
import io.github.roggzuay.ondalune.playback.PlaybackHost
import io.github.roggzuay.ondalune.cast.createCastGateway
import io.github.roggzuay.ondalune.playback.RoutedPlaybackEngine
import io.github.roggzuay.ondalune.data.model.LibraryMix
import io.github.roggzuay.ondalune.data.model.localEpochDay
import io.github.roggzuay.ondalune.data.model.SongFeatures
import io.github.roggzuay.ondalune.data.local.SongAnalysis
import io.github.roggzuay.ondalune.data.model.libraryMixes
import kotlinx.coroutines.flow.first
import io.github.roggzuay.ondalune.data.model.SpeedPitchState
import io.github.roggzuay.ondalune.data.model.SubsonicAlbum
import io.github.roggzuay.ondalune.data.model.SubsonicArtist
import io.github.roggzuay.ondalune.data.model.SubsonicDownloadEntity
import io.github.roggzuay.ondalune.data.model.SubsonicFolder
import io.github.roggzuay.ondalune.data.model.SubsonicGenre
import io.github.roggzuay.ondalune.data.model.SubsonicPlaylist
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.StreamQuality
import io.github.roggzuay.ondalune.data.model.streamQuality
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.TabDisplayPreference
import io.github.roggzuay.ondalune.data.model.TrackLyricsResult
import io.github.roggzuay.ondalune.data.lyrics.LrcLibClient
import io.github.roggzuay.ondalune.data.lyrics.LyricsOverlay
import io.github.roggzuay.ondalune.data.lyrics.LyricsQuery
import io.github.roggzuay.ondalune.data.lyrics.LyricsSearch
import io.github.roggzuay.ondalune.data.lyrics.LyricsService
import io.github.roggzuay.ondalune.data.lyrics.LyricsSource
import io.github.roggzuay.ondalune.data.lyrics.LyricsStore
import io.github.roggzuay.ondalune.data.lyrics.RankedCandidate
import io.github.roggzuay.ondalune.data.lyrics.lyricsKey
import io.github.roggzuay.ondalune.data.lyrics.quality
import io.github.roggzuay.ondalune.data.model.WidgetLayoutMode
import io.github.roggzuay.ondalune.data.model.WidgetThemeMode
import io.github.roggzuay.ondalune.data.network.AppUpdate
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.data.network.UpdateCheckStatus
import io.github.roggzuay.ondalune.auto.AutoLibrary
import io.github.roggzuay.ondalune.auto.AutoQueue
import io.github.roggzuay.ondalune.data.repository.LibrarySyncWorker
import io.github.roggzuay.ondalune.data.repository.OndaluneRepository
import io.github.roggzuay.ondalune.ui.components.AppIconLauncherManager
import io.github.roggzuay.ondalune.ui.components.ReleaseNotes
import io.github.roggzuay.ondalune.ui.components.majorMinor
import io.github.roggzuay.ondalune.data.lyrics.LyricsIndexWorker
import io.github.roggzuay.ondalune.ui.components.whatsNewToShow
import io.github.roggzuay.ondalune.BuildConfig
import io.github.roggzuay.ondalune.widget.MediaBridgeCommand
import io.github.roggzuay.ondalune.widget.OndaluneMediaBridge
import io.github.roggzuay.ondalune.widget.OndalunePlaybackRuntime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.random.Random
import io.github.roggzuay.ondalune.data.model.TempoInfo
import io.github.roggzuay.ondalune.data.model.tempoOf
import io.github.roggzuay.ondalune.data.local.AnalysisState
import android.net.ConnectivityManager
import android.net.Uri
import android.provider.DocumentsContract
import io.github.roggzuay.ondalune.data.model.LocalFolder
import io.github.roggzuay.ondalune.data.source.FolderReader
import io.github.roggzuay.ondalune.data.source.FolderPermissions
import io.github.roggzuay.ondalune.data.source.folderLocation
import io.github.roggzuay.ondalune.data.model.OfflineSummary
import io.github.roggzuay.ondalune.data.model.offlineSummaryOf
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import io.github.roggzuay.ondalune.audio.AudioCapabilities
import io.github.roggzuay.ondalune.data.model.AudioQuality
import io.github.roggzuay.ondalune.data.model.OpenedStream
import io.github.roggzuay.ondalune.data.model.audioQualityOf
import io.github.roggzuay.ondalune.data.model.streamQualityFor
import io.github.roggzuay.ondalune.data.model.ReplayGainMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.onEach
import io.github.roggzuay.ondalune.data.update.UpdateStore
import io.github.roggzuay.ondalune.data.update.InstallSource
import io.github.roggzuay.ondalune.data.update.installSourceOf
import io.github.roggzuay.ondalune.data.update.UpdateCheckWorker
import io.github.roggzuay.ondalune.data.update.updateChecksBuiltIn
import io.github.roggzuay.ondalune.data.model.RepeatMode

enum class PrimaryDestination(val index: Int, val route: String, val label: String) {
    HOME(0, "home", "Home"),
    LIBRARY(1, "library", "Library"),
    PLAYLISTS(2, "playlists", "Playlists"),
    FAVOURITES(3, "favourites", "Favourites"),
    SETTINGS(4, "settings", "Settings"),
    ARTISTS(5, "artists", "Artists")
}

enum class LibraryFilterTab(val label: String) {
    ALBUMS("Albums"),
    ARTISTS("Artists"),
    PLAYLISTS("Playlists"),
    GENRES("Genres"),
    FOLDERS("Folders"),
    SONGS("Songs")
}

enum class FavouritesFilterTab(val label: String) {
    ALL("All"),
    TRACKS("Songs"),
    ALBUMS("Albums")
}

enum class NowPlayingSheetTab(val label: String) {
    COVER("Artwork"),
    LYRICS("Synced Lyrics"),
    QUEUE("Up Next")
}

/** How long a confirmation banner stays up before it clears itself. */
private const val BannerTimeoutMs = 3200L
/**
 * Settings for what stands outside the app: the widget and the notification. Redrawing those takes
 * longer than a frame, so a change reaches them once the screen has had its own, and a slider being
 * dragged reaches them once. The first value is not held back.
 */
@OptIn(kotlinx.coroutines.FlowPreview::class)
internal fun <T> afterTheScreen(changes: Flow<T>): Flow<T> =
    changes.withIndex().debounce { if (it.index == 0) 0L else 300L }.map { it.value }

private const val PlayCountAfterMs = 30_000L

@OptIn(ExperimentalCoroutinesApi::class)
class OndaluneViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("ondalune_prefs", android.content.Context.MODE_PRIVATE)
        .also(io.github.roggzuay.ondalune.data.backup.OndaluneBackup::repairNumbers)
    /** Saved options; the plain ones are set on it directly (`viewModel.settings.setX`). */
    val settings = SettingsStore(prefs)
    private val lookRepository = io.github.roggzuay.ondalune.data.look.LookRepository(java.io.File(application.filesDir, "themes"))
    val themeController = ThemeController(settings, lookRepository,
        io.github.roggzuay.ondalune.data.look.BuiltInLooks.all(application.assets), prefs, {
            java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.ROOT).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.format(java.util.Date())
        }, viewModelScope)
    val recentSearches = RecentSearches(prefs)
    private val database = OndaluneDatabase.getInstance(application)
    private val client = OpenSubsonicClient()
    private val repository = OndaluneRepository.from(application, client)
    val audioEngine: OndaluneAudioEngine = OndalunePlaybackRuntime.getOrCreateEngine(application, client)

    /** Notification, widget and headset controls while this screen is alive (see onCleared). */
    private val bridgeCommand: (MediaBridgeCommand) -> Unit = { action ->
        viewModelScope.launch {
            when (action) {
                MediaBridgeCommand.TOGGLE_PLAY_PAUSE -> playback.togglePlayPause()
                MediaBridgeCommand.PLAY -> if (!isPlaying.value) playback.togglePlayPause()
                MediaBridgeCommand.PAUSE -> if (isPlaying.value) playback.togglePlayPause()
                MediaBridgeCommand.SKIP_NEXT -> playback.skipNext()
                MediaBridgeCommand.SKIP_PREVIOUS -> playback.skipPrevious()
                MediaBridgeCommand.TOGGLE_STAR -> {
                    playback.currentTrack.value?.let { toggleStarTrack(it) }
                }
            }
        }
    }
    private val bridgeSeek: (Long) -> Unit = { posMs -> viewModelScope.launch { seekTo(posMs) } }
    private val bridgePlayMediaId: (String) -> Unit = { mediaId -> playFromCar { it.queueFor(mediaId) } }
    // "Play some music", with nothing named, is Your Mix.
    /** Plays what a voice request asked for ("" plays Your Mix), from the screen or the car. */
    fun playFromSearch(query: String) = bridgePlaySearch(query)

    /** Plays a song file another app opened with Ondalune, on its own, and opens the player. */
    /** Looks up, keeps and hands the player moving artwork (see Settings → Motion artwork). */
    val motionArtwork = MotionArtworkService.get(application)

    fun setMotionArtwork(transform: (MotionArtworkSettings) -> MotionArtworkSettings) = settings.setMotionArtwork(transform)

    /**
     * Looks again at albums that had no moving artwork: the song playing now at once, and with
     * the whole-library setting every album, in the background.
     */
    fun lookForMotionArtworkNow() {
        viewModelScope.launch {
            motionArtwork.lookAgain()
            MotionArtworkWorker.runNow(getApplication(), settings.customization.value.motionArtwork)
            playback.currentTrack.value?.let { track -> runCatching { motionArtwork.resolve(track, serverFor(track)) } }
        }
    }

    fun clearMotionArtwork() {
        viewModelScope.launch { motionArtwork.clear() }
    }

    fun playOpenedFile(uri: android.net.Uri) {
        viewModelScope.launch {
            val phone = repository.phoneSource()
            val track = withContext(Dispatchers.IO) {
                // Access ends with the app that shared it; an old request can't be read any more.
                if (!io.github.roggzuay.ondalune.data.source.OpenedFile.canRead(getApplication(), uri)) null
                else io.github.roggzuay.ondalune.data.source.OpenedFile.track(getApplication(), uri, phone.id)
            } ?: return@launch
            playback.playInOrder(listOf(track))
            setPlayerExpanded(true)
        }
    }

    /** An app-icon shortcut (see QuickPlayActivity); on a cold start it waits for the library. */
    fun playShortcut(kind: String) {
        viewModelScope.launch {
            val library = withTimeoutOrNull(CAR_LIBRARY_WAIT_MS) { allServerTracks.first { it.isNotEmpty() } } ?: return@launch
            when (kind) {
                io.github.roggzuay.ondalune.QuickPlayActivity.SHORTCUT_FAVOURITES -> {
                    val favourites = library.filter { it.starred }
                    if (favourites.isEmpty()) _statusBanner.value = "No favourite songs yet" else playback.startSmartShuffleSession(favourites)
                }
                io.github.roggzuay.ondalune.QuickPlayActivity.SHORTCUT_ALL -> playback.startSmartShuffleSession(library)
                else -> playYourMix()
            }
        }
    }

    private val bridgePlaySearch: (String) -> Unit = { query ->
        if (query.isNotBlank()) playFromCar { it.search(query) } else viewModelScope.launch {
            withTimeoutOrNull(CAR_LIBRARY_WAIT_MS) { allServerTracks.first { it.isNotEmpty() } } ?: return@launch
            playYourMix()
        }
    }
    val downloadManager = OndaluneDownloadManager(application, database.dao(), client, viewModelScope)
    private val songAnalysis = SongAnalysis(application)

    private var cutoutSyncJob: Job? = null
    private var cutoutSyncServerId: Long? = null
    private var remoteSearchJob: Job? = null

    val isPlaying: StateFlow<Boolean> = audioEngine.isPlaying
    val isBuffering: StateFlow<Boolean> = audioEngine.isBuffering
    val positionMs: StateFlow<Long> = audioEngine.positionMs
    /** The position being heard, which trails [positionMs] by the audio still queued. For lyrics. */
    fun audiblePositionMs(): Long = audioEngine.audiblePositionMs()
    val durationMs: StateFlow<Long> = audioEngine.durationMs
    val playbackSpeed: StateFlow<Float> = audioEngine.playbackSpeed
    val isPlayingOfflineFile: StateFlow<Boolean> = audioEngine.isPlayingOfflineFile
    val songsAhead: StateFlow<io.github.roggzuay.ondalune.audio.SongsAhead> = audioEngine.songsAhead
    val coversSaved: StateFlow<ArtworkStore.Progress> = ArtworkStore.progress
    val reverbProcessingMode: StateFlow<io.github.roggzuay.ondalune.data.model.ReverbProcessingMode> = audioEngine.reverbProcessingMode

    /** Speed, pitch, reverb and EQ (see SoundController). */
    val sound = SoundController(prefs, audioEngine) { _statusBanner.value = it }

    /** Scrobbling to ListenBrainz, when a token has been put in (see ListenBrainzController). */
    val listenBrainz = ListenBrainzController(
        prefs = prefs,
        client = io.github.roggzuay.ondalune.data.network.ListenBrainzClient(),
        scope = viewModelScope,
        showBanner = { _statusBanner.value = it }
    )

    /** Saving how Ondalune is set up, and putting it back (see BackupController). */
    val backups = BackupController(
        prefs = prefs,
        dao = database.dao(),
        presets = database.savedPresetDao(),
        appVersion = io.github.roggzuay.ondalune.BuildConfig.VERSION_NAME,
        themes = lookRepository
    )

    private val _lastBackupMs = MutableStateFlow(prefs.getLong(PREF_LAST_BACKUP, 0L))

    /** When the last backup was written; 0 when none has been. */
    val lastBackupMs: StateFlow<Long> = _lastBackupMs.asStateFlow()

    /** Writes a backup to the file the system picker returned. */
    fun writeBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            val written = withContext(Dispatchers.IO) {
                runCatching {
                    val text = backups.encode(backups.build())
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use {
                        it.write(text.toByteArray())
                    } ?: error("could not open the file for writing")
                    text.length
                }
            }
            written.onSuccess {
                val now = System.currentTimeMillis()
                _lastBackupMs.value = now
                prefs.edit().putLong(PREF_LAST_BACKUP, now).apply()
                _statusBanner.value = "Backup saved"
            }.onFailure {
                _statusBanner.value = "Couldn't save the backup"
            }
        }
    }

    /** Reads a backup from the file the system picker returned and puts it back. */
    fun readBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                        ?: error("could not open the file")
                    val data = backups.decode(text) ?: error("not an Ondalune backup")
                    backups.apply(data)
                }
            }
            result.onSuccess { restored ->
                settings.reload()
                sound.reload()
                audioEngine.crossfeed = settings.customization.value.crossfeed
                audioEngine.vinylMode = settings.customization.value.vinylMode
                _statusBanner.value = restored.message()
            }.onFailure {
                _statusBanner.value = "That file isn't an Ondalune backup"
            }
        }
    }

    /** Saved sounds and the play history that records them (see SoundProfileController). */
    val soundProfiles = SoundProfileController(
        database.dao(),
        sound,
        viewModelScope,
        keepHistory = { settings.customization.value.keepSoundHistory },
        presets = database.savedPresetDao()
    )

    init {
        // A hand on any sound control calls off a slide towards a saved sound. Wired here because
        // the engine knows when it is touched and the profiles know what is sliding.
        sound.onChangedByHand = soundProfiles::onSoundChangedByHand
    }

    /** Plays a song again with the sound it had that time, saved or not. */
    fun playWithSound(played: io.github.roggzuay.ondalune.data.model.PlayedSound) {
        soundProfiles.playWith(played.track.id, played.snapshot)
        playback.playTrack(played.track, allServerTracks.value.filter { it.albumId == played.track.albumId })
    }

    /** Music folders on this phone (see FolderController). */
    val musicFolders = FolderController(application, repository, viewModelScope) { _statusBanner.value = it }

    /** Every library row: the servers and, when it is on, this phone's music. */
    private val sources: StateFlow<List<SubsonicServerConfig>> = repository.serversFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The servers you can switch between (this phone's music joins whichever is active). */
    val servers: StateFlow<List<SubsonicServerConfig>> = sources
        .map { list -> list.filterNot { it.isLocalSource } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** This phone's music, when it is part of the library. */
    val phoneSource: StateFlow<SubsonicServerConfig?> = sources
        .map { list -> list.firstOrNull { it.isLocalSource } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)


    /** On mobile data (or any metered network, like a phone's hotspot), where streams use the mobile quality. */
    fun onMobileData(): Boolean =
        getApplication<Application>().getSystemService(ConnectivityManager::class.java)?.isActiveNetworkMetered == true

    /** [track]'s library row, streaming at the quality set for the network the phone is on now. */
    private fun streamServerFor(track: SubsonicTrack): SubsonicServerConfig {
        val quality = settings.customization.value.streamQualityFor(track, onMobileData())
        return serverFor(track).copy(transcodeFormat = quality.format, maxBitRate = quality.maxBitRate)
    }

    /** The library row [track] belongs to: its server, or this phone. */
    private fun serverFor(track: SubsonicTrack): SubsonicServerConfig =
        sources.value.firstOrNull { it.id == track.serverId } ?: activeServer()

    // No server until ensureSeeded() says which is active. Starting on 1 (the demo server) loaded
    // the demo library first, and the launch restore picked one of its songs.
    private val _activeServerId = MutableStateFlow(-1L)

    /** Sources that join the library next to the server in use (YouTube Music, when it isn't it). */
    private val companionIds: StateFlow<List<Long>> = combine(sources, _activeServerId) { list, active ->
        list.filter { it.id != active && OndaluneRepository.isCompanion(it) }.map { it.id }
    }.distinctUntilChanged().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** [observe] for each of [ids], joined in order. */
    private fun <T> joined(ids: List<Long>, observe: (Long) -> Flow<List<T>>): Flow<List<T>> =
        if (ids.size == 1) observe(ids[0])
        else combine(ids.map(observe)) { lists -> lists.flatMap { it } }

    private val allPlaylists: Flow<List<SubsonicPlaylist>> = combine(_activeServerId, companionIds) { active, extra -> listOf(active) + extra }
        .distinctUntilChanged()
        .flatMapLatest { ids -> joined(ids, repository::observePlaylistsForServer) }


    val downloadsMap: StateFlow<Map<String, SubsonicDownloadEntity>> = _activeServerId
        .flatMapLatest { id -> downloadManager.observeDownloadsMap(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _libraryFilters = MutableStateFlow(
        LibraryFilters(
            downloadedOnly = prefs.getBoolean("filter_downloaded_only", false),
            hideShortTracks = prefs.getBoolean("filter_hide_short", false),
            losslessOnly = prefs.getBoolean("filter_lossless_only", false),
            onlySourceId = prefs.getLong("filter_only_source", -1L).takeIf { it >= 0 }
        )
    )
    /** Library-wide filters from the top bar's filter sheet; applied to [tracks], so every screen honours them. */
    val libraryFilters: StateFlow<LibraryFilters> = _libraryFilters.asStateFlow()
    private var pendingYourMix: Job? = null

    fun setLibraryFilters(filters: LibraryFilters) {
        if (_libraryFilters.value != filters) pendingYourMix?.cancel()
        _libraryFilters.value = filters
        prefs.edit()
            .putBoolean("filter_downloaded_only", filters.downloadedOnly)
            .putBoolean("filter_hide_short", filters.hideShortTracks)
            .putBoolean("filter_lossless_only", filters.losslessOnly)
            .putLong("filter_only_source", filters.onlySourceId ?: -1L)
            .apply()
    }

    /** Every synced track on the active server, before [libraryFilters]. */
    /** The synced songs as their source has them, before edits made in the app. */
    private val syncedTracks: StateFlow<List<SubsonicTrack>> = combine(
        _activeServerId,
        companionIds,
        phoneSource.map { it?.id }.distinctUntilChanged()
    ) { active, extra, phone -> listOf(active) + extra + listOfNotNull(phone) }
        .distinctUntilChanged()
        .flatMapLatest { ids -> joined(ids, repository::observeTracksForServer) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Every source whose songs are in the library now: the server in use, its companions, this phone. */
    private val librarySourceIds: StateFlow<List<Long>> = combine(
        _activeServerId, companionIds, phoneSource.map { it?.id }.distinctUntilChanged()
    ) { active, extra, phone -> listOf(active) + extra + listOfNotNull(phone) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** The one source the library is narrowed to, while it is still part of the library. */
    private fun onlySource(f: LibraryFilters, ids: List<Long>): Long? = f.onlySourceId?.takeIf { it in ids }

    val playlists: StateFlow<List<SubsonicPlaylist>> = combine(allPlaylists, _libraryFilters, librarySourceIds) { lists, f, ids ->
        val only = onlySource(f, ids)
        if (only == null) lists else lists.filter { it.serverId == only }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allServerTracks: StateFlow<List<SubsonicTrack>> = combine(syncedTracks, repository.overridesFlow) { list, edits ->
        if (edits.isEmpty()) list else list.map { it.withOverride(edits[it.serverId to it.id]) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** The library's sources with their song counts, for the filter sheet's source picker. */
    val librarySources: StateFlow<List<LibrarySourceChoice>> = combine(sources, librarySourceIds, allServerTracks) { all, ids, songs ->
        val counts = songs.groupingBy { it.serverId }.eachCount()
        ids.mapNotNull { id -> all.firstOrNull { it.id == id } }
            .map { LibrarySourceChoice(it.id, it.name, it.source, counts[it.id] ?: 0) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** [track] as its source has it, without edits made in the app. */
    fun originalOf(track: SubsonicTrack): SubsonicTrack =
        syncedTracks.value.firstOrNull { it.id == track.id && it.serverId == track.serverId } ?: track

    /** Saves edited details for [track]; details equal to the source's drop the edit. Never sent to the server. */
    fun saveTrackDetails(track: SubsonicTrack, title: String, artist: String, genre: String, year: Int) {
        val original = originalOf(track)
        viewModelScope.launch { repository.setOverride(original, overrideFor(original, title, artist, genre, year)) }
    }

    // Only completed ids matter for filtering, so progress ticks don't re-filter the library.
    private val downloadedIds = downloadsMap
        .map { map -> map.values.filter { it.isCompleted }.mapTo(HashSet()) { it.trackId } }
        .distinctUntilChanged()

    val tracks: StateFlow<List<SubsonicTrack>> = combine(allServerTracks, _libraryFilters, downloadedIds, librarySourceIds) { list, f, downloaded, ids ->
        val only = onlySource(f, ids)
        if (!f.active) list else list.filter { t ->
            (only == null || t.serverId == only) &&
            (!f.downloadedOnly || t.id in downloaded || t.isOnDevice) &&
                (!f.hideShortTracks || t.durationSec >= 60) &&
                (!f.losslessOnly || t.suffix.uppercase() in LosslessSuffixes)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Every play with the sound changed, for the Sound Profiles sheet. */
    val soundPlaysAll: StateFlow<List<io.github.roggzuay.ondalune.data.model.PlayedSound>> =
        combine(soundProfiles.history, tracks) { history, library ->
            io.github.roggzuay.ondalune.data.model.playedSounds(history, library, limit = 200)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Recent plays that changed the sound, for the Sound Profiles card on Home. */
    val soundPlays: StateFlow<List<io.github.roggzuay.ondalune.data.model.PlayedSound>> =
        combine(soundProfiles.history, tracks) { history, library ->
            io.github.roggzuay.ondalune.data.model.playedSounds(history, library)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())


    val offlineStorageSummary: StateFlow<OfflineStorageSummary> = downloadManager.storageSummary

    /** What plays without a connection, for the Downloaded filter. */
    val offlineSummary: StateFlow<OfflineSummary> by lazy {
        combine(allServerTracks, downloadedIds, playlists) { all, ids, lists -> offlineSummaryOf(all, ids, lists) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OfflineSummary())
    }

    private val _downloadsHintSeen = MutableStateFlow(prefs.getBoolean(PREF_DOWNLOADS_HINT_SEEN, false))

    /**
     * Once there is downloaded music, a one-time note says where to find it: after the first
     * download, or on Home for someone who downloaded before the note existed.
     */
    val showDownloadsHint: StateFlow<Boolean> = combine(_downloadsHintSeen, downloadedIds) { seen, ids -> !seen && ids.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun dismissDownloadsHint() {
        _downloadsHintSeen.value = true
        prefs.edit().putBoolean(PREF_DOWNLOADS_HINT_SEEN, true).apply()
    }

    private val _currentDestination = MutableStateFlow(
        settings.customization.value.pages.actions.startPage.key.let { page -> PrimaryDestination.entries.first { it.route == page } }
    )
    val currentDestination: StateFlow<PrimaryDestination> = _currentDestination.asStateFlow()

    private val _selectedAlbumListType = MutableStateFlow(AlbumListType.NEWEST)
    val selectedAlbumListType: StateFlow<AlbumListType> = _selectedAlbumListType.asStateFlow()

    private val _libraryFilterTab = MutableStateFlow(
        settings.customization.value.pages.library.tabs.firstOrNull { it.isList }?.let { LibraryFilterTab.valueOf(it.name) } ?: LibraryFilterTab.ALBUMS
    )
    val libraryFilterTab: StateFlow<LibraryFilterTab> = _libraryFilterTab.asStateFlow()

    val tabDisplayPreferences: StateFlow<Map<String, TabDisplayPreference>> = settings.tabPreferences

    private val _libraryViewMode = MutableStateFlow(
        settings.tabPreferences.value[_libraryFilterTab.value.name]?.viewMode ?: LibraryViewMode.GRID
    )
    val libraryViewMode: StateFlow<LibraryViewMode> = _libraryViewMode.asStateFlow()

    private val _librarySortOption = MutableStateFlow(
        settings.tabPreferences.value[_libraryFilterTab.value.name]?.sortOption ?: LibrarySortOption.NAME_ASC
    )
    val librarySortOption: StateFlow<LibrarySortOption> = _librarySortOption.asStateFlow()

    private val _favouritesFilterTab = MutableStateFlow(FavouritesFilterTab.ALL)
    val favouritesFilterTab: StateFlow<FavouritesFilterTab> = _favouritesFilterTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    /** The playing song's lyrics (see LyricsController). */
    val lyrics = LyricsController(application, settings, viewModelScope, ::serverFor) { server, track ->
        repository.fetchLyricsResult(server, track)
    }

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _isSonicLabSheetOpen = MutableStateFlow(false)
    val isSonicLabSheetOpen: StateFlow<Boolean> = _isSonicLabSheetOpen.asStateFlow()

    private val _isSoundProfilesOpen = MutableStateFlow(false)
    val isSoundProfilesOpen: StateFlow<Boolean> = _isSoundProfilesOpen.asStateFlow()

    private val _mixSeedOpen = MutableStateFlow(false)

    /** The sheet where a mix is made to order. */
    val isMixSeedOpen: StateFlow<Boolean> = _mixSeedOpen.asStateFlow()

    private val _shareSongOpen = MutableStateFlow(false)

    /** The share sheet for whatever is playing. */
    val isShareSongOpen: StateFlow<Boolean> = _shareSongOpen.asStateFlow()

    private val _isListeningStatsOpen = MutableStateFlow(false)
    val isListeningStatsOpen: StateFlow<Boolean> = _isListeningStatsOpen.asStateFlow()

    private val _statsWindow = MutableStateFlow(io.github.roggzuay.ondalune.data.model.StatsWindow.THIS_YEAR)
    val statsWindow: StateFlow<io.github.roggzuay.ondalune.data.model.StatsWindow> = _statsWindow.asStateFlow()

    private val _isSpeedPitchSheetOpen = MutableStateFlow(false)
    val isSpeedPitchSheetOpen: StateFlow<Boolean> = _isSpeedPitchSheetOpen.asStateFlow()

    private val _isSleepTimerSheetOpen = MutableStateFlow(false)
    val isSleepTimerSheetOpen: StateFlow<Boolean> = _isSleepTimerSheetOpen.asStateFlow()

    private val _isUserServerSheetOpen = MutableStateFlow(false)
    val isUserServerSheetOpen: StateFlow<Boolean> = _isUserServerSheetOpen.asStateFlow()

    private val _isAppIconSettingsOpen = MutableStateFlow(false)
    val isAppIconSettingsOpen: StateFlow<Boolean> = _isAppIconSettingsOpen.asStateFlow()

    private val _showServerOnboarding = MutableStateFlow(!prefs.getBoolean("onboarding_completed", false))
    val showServerOnboarding: StateFlow<Boolean> = _showServerOnboarding.asStateFlow()

    /** App updates and What's new (see UpdateController). */
    val updates = UpdateController(application, prefs, settings, viewModelScope)

    private val _isCutoutSyncActive = MutableStateFlow(false)
    val isCutoutSyncActive: StateFlow<Boolean> = _isCutoutSyncActive.asStateFlow()

    private val _nowPlayingTab = MutableStateFlow(NowPlayingSheetTab.COVER)
    val nowPlayingTab: StateFlow<NowPlayingSheetTab> = _nowPlayingTab.asStateFlow()

    val customizationSettings: StateFlow<PlayerCustomizationSettings> = settings.customization

    private val _selectedAlbumDetailId = MutableStateFlow<String?>(null)
    val selectedAlbumDetailId: StateFlow<String?> = _selectedAlbumDetailId.asStateFlow()

    private val _albumDetailOriginDestination = MutableStateFlow<PrimaryDestination?>(null)

    private val _selectedArtistDetailId = MutableStateFlow<String?>(null)
    val selectedArtistDetailId: StateFlow<String?> = _selectedArtistDetailId.asStateFlow()

    private val _selectedGenreDetail = MutableStateFlow<String?>(null)
    val selectedGenreDetail: StateFlow<String?> = _selectedGenreDetail.asStateFlow()

    private val _selectedFolderDetail = MutableStateFlow<String?>(null)
    val selectedFolderDetail: StateFlow<String?> = _selectedFolderDetail.asStateFlow()

    private val _selectedPlaylistDetailId = MutableStateFlow<String?>(null)
    val selectedPlaylistDetailId: StateFlow<String?> = _selectedPlaylistDetailId.asStateFlow()

    /**
     * A page opened by a jump (the player's names, "Go to artist", the Top artists row), which can
     * switch tabs, with the view it left. Back from that page restores the view instead of landing
     * on the page's own tab.
     */
    private data class Jump(
        val page: String,
        val destination: PrimaryDestination,
        val shelf: HomeShelfKind?,
        val albumId: String?,
        val artistId: String?,
        val genre: String?,
        val folder: String?,
        val playlistId: String?
    )
    private val jumps = ArrayDeque<Jump>()

    private val _pingDiagnostic = MutableStateFlow<PingDiagnosticResult?>(null)
    val pingDiagnostic: StateFlow<PingDiagnosticResult?> = _pingDiagnostic.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val albums: StateFlow<List<SubsonicAlbum>> = combine(
        tracks,
        _selectedAlbumListType
    ) { trackList, listType ->
        repository.deriveAlbums(trackList, listType)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** What a window of listening comes to, worked out here and sent nowhere. */
    val listeningStats: StateFlow<io.github.roggzuay.ondalune.data.model.ListeningStats> = combine(
        soundProfiles.history,
        allServerTracks,
        _statsWindow
    ) { history, library, window ->
        io.github.roggzuay.ondalune.data.model.listeningStats(
            history = history,
            tracks = library,
            window = window,
            nowMs = System.currentTimeMillis()
        )
        // Hundreds of plays against a whole library, on every sync and every counted play: not
        // work for the thread that draws.
    }.flowOn(Dispatchers.Default).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        io.github.roggzuay.ondalune.data.model.ListeningStats(io.github.roggzuay.ondalune.data.model.StatsWindow.THIS_YEAR)
    )

    /** What the library itself knows, which goes back further than Ondalune's own record. */
    val libraryTotals: StateFlow<io.github.roggzuay.ondalune.data.model.LibraryTotals> =
        allServerTracks
            .map { io.github.roggzuay.ondalune.data.model.libraryTotals(it) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), io.github.roggzuay.ondalune.data.model.LibraryTotals())

    /** Saved sounds matched to the songs and albums they belong to. */
    val savedSounds: StateFlow<List<io.github.roggzuay.ondalune.data.model.SavedSound>> = combine(
        soundProfiles.profiles,
        allServerTracks,
        albums
    ) { profiles, library, albumList ->
        io.github.roggzuay.ondalune.data.model.savedSounds(profiles, library, albumList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Plays a saved sound's song with that sound on. */
    fun playSavedSound(saved: io.github.roggzuay.ondalune.data.model.SavedSound) {
        val track = saved.track ?: return
        soundProfiles.playWith(track.id, saved.profile.sound)
        playback.playTrack(track, allServerTracks.value.filter { it.albumId == track.albumId })
    }

    fun clearSoundHistory() {
        viewModelScope.launch { soundProfiles.clearHistory() }
    }

    val artists: StateFlow<List<SubsonicArtist>> = combine(
        tracks,
        settings.customization.map { it.fallbackArtistToAlbumArt }.distinctUntilChanged()
    ) { trackList, albumArtForArtists ->
        repository.deriveArtists(trackList, albumArtForArtists)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var songAnalysisJob: Job? = null

    /** Analysed features of the active server's songs, by track id. */
    val songFeatures: StateFlow<Map<String, SongFeatures>> = combine(songAnalysis.features, librarySourceIds) { all, ids ->
        val prefixes = ids.map { "${it}_" }
        all.entries.mapNotNull { (key, value) ->
            prefixes.firstOrNull { key.startsWith(it) }?.let { key.removePrefix(it) to value }
        }.toMap()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /**
     * The playing song's tempo: its tag, or a confident analysis; while analysis is on and the song
     * is stored on the phone, whether it is waiting or being analysed. Never a made-up number.
     */
    val currentTempo: StateFlow<TempoInfo> by lazy {
        // Lazy: [playback] is set up further down.
        combine(playback.currentTrack, songFeatures, songAnalysis.states) { track, features, states ->
            val state = track?.let { states[it.analysisKey] }
            tempoOf(track, track?.let { features[it.id] }, state == AnalysisState.ANALYSING, state == AnalysisState.QUEUED)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TempoInfo.Unknown)
    }

    // ---- Audio quality ------------------------------------------------------------------

    private val audioCapabilities by lazy { AudioCapabilities(getApplication()) }
    private val _outputDevice = MutableStateFlow<io.github.roggzuay.ondalune.data.model.AudioOutput?>(null)
    private val outputDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = refreshOutputDevice()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = refreshOutputDevice()
    }

    private fun refreshOutputDevice() {
        _outputDevice.value = audioCapabilities.output(audioEngine.routedOutput())
    }

    /** What changes the sound right now, in words; empty when nothing does. */
    private val activeProcessing: Flow<List<String>> by lazy {
        combine(sound.speedPitchState, sound.reverbState, sound.equalizerPreset, settings.customization) { sp, reverb, eq, prefs ->
            buildList {
                if (sp.speed != 1f) add("Speed ${"%.2f".format(sp.speed)}× (${sp.pitchMode.label.substringBefore(" (")})")
                if (sp.pitchMode == PitchCorrectionMode.INDEPENDENT_SEMITONES && sp.independentPitchRatio != 1f) {
                    add("Pitch ×${"%.2f".format(sp.independentPitchRatio)}")
                }
                if (reverb.enabled && reverb.preset != ReverbPreset.OFF) add("Reverb: ${reverb.preset.label}")
                if (eq != EqualizerPreset.FLAT_STUDIO) add("EQ: ${eq.label}")
                if (prefs.replayGainMode != ReplayGainMode.OFF) add("Volume levelling: ${prefs.replayGainMode.label.substringBefore(" (")}")
            }
        }
    }

    /**
     * The quality line under the cover and its details, from what is actually playing: the song's
     * own details, what the engine opened, any conversion by the server, the processing that is
     * on, and the output device.
     */
    val audioQuality: StateFlow<AudioQuality?> by lazy {
        combine(playback.currentTrack, audioEngine.playingStream, activeProcessing, _outputDevice, isPlayingOfflineFile) { track, playing, processing, device, offline ->
            track ?: return@combine null
            val server = streamServerFor(track)
            val convertedBy = server.takeUnless { offline || track.isOnDevice || it.isDemoServer || it.transcodeFormat == "RAW" }
                ?.let { s -> listOfNotNull(s.transcodeFormat, s.maxBitRate.takeIf { it > 0 }?.let { "up to $it kbps" }).joinToString(", ") }
            val opened = playing?.let { p ->
                OpenedStream(
                    mime = p.decoded?.mime.orEmpty(),
                    sampleRate = p.decoded?.sampleRate ?: 0,
                    channels = p.decoded?.channels ?: 0,
                    bitrate = p.decoded?.bitrate ?: 0,
                    bitsPerSample = p.decoded?.bitsPerSample ?: 0,
                    ownPipeline = p.ownPipeline,
                    outputSampleRate = p.outputSampleRate,
                    dolbyEngine = p.dolbyEngine,
                    decodedBits = p.decoded?.decodedBits ?: 0
                )
            }
            audioQualityOf(track, opened, convertedBy, processing, device, audioCapabilities.dolbyDecodable)
        }.onEach { refreshOutputDevice() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    /** The Dolby formats this phone decodes, by name. */
    val dolbyDecoders: List<String> get() = audioCapabilities.dolbyDecoders

    /** Whether Android's spatial audio applies to Ondalune's output now; null where there is none. */
    fun spatialAudioActive(): Boolean? = audioCapabilities.spatialAudioActive()

    // ---- Home shelves -------------------------------------------------------------------
    /** Server-side album orderings keyed by getAlbumList2 type (newest / recent / frequent). */
    private val homeOrder = HomeAlbumOrder(repository)

    /** Locally played track ids, most recent first (persisted; feeds "Jump back in"). */
    private val _recentTrackIds = MutableStateFlow(
        prefs.getString(PREF_RECENT_TRACKS, "").orEmpty().split(',').filter { it.isNotBlank() }
    )

    /** Today's Your Mix as (day, song ids): drawn once a day or by "New mix", and kept across launches. */
    private val _yourMixDeal = MutableStateFlow(
        prefs.getString(PREF_YOUR_MIX, "").orEmpty().split('|').let { parts ->
            (parts.first().toLongOrNull() ?: -1L) to parts.getOrNull(1).orEmpty().split(',').filter { it.isNotBlank() }
        }
    )

    private fun dealYourMix(library: List<SubsonicTrack>): List<SubsonicTrack> {
        val picks = yourMix(library, _recentTrackIds.value)
        val day = localEpochDay()
        prefs.edit().putString(PREF_YOUR_MIX, "$day|${picks.joinToString(",") { it.id }}").apply()
        _yourMixDeal.value = day to picks.map { it.id }
        return picks
    }

    /**
     * The songs Your Mix plays, so Home's collage shows them: today's deal, or a new one on a new
     * day (checked each minute) or when most of its songs have left the library.
     */
    private val dealtMixTracks: StateFlow<List<SubsonicTrack>> = combine(
        allServerTracks,
        _yourMixDeal,
        flow { while (true) { emit(localEpochDay()); delay(60_000L) } }.distinctUntilChanged()
    ) { library, (day, ids), today ->
        if (library.isEmpty()) return@combine emptyList()
        val byId = library.associateBy { it.id }
        val picks = ids.mapNotNull { byId[it] }
        if (day == today && picks.isNotEmpty() && picks.size * 2 >= ids.size) picks else dealYourMix(library)
    }.flowOn(Dispatchers.Default) // scoring the whole library is too slow for the main thread
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Narrow today's mix without replacing its saved deal when a source is selected. */
    val yourMixTracks: StateFlow<List<SubsonicTrack>> = combine(dealtMixTracks, tracks) { deal, library ->
        val available = library.mapTo(HashSet()) { it.serverId to it.id }
        deal.filter { (it.serverId to it.id) in available }
            .ifEmpty { yourMix(library, _recentTrackIds.value) }
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Plays Ondalune saw, by (serverId, trackId): play counts for sources that keep none (YouTube Music). */
    private val localPlayCounts: Flow<Map<Pair<Long, String>, Int>> = soundProfiles.history
        .map { plays -> plays.groupingBy { it.serverId to it.trackId }.eachCount() }

    val homeShelves: StateFlow<HomeShelves> = combine(
        tracks,
        combine(homeOrder.order, localPlayCounts) { order, plays -> order to plays },
        _recentTrackIds,
        songFeatures,
        yourMixTracks
    ) { trackList, (order, plays), recentIds, features, mix ->
        val albumsByYear = repository.deriveAlbums(trackList, AlbumListType.NEWEST)
        val albumsById = albumsByYear.associateBy { it.id }
        val tracksById = trackList.associateBy { it.id }
        fun serverOrdered(type: String) = order[type].orEmpty().mapNotNull { albumsById[it] }
        val day = localEpochDay()
        // Full lists: Home shows the first few of each, the shelf's "More" page shows all of it.
        val tracksByAlbum = trackList.groupBy { it.albumId }
        HomeShelves(
            jumpBackIn = recentIds.take(40).mapNotNull { tracksById[it] },
            recentlyAdded = serverOrdered("newest").ifEmpty { albumsByYear },
            favouriteTracks = trackList.filter { it.starred }.sortedByDescending { it.playCount },
            mostPlayed = mostPlayedAcross(trackList, plays)
                .ifEmpty { serverOrdered("frequent").flatMap { tracksByAlbum[it.id].orEmpty() }.take(200) },
            recentlyPlayed = serverOrdered("recent"),
            rediscover = albumsByYear.shuffled(kotlin.random.Random(day)).take(60),
            mixes = libraryMixes(trackList, recentIds, order["newest"].orEmpty(), seed = day, features = features),
            yourMix = mix.filter { tracksById[it.id]?.serverId == it.serverId }
        )
    }.flowOn(Dispatchers.Default) // whole-library work; keep it off the main thread
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeShelves())

    /** The library as Android Auto browses it; worked out only while a car is connected. */
    val autoLibrary: StateFlow<AutoLibrary> = combine(tracks, albums, playlists, homeShelves, downloadedIds) { songs, albumList, lists, home, downloaded ->
        AutoLibrary(songs, albumList, lists, home.yourMix, home.jumpBackIn, home.mostPlayed, downloaded)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AutoLibrary())

    /** Plays what the car asked for once the library is in memory: a car can start the app cold. */
    private fun playFromCar(pick: (AutoLibrary) -> AutoQueue?) {
        viewModelScope.launch {
            val library = withTimeoutOrNull(CAR_LIBRARY_WAIT_MS) { autoLibrary.first { !it.isEmpty } } ?: return@launch
            withContext(Dispatchers.Default) { pick(library) }?.let { playback.playTrack(it.start, it.tracks) }
        }
    }

    private val _homeIntroSeen = MutableStateFlow(prefs.getBoolean(PREF_HOME_INTRO_SEEN, false))
    /** Whether "A Home that learns" has been shown (once, when the library first has mixes). */
    val homeIntroSeen: StateFlow<Boolean> = _homeIntroSeen.asStateFlow()

    fun dismissHomeIntro() {
        _homeIntroSeen.value = true
        prefs.edit().putBoolean(PREF_HOME_INTRO_SEEN, true).apply()
    }

    private val _lyricIntroSeen = MutableStateFlow(prefs.getBoolean(PREF_LYRIC_INTRO_SEEN, false))
    /** Whether "Search the line, not the title" has been shown (once, after the Home intro). */
    val lyricIntroSeen: StateFlow<Boolean> = _lyricIntroSeen.asStateFlow()

    fun dismissLyricIntro() {
        _lyricIntroSeen.value = true
        prefs.edit().putBoolean(PREF_LYRIC_INTRO_SEEN, true).apply()
    }

    /** Plays a Home mix from its first song. */
    fun playMix(mix: LibraryMix) {
        if (mix.tracks.isEmpty()) return
        prefetchCovers(mix.tracks.take(2))
        playback.playInOrder(mix.tracks)
        _statusBanner.value = "${mix.title}: ${countOf(mix.tracks.size, "song")}"
    }

    private val _scrollToTopSignal = MutableStateFlow(0)
    /** Bumped when the current tab is tapped again at its root: lists scroll back to the top. */
    val scrollToTopSignal: StateFlow<Int> = _scrollToTopSignal.asStateFlow()

    /** Tapping the tab you're on: first back out of any open page, then scroll to the top. */
    fun reselectDestination() {
        val detailOpen = _openHomeShelf.value != null || _selectedAlbumDetailId.value != null ||
            _selectedArtistDetailId.value != null || _selectedGenreDetail.value != null || _selectedFolderDetail.value != null ||
            _selectedPlaylistDetailId.value != null
        if (detailOpen) {
            jumps.clear()
            _openHomeShelf.value = null
            _selectedAlbumDetailId.value = null
            _albumDetailOriginDestination.value = null
            _selectedArtistDetailId.value = null
            _selectedGenreDetail.value = null
            _selectedFolderDetail.value = null
            _selectedPlaylistDetailId.value = null
        } else {
            _scrollToTopSignal.value++
        }
    }

    private val _openHomeShelf = MutableStateFlow<HomeShelfKind?>(null)
    /** Home shelf whose full "More" list is open, if any. */
    val openHomeShelf: StateFlow<HomeShelfKind?> = _openHomeShelf.asStateFlow()

    fun openHomeShelf(kind: HomeShelfKind?) {
        _openHomeShelf.value = kind
    }

    private fun markFullSync(server: SubsonicServerConfig) {
        if (!server.isDemoServer) prefs.edit().putLong(PREF_FULL_SYNC_AT + server.id, System.currentTimeMillis()).apply()
    }

    /** Brings the companion sources (YouTube Music next to a server) up to date, in the background. */
    private fun syncCompanions() {
        viewModelScope.launch {
            val companions = repository.companionSources()
            companions.forEach { repository.syncServerCatalog(it) }
            if (companions.isNotEmpty()) refreshHomeShelves()
        }
    }

    /**
     * Home's album orders from every source in the library: [server] (or the server in use, when
     * [server] is a companion) and its companions, the sources taking turns in each shelf.
     */
    fun refreshHomeShelves(server: SubsonicServerConfig = activeServer(), withCompanions: Boolean = true): Job =
        viewModelScope.launch {
            val companions = repository.companionSources()
            val primary = if (companions.any { it.id == server.id }) activeServer() else server
            homeOrder.refresh(primary, companions, withCompanions)
        }

    /**
     * Back in the app: the server may have added music since (the app syncs on its own only once,
     * or on a schedule if one is set), so Home's orders and the songs of new albums are brought up
     * to date. Only the server is asked; YouTube Music answers on a sync.
     */
    fun refreshOnForeground() {
        viewModelScope.launch {
            val server = repository.activeServer() ?: return@launch
            refreshHomeShelves(server, withCompanions = false)
        }
    }

    private var playCountJob: Job? = null

    /**
     * A play counts once the song has really been heard for 30 seconds (most of a shorter one):
     * time paused or buffering doesn't add up, and skipping on before then counts nothing.
     */
    private suspend fun countPlayOnceHeard(track: SubsonicTrack, server: SubsonicServerConfig) {
        val needMs = if (track.durationSec in 1..33) track.durationSec * 900L else PlayCountAfterMs
        var heardMs = 0L
        while (heardMs < needMs) {
            delay(500L)
            if (playback.currentTrack.value?.id != track.id) return
            if (isPlaying.value && !isBuffering.value) heardMs += 500L
        }
        // Written down before the server is told anything. A scrobble can hang on the network for
        // seconds, and the sound this play is remembered by has to be the one it actually had, not
        // whatever the next song is being played with by the time the request comes back.
        // The controller answers to "Keep a history of sounds" itself, so there is no second
        // check here deciding the same thing.
        runCatching { soundProfiles.recordPlay(track) }
        // "Report plays to your server" is about the server, so only the server's two scrobbles
        // hang off it. The history of sounds and the listening figures are this phone's own, and
        // used to vanish along with them.
        if (settings.customization.value.autoScrobble) {
            repository.recordPlay(server, track)
            listenBrainz.submit(track)
        }
    }

    private fun recordPlayed(trackId: String) {
        // Kept longer than "Jump back in" shows, so shuffles can move recent songs back.
        val updated = (listOf(trackId) + _recentTrackIds.value.filterNot { it == trackId }).take(200)
        _recentTrackIds.value = updated
        prefs.edit().putString(PREF_RECENT_TRACKS, updated.joinToString(",")).apply()
    }

    val genres: StateFlow<List<SubsonicGenre>> = tracks.map { trackList ->
        repository.deriveGenres(trackList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<SubsonicFolder>> = tracks.map { trackList ->
        repository.deriveFolders(trackList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * The search as the library filters below see it.
     *
     * Typing is not a search. Without this, every keystroke rescored the whole library six times
     * over — once per filtered list — on the main thread. Clearing is not held back, so emptying
     * the box restores the full lists at once.
     */
    @OptIn(FlowPreview::class)
    private val debouncedQuery: Flow<String> = _searchQuery
        .debounce { if (it.isEmpty()) 0L else 180L }
        .distinctUntilChanged()

    val lyricResults: StateFlow<List<io.github.roggzuay.ondalune.data.lyrics.LyricHit>> =
        io.github.roggzuay.ondalune.data.lyrics.lyricSearchResults(
            tracks = tracks,
            query = _searchQuery,
            store = io.github.roggzuay.ondalune.data.lyrics.LyricsStore(application),
        ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Songs from YouTube Music's whole catalogue for the search, beyond the library: asked once
     * typing pauses, and only with YouTube Music in the library and not filtered out.
     */
    @OptIn(FlowPreview::class)
    private val catalogFound: Flow<List<SubsonicTrack>> = combine(
        _searchQuery.debounce { if (it.isBlank()) 0L else 450L }.map { it.trim() }.distinctUntilChanged(),
        combine(sources, librarySourceIds, _libraryFilters) { all, ids, f -> catalogSearchSource(all, ids, onlySource(f, ids)) }
            .distinctUntilChanged()
    ) { query, source -> query to source }
        .flatMapLatest { (query, source) ->
            flow {
                emit(emptyList())
                if (source != null && query.length >= 2) emit(repository.searchCatalog(source, query))
            }
        }

    /** [catalogFound] less what is in the library, so a song hearted from it moves up to Songs. */
    val catalogResults: StateFlow<List<SubsonicTrack>> = combine(catalogFound, allServerTracks, ::notInLibrary)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredTracks: StateFlow<List<SubsonicTrack>> = combine(
        tracks,
        debouncedQuery
    ) { trackList, query ->
        LibraryQueries.searchTracks(trackList, query)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredAlbums: StateFlow<List<SubsonicAlbum>> = combine(
        albums,
        debouncedQuery
    ) { albumList, query ->
        LibraryQueries.searchAlbums(albumList, query)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredArtists: StateFlow<List<SubsonicArtist>> = combine(
        artists,
        debouncedQuery
    ) { artistList, query ->
        LibraryQueries.searchArtists(artistList, query)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredPlaylists: StateFlow<List<SubsonicPlaylist>> = combine(
        playlists,
        debouncedQuery
    ) { playlistList, query ->
        LibraryQueries.searchPlaylists(playlistList, query)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredGenres: StateFlow<List<SubsonicGenre>> = combine(
        genres,
        debouncedQuery
    ) { genreList, query ->
        LibraryQueries.searchGenres(genreList, query)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredFolders: StateFlow<List<SubsonicFolder>> = combine(
        folders,
        debouncedQuery
    ) { folderList, query ->
        LibraryQueries.searchFolders(folderList, query)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** This phone's own engine, under whatever is routing the music (see [routedEngine]). */
    private val localEngine = object : PlaybackEngine {
        override val isPlaying get() = audioEngine.isPlaying
        override val positionMs get() = audioEngine.positionMs
        override fun play(track: SubsonicTrack, server: SubsonicServerConfig, eq: EqualizerPreset) =
            audioEngine.playTrack(track, server, eq)
        override fun togglePlayPause() = audioEngine.togglePlayPause()
        override fun pause() = audioEngine.pausePlayback()
        override fun seekTo(positionMs: Long) = audioEngine.seekTo(positionMs)
        override fun setOutputVolume(volume: Float) = audioEngine.setOutputVolume(volume)
        override fun expectNextTrack(trackId: String?) = audioEngine.expectNextTrack(trackId)
    }

    /** Casting, in the builds that have it; a plain no in the ones that don't. */
    val cast = createCastGateway(application)

    /** Decides whether a song plays here or somewhere else (see [RoutedPlaybackEngine]). */
    private val routedEngine = RoutedPlaybackEngine(
        local = localEngine,
        cast = cast,
        streamUrlFor = { track, server ->
            io.github.roggzuay.ondalune.data.source.MusicSources
                .forServer(application, client, server)
                .playablePath(server, track)
        },
        coverUrlFor = { it.coverArtUrl },
        scope = viewModelScope,
        showBanner = { _statusBanner.value = it }
    )

    val loops: LoopController by lazy { LoopController(prefs, database.dao(), viewModelScope, object : LoopPlayback {
        override val loopState = audioEngine.loopState
        override fun canLoop() = !routedEngine.casting && audioEngine.canLoop()
        override fun isPlaying() = routedEngine.isPlaying.value
        override fun audiblePositionMs() = audioEngine.audiblePositionMs()
        override fun triggerLoop(startSongMs: Long, lengthMs: Long, repeats: Int) =
            audioEngine.triggerLoop(startSongMs, lengthMs, repeats)
        override fun loopAt(startSongMs: Long, lengthMs: Long, repeats: Int) =
            audioEngine.loopAt(startSongMs, lengthMs, repeats)
        override fun rearmLoop(lengthMs: Long, repeats: Int) = audioEngine.rearmLoop(lengthMs, repeats)
        override fun stopLoop() = audioEngine.stopLoop()
        override fun scheduleLoops(loops: List<io.github.roggzuay.ondalune.data.recipe.Moment.Loop>) = audioEngine.scheduleLoops(loops)
    }, { playback.currentTrack.value }, { playback.currentTrack.value?.let { songFeatures.value[it.id] } }) }

    private val songWaveforms by lazy { io.github.roggzuay.ondalune.audio.SongWaveforms(getApplication<Application>()) }

    /** The playing song's waveform for the Loop card; null while it streams with no copy on the phone, or can't loop. */
    suspend fun currentSongWaveform(): FloatArray? {
        // No decoding a song the card can't loop: casting, Dolby and the fallback player.
        if (routedEngine.casting || audioEngine.loopIsOutForThisSong()) return null
        val track = playback.currentTrack.value ?: return null
        val path = audioEngine.songFileOnPhone(track, streamServerFor(track)) ?: return null
        return songWaveforms.of(path)
    }

    /** The queue and what plays next. Declared after the library flows it reads. */
    val playback = PlaybackCoordinator(
        engine = routedEngine,
        host = object : PlaybackHost {
            override val library get() = tracks.value
            override val allTracks get() = allServerTracks.value
            override val settings get() = this@OndaluneViewModel.settings.customization.value
            override val equalizer get() = sound.equalizerPreset.value
            override val recentTrackIds get() = _recentTrackIds.value
            override val songFeatures get() = this@OndaluneViewModel.songFeatures.value
            override fun serverFor(track: SubsonicTrack) = streamServerFor(track)
            override fun onTrackStarted(track: SubsonicTrack, server: SubsonicServerConfig) {
                lyrics.loadLyricsForTrack(track)
                listenBrainz.nowPlaying(track)
                // Here, not on a flow of the current track: playing the song you are already on
                // is exactly what the Sound Profiles card does, and a StateFlow never emits an
                // equal value, so that replay would never reach the saved sound.
                loops.onTrackChanged()
                soundProfiles.onTrackStarted(track, this@OndaluneViewModel.settings.customization.value.autoApplySoundProfiles)
                playCountJob?.cancel()
                playCountJob = viewModelScope.launch { countPlayOnceHeard(track, server) }
            }
            override fun showBanner(message: String) { _statusBanner.value = message }
            override fun saveLastPlayed(trackId: String) = prefs.edit().putString("last_played_track_id", trackId).apply()
            override fun saveQueue(trackIds: List<String>) = prefs.edit().putString("saved_queue_ids", trackIds.joinToString(",")).apply()
            override fun saveRepeatMode(mode: RepeatMode) = prefs.edit().putString("repeat_mode", mode.name).apply()
        },
        scope = viewModelScope,
        initialShuffleMode = runCatching { ShuffleMode.valueOf(prefs.getString("shuffle_mode", ShuffleMode.OFF.name)!!) }
            .getOrDefault(ShuffleMode.OFF),
        // "repeat_one_enabled" was the old boolean key: a true there starts on Repeat one.
        initialRepeatMode = runCatching { RepeatMode.valueOf(prefs.getString("repeat_mode", null)!!) }
            .getOrElse { if (prefs.getBoolean("repeat_one_enabled", false)) RepeatMode.ONE else RepeatMode.OFF }
    )

    val playingFromPlaylist: StateFlow<SubsonicPlaylist?> = combine(playback.queuePlaylistId, playlists) { id, all ->
        all.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        soundProfiles.onRecipeApplied = loops::setRecipeMoments
        viewModelScope.launch {
            combine(routedEngine.isPlaying, routedEngine.positionMs, cast.state, songFeatures) { _, _, _, _ -> Unit }
                .collect { loops.refresh() }
        }
        if (settings.customization.value.songAnalysis) startSongAnalysis()
        // Motion artwork: each new album that plays is looked up (off the main thread, never in
        // playback's way); the background library run follows the settings.
        viewModelScope.launch {
            playback.currentTrack.filterNotNull().distinctUntilChangedBy { MotionIdentity.of(it).releaseKey }.collectLatest { track ->
                runCatching { motionArtwork.resolve(track, serverFor(track)) }
            }
        }
        viewModelScope.launch {
            settings.customization.map { it.motionArtwork }.distinctUntilChanged().collect { motion ->
                MotionArtworkWorker.schedule(getApplication(), motion)
                withContext(Dispatchers.IO) { motionArtwork.enforceLimit() }
            }
        }
        // Every cover and artist photo is kept on the phone, so browsing doesn't wait on them.
        viewModelScope.launch {
            allServerTracks.distinctUntilChangedBy { it.size }.collectLatest { tracks ->
                if (tracks.isEmpty()) return@collectLatest
                delay(3_000L)
                ArtworkStore.saveAll(getApplication(), tracks) {
                    audioEngine.isBuffering.value || isPlaying.value && !isPlayingOfflineFile.value &&
                        playback.currentTrack.value?.let { audioEngine.hasSavedCopy(it) } != true
                }
                downloadManager.refreshStorageSummary(_activeServerId.value)
            }
        }
        // The next songs in the queue are saved ahead (as many as the read-ahead setting says, one
        // on mobile data); a new queue or a reshuffle starts over from the new next songs.
        viewModelScope.launch {
            combine(playback.playbackQueue, playback.currentTrack, settings.customization) { queue, current, prefs ->
                val at = queue.indexOfFirst { it.id == current?.id }
                val count = if (onMobileData()) 1 else prefs.readAheadTrackBuffer
                if (current == null || at < 0) emptyList() else queue.drop(at + 1).take(count).map { it.id }
            }.distinctUntilChanged().collectLatest { ids ->
                if (ids.isEmpty()) return@collectLatest
                delay(1_500L)
                val byId = playback.playbackQueue.value.associateBy { it.id }
                val upcoming = ids.mapNotNull { byId[it] }.map { it to streamServerFor(it) }
                runCatching { audioEngine.cacheAhead(upcoming, keep = settings.customization.value.readAheadTrackBuffer * 2 + 2) }
                downloadManager.refreshStorageSummary(_activeServerId.value)
            }
        }
        // The storage figures follow the saving as it goes, every few seconds at most.
        viewModelScope.launch {
            combine(songsAhead, coversSaved) { songs, covers -> songs.ready + covers.saved }
                .distinctUntilChanged()
                .conflate()
                .collect {
                    downloadManager.refreshStorageSummary(_activeServerId.value)
                    delay(3_000L)
                }
        }
        // Confirmation banners ("Reverb set to…", "Added to queue") clear themselves; only the live
        // sync counter stays up while the sync runs.
        viewModelScope.launch {
            _statusBanner.collectLatest { message ->
                if (message == null) return@collectLatest
                delay(BannerTimeoutMs)
                while (_isCutoutSyncActive.value && _isSyncing.value) delay(500L)
                if (_statusBanner.value == message) _statusBanner.value = null
            }
        }
        viewModelScope.launch {
            combine(playback.currentTrack, isPlaying) { track, playing -> if (playing) track?.id else null }
                .filterNotNull()
                .distinctUntilChanged()
                .collect { recordPlayed(it) }
        }
        audioEngine.pauseOnHeadphoneDisconnect = settings.customization.value.pauseOnHeadphoneDisconnect
        audioEngine.crossfeed = settings.customization.value.crossfeed
        audioEngine.vinylMode = settings.customization.value.vinylMode
        sound.applyToEngine()

        // A device joining or leaving moves the music, and says where it went.
        cast.enabled = settings.customization.value.castEnabled
        cast.onTrackEnded { playback.onTrackEnded() }
        cast.onFailure { _statusBanner.value = it }
        viewModelScope.launch {
            var wasConnected = false
            cast.state.collect { state ->
                if (state.connected && !wasConnected) {
                    routedEngine.onCastConnected(
                        current = playback.currentTrack.value,
                        server = playback.currentTrack.value?.let { streamServerFor(it) },
                        positionMs = audioEngine.positionMs.value,
                        wasPlaying = audioEngine.isPlaying.value
                    )
                } else if (!state.connected && wasConnected) {
                    routedEngine.onCastDisconnected { track, server, at ->
                        _statusBanner.value = "Back on this $deviceWord"
                        audioEngine.playTrack(track, server, sound.equalizerPreset.value, startMs = at)
                    }
                }
                wasConnected = state.connected
            }
        }
        audioEngine.onTrackEnded = { playback.onTrackEnded() }
        audioEngine.onTrackUnplayable = { track, message -> playback.onTrackUnplayable(track, message) }
        // Gapless and crossfade: the engine lines up whatever plays next and moves on by itself.
        audioEngine.nextTrackProvider = { playback.nextForEngine() }
        audioEngine.onTrackAdvanced = { track -> playback.onEngineAdvanced(track) }
        viewModelScope.launch {
            settings.customization.collect { s ->
                audioEngine.crossfadeMs = s.crossfadeSeconds * 1000
                audioEngine.gaplessEnabled = s.gaplessPlayback
                audioEngine.replayGainMode = s.replayGainMode
                audioEngine.dolbyPassthroughEnabled = s.dolbyPassthrough
            }
        }
        OndaluneMediaBridge.onCommand = bridgeCommand
        OndaluneMediaBridge.onSeekTo = bridgeSeek
        OndaluneMediaBridge.onPlayFromMediaId = bridgePlayMediaId
        OndaluneMediaBridge.onPlayFromSearch = bridgePlaySearch
        updates.refreshUpdateInfo()
        UpdateCheckWorker.schedule(application, settings.customization.value.checkForUpdates)
        LibrarySyncWorker.schedule(application, settings.customization.value.librarySyncHours)
        LyricsIndexWorker.load(application)
        LyricsIndexWorker.schedule(application, settings.customization.value.indexServerLyrics)
        viewModelScope.launch {
            val activeServer = repository.ensureSeeded()
            _activeServerId.value = activeServer.id
            downloadManager.refreshStorageSummary(activeServer.id)
            resumeInterruptedDownloads(activeServer)
            _pingDiagnostic.value = repository.pingAndInspect(activeServer).copy(serverId = activeServer.id)
            val lastFull = prefs.getLong(PREF_FULL_SYNC_AT + activeServer.id, 0L)
            if (shouldSyncOnLaunch(lastFull, activeServer.isDemoServer)) {
                afterLaunchIntro()
                triggerQuickSync(activeServer)
            }
        }
        // The quality details name the output device; follow headphones and speakers coming and going.
        getApplication<Application>().getSystemService(AudioManager::class.java)?.registerAudioDeviceCallback(outputDeviceCallback, null)
        viewModelScope.launch {
            // 1.5.0 added every audio file on the phone; now only picked folders count.
            if (repository.removeWholePhoneScanSongs() > 0) {
                _statusBanner.value = "Music on this $deviceWord now comes from folders you pick: add them in Settings → Music sources"
            }
            // Songs added, changed or removed while the app was closed.
            if (settings.customization.value.rescanFoldersOnLaunch) {
                afterLaunchIntro()
                musicFolders.scanFolders(repository.localFolders())
            }
        }
        viewModelScope.launch {
            tracks.collect { list ->
                // Only bring back the song you last played. With nothing to resume, nothing is
                // current and the mini player stays hidden until you play something.
                val savedTrackId = prefs.getString("last_played_track_id", null)
                    ?.takeIf { settings.customization.value.resumePlaybackOnLaunch }
                playback.onLibraryChanged(list, savedTrackId)?.let { lyrics.loadLyricsForTrack(it) }
            }
        }
        viewModelScope.launch {
            combine(
                playback.currentTrack,
                isPlaying,
                afterTheScreen(settings.customization),
                durationMs,
                playbackSpeed
            ) { track, playing, settings, durMs, speed ->
                listOf(track, playing, settings, durMs, speed)
            }.collect { values ->
                val track = values[0] as? SubsonicTrack
                val playing = values[1] as Boolean
                val settings = values[2] as PlayerCustomizationSettings
                val durMs = values[3] as Long
                val speed = values[4] as Float
                OndaluneMediaBridge.syncPlaybackAndThemeState(
                    context = getApplication(),
                    track = track,
                    isPlaying = playing,
                    settings = settings,
                    positionMs = positionMs.value,
                    durationMs = durMs,
                    playbackSpeed = speed,
                    isBuffering = isBuffering.value
                )
            }
        }
        viewModelScope.launch {
            var lastBridgeSyncMs = 0L
            positionMs.collect { pos ->
                val now = System.currentTimeMillis()
                if (now - lastBridgeSyncMs >= 900L || pos == 0L) {
                    lastBridgeSyncMs = now
                    OndaluneMediaBridge.updatePlaybackProgress(
                        context = getApplication(),
                        positionMs = pos,
                        durationMs = durationMs.value,
                        isPlaying = isPlaying.value,
                        playbackSpeed = playbackSpeed.value,
                        isBuffering = isBuffering.value
                    )
                }
            }
        }
    }

    fun activeServer(): SubsonicServerConfig {
        return servers.value.firstOrNull { it.isActive }
            ?: servers.value.firstOrNull()
            ?: DemoSubsonicCatalog.createDefaultDemoServer()
    }

    fun selectDestination(destination: PrimaryDestination) {
        jumps.clear()
        showDestination(destination)
    }

    private fun showDestination(destination: PrimaryDestination) {
        _currentDestination.value = destination
        _openHomeShelf.value = null
        _selectedAlbumDetailId.value = null
        _albumDetailOriginDestination.value = null
        _selectedArtistDetailId.value = null
        _selectedGenreDetail.value = null
        _selectedFolderDetail.value = null
        _selectedPlaylistDetailId.value = null
    }

    /** Collapses the player and runs [open], remembering the current view for Back from [page]. */
    private fun jumpTo(page: String, open: () -> Unit) {
        val from = Jump(
            page, _currentDestination.value, _openHomeShelf.value, _selectedAlbumDetailId.value,
            _selectedArtistDetailId.value, _selectedGenreDetail.value, _selectedFolderDetail.value,
            _selectedPlaylistDetailId.value
        )
        _isPlayerExpanded.value = false
        open()
        jumps.addLast(from)
    }

    /** Back from [page]: if a jump opened it, restores the view the jump left and returns true. */
    private fun returnFromJump(page: String): Boolean {
        if (jumps.lastOrNull()?.page != page) return false
        val from = jumps.removeLast()
        _currentDestination.value = from.destination
        _openHomeShelf.value = from.shelf
        _selectedAlbumDetailId.value = from.albumId
        _albumDetailOriginDestination.value = null
        _selectedArtistDetailId.value = from.artistId
        _selectedGenreDetail.value = from.genre
        _selectedFolderDetail.value = from.folder
        _selectedPlaylistDetailId.value = from.playlistId
        return true
    }

    fun selectAlbumListType(type: AlbumListType) {
        // The whole library is local now; list types are just orderings of it.
        _selectedAlbumListType.value = type
    }

    /**
     * Triggers a quick catalog sync and activates the Material 3 Expressive morphing icon
     * popping from the top-center camera cutout area.
     */
    fun triggerQuickSync(server: SubsonicServerConfig = activeServer()) {
        updates.refreshUpdateInfo(force = true) // pulling Home down also looks for a new version
        // Pulling again while this server is still syncing only started the sync over, so the new
        // music took several pulls to arrive.
        if (cutoutSyncJob?.isActive == true && cutoutSyncServerId == server.id) return
        cutoutSyncJob?.cancel()
        cutoutSyncServerId = server.id
        cutoutSyncJob = viewModelScope.launch {
            _isCutoutSyncActive.value = true
            _isSyncing.value = true
            val diag = repository.pingAndInspect(server)
            _pingDiagnostic.value = diag.copy(serverId = server.id)
            // The server answers in pages; the pacer turns them into a steady climb.
            val found = java.util.concurrent.atomic.AtomicInteger(0) // written from the network thread
            val pacer = SyncCountPacer(SystemClock.uptimeMillis())
            var shown = 0
            _statusBanner.value = "Syncing library…"
            val counter = launch {
                while (true) {
                    val next = pacer.next(found.get(), SystemClock.uptimeMillis())
                    if (next != shown) {
                        shown = next
                        _statusBanner.value = "Syncing library… ${countOf(shown, "song")}"
                    }
                    delay(32L)
                }
            }
            val syncedCount = repository.syncServerCatalog(server) { n -> found.set(n) }
            found.set(syncedCount)
            pacer.finish(syncedCount, SystemClock.uptimeMillis())
            withTimeoutOrNull(1500L) { while (shown < syncedCount) delay(32L) }
            counter.cancel()
            markFullSync(server)
            refreshHomeShelves(server, withCompanions = false).join() // syncCompanions() asks YouTube Music next
            syncCompanions()
            _isSyncing.value = false
            _statusBanner.value = "Synced ${countOf(syncedCount, "track")} from ${server.name}"
            delay(450L)
            _isCutoutSyncActive.value = false
        }
    }

    fun selectLibraryFilterTab(tab: LibraryFilterTab) {
        _libraryFilterTab.value = tab
        val tabPref = getTabPreference(tab.name)
        _libraryViewMode.value = tabPref.viewMode
        _librarySortOption.value = tabPref.sortOption
        jumps.clear()
        _selectedAlbumDetailId.value = null
        _albumDetailOriginDestination.value = null
        _selectedArtistDetailId.value = null
        _selectedGenreDetail.value = null
        _selectedFolderDetail.value = null
    }

    fun getTabPreference(categoryKey: String): TabDisplayPreference {
        val key = categoryKey.uppercase()
        return settings.tabPreferences.value[key] ?: TabDisplayPreference.defaultForCategory(key)
    }

    fun setCategoryViewMode(categoryKey: String, mode: LibraryViewMode) {
        val key = categoryKey.uppercase()
        val current = getTabPreference(key)
        val updated = current.copy(viewMode = mode)
        settings.putTab(key, updated)
        if (_libraryFilterTab.value.name == key) {
            _libraryViewMode.value = mode
        }
    }

    fun setCategorySortOption(categoryKey: String, option: LibrarySortOption) {
        val key = categoryKey.uppercase()
        val current = getTabPreference(key)
        // Automatically adjust ascending default when switching to NAME_DESC vs NAME_ASC
        val nextAsc = when (option) {
            LibrarySortOption.NAME_DESC -> false
            LibrarySortOption.YEAR_NEWEST,
            LibrarySortOption.MOST_PLAYED,
            LibrarySortOption.TRACK_COUNT,
            LibrarySortOption.ALBUM_COUNT,
            LibrarySortOption.DATE_MODIFIED,
            LibrarySortOption.RECENTLY_FAVOURITED -> false
            LibrarySortOption.NAME_ASC,
            LibrarySortOption.ARTIST,
            LibrarySortOption.ALBUM,
            LibrarySortOption.TRACK_NUMBER -> true
            else -> current.ascending
        }
        val updated = current.copy(sortOption = option, ascending = nextAsc)
        settings.putTab(key, updated)
        if (_libraryFilterTab.value.name == key) {
            _librarySortOption.value = option
        }
    }

    fun toggleCategorySortDirection(categoryKey: String) {
        val key = categoryKey.uppercase()
        val current = getTabPreference(key)
        val nextAsc = !current.ascending
        val normalizedOption = if (current.sortOption == LibrarySortOption.NAME_DESC) {
            LibrarySortOption.NAME_ASC
        } else {
            current.sortOption
        }
        val updated = current.copy(sortOption = normalizedOption, ascending = nextAsc)
        settings.putTab(key, updated)
    }

    fun setCategoryGridColumns(categoryKey: String, columns: Int) {
        val key = categoryKey.uppercase()
        val clamped = columns.coerceIn(2, 4)
        val current = getTabPreference(key)
        val updated = current.copy(gridColumns = clamped)
        settings.putTab(key, updated)
    }

    fun setLibraryViewMode(mode: LibraryViewMode) {
        _libraryViewMode.value = mode
        setCategoryViewMode(_libraryFilterTab.value.name, mode)
    }

    fun setLibrarySortOption(option: LibrarySortOption) {
        _librarySortOption.value = option
        setCategorySortOption(_libraryFilterTab.value.name, option)
    }

    fun selectFavouritesFilterTab(tab: FavouritesFilterTab) {
        _favouritesFilterTab.value = tab
    }

    /** The search in the field led somewhere: it goes on the recent list. */
    fun rememberSearch() = recentSearches.add(_searchQuery.value)

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        remoteSearchJob?.cancel()
        val trimmed = query.trim()
        val server = activeServer()
        if (!server.isDemoServer && server.source == SourceType.SUBSONIC && trimmed.length >= 2) {
            remoteSearchJob = viewModelScope.launch {
                delay(220L)
                val remoteHits = client.searchRemote(server, trimmed)
                if (remoteHits.isNotEmpty()) {
                    database.dao().insertTracks(remoteHits)
                }
            }
        }
    }

    fun openAlbumDetail(albumId: String?) {
        if (albumId != null) {
            if (_albumDetailOriginDestination.value == null) {
                _albumDetailOriginDestination.value = _currentDestination.value
            }
            _selectedAlbumDetailId.value = albumId
        } else {
            if (returnFromJump("album:${_selectedAlbumDetailId.value}")) return
            _selectedAlbumDetailId.value = null
            val origin = _albumDetailOriginDestination.value
            if (origin != null) {
                _currentDestination.value = origin
                _albumDetailOriginDestination.value = null
            }
        }
    }

    /** Similar artists the server named for each opened artist (ids, keyed by the opened id). */
    private val _similarArtistIds = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val similarArtistIds: StateFlow<Map<String, List<String>>> = _similarArtistIds.asStateFlow()

    private val _favouriteArtistIds = MutableStateFlow(prefs.getStringSet(PREF_FAVOURITE_ARTISTS, emptySet()).orEmpty().toSet())
    /** Artists starred from their page; kept here and starred on the server too. */
    val favouriteArtistIds: StateFlow<Set<String>> = _favouriteArtistIds.asStateFlow()

    fun toggleFavouriteArtist(artist: SubsonicArtist) {
        val favourite = artist.id !in _favouriteArtistIds.value
        val updated = if (favourite) _favouriteArtistIds.value + artist.id else _favouriteArtistIds.value - artist.id
        _favouriteArtistIds.value = updated
        prefs.edit().putStringSet(PREF_FAVOURITE_ARTISTS, updated).apply()
        val server = activeServer()
        if (server.isDemoServer) return
        val named = tracks.value.filter { it.artist.equals(artist.name, ignoreCase = true) }
        if (named.isNotEmpty() && named.all { it.isOnDevice }) return // only on this phone: the heart stays in the app
        val rawId = named.firstOrNull { !it.isOnDevice }?.artistId?.ifBlank { null } ?: artist.id
        viewModelScope.launch { repository.setArtistFavourite(server, rawId, favourite) }
    }

    fun openArtistDetail(artistId: String?) {
        if (artistId == null && returnFromJump("artist:${_selectedArtistDetailId.value}")) return
        _selectedArtistDetailId.value = artistId
        if (artistId != null) {
            val matchedArtist = artists.value.find { it.id == artistId }
            val artistTracks = tracks.value.filter {
                it.artistId == artistId || it.artist.equals(matchedArtist?.name.orEmpty(), ignoreCase = true)
            }
            // An artist on both a server and this phone is looked up on the server.
            val sample = artistTracks.firstOrNull { !it.isOnDevice } ?: artistTracks.firstOrNull()
            val server = sample?.let(::serverFor) ?: activeServer()
            if (!server.isDemoServer) {
                val rawArtistId = sample?.artistId?.ifBlank { artistId } ?: artistId
                viewModelScope.launch {
                    val similar = repository.enrichArtistMetadata(
                        server = server,
                        artistId = rawArtistId,
                        artistName = matchedArtist?.name.orEmpty()
                    )
                    if (similar.isNotEmpty()) _similarArtistIds.value += (artistId to similar)
                }
            }
        }
    }

    /** From the player: collapse it and land on the playing track's artist page in Artists. */
    fun openArtistFromTrack(track: SubsonicTrack) = openArtistByName(track.artistId, track.artist)

    /** Opens the artist's page on the Artists tab; Back returns to where you were. */
    fun openArtistByName(artistId: String, name: String) {
        val artist = artists.value.find { artistId.isNotBlank() && it.id == artistId }
            ?: artists.value.find { it.name.equals(name, ignoreCase = true) }
            ?: return
        jumpTo("artist:${artist.id}") {
            showDestination(PrimaryDestination.ARTISTS)
            openArtistDetail(artist.id)
        }
    }

    fun openPlaylistDetail(playlistId: String?) {
        if (playlistId == null && returnFromJump("playlist:${_selectedPlaylistDetailId.value}")) return
        _selectedPlaylistDetailId.value = playlistId
    }

    /** Opens the playlist's page on the Playlists tab; Back returns to where you were. */
    fun openPlaylistAnywhere(playlistId: String) = jumpTo("playlist:$playlistId") {
        showDestination(PrimaryDestination.PLAYLISTS)
        _selectedPlaylistDetailId.value = playlistId
    }

    fun openGenreDetail(genreName: String?) {
        _selectedGenreDetail.value = genreName
    }

    fun openFolderDetail(folderPath: String?) {
        _selectedFolderDetail.value = folderPath
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _isPlayerExpanded.value = expanded
    }

    fun setSonicLabSheetOpen(open: Boolean) {
        _isSonicLabSheetOpen.value = open
    }

    /** Headphone crossfeed: kept in settings, handed to the engine. */
    fun setCrossfeed(level: io.github.roggzuay.ondalune.data.model.CrossfeedLevel) {
        settings.setCrossfeed(level)
        audioEngine.crossfeed = level
    }

    /**
     * Casting: off until it is asked for. Switching it on starts the Cast framework; switching it
     * off stops the session and nothing looks for a device again.
     */
    fun setCastEnabled(enabled: Boolean) {
        settings.setCastEnabled(enabled)
        cast.enabled = enabled
        if (!enabled) {
            cast.stop()
            cast.detach()
        } else {
            _statusBanner.value = "Looking for devices on your network"
        }
    }

    /** Vinyl mode: kept in settings, handed to the engine. */
    fun setVinylMode(mode: io.github.roggzuay.ondalune.data.model.VinylMode) {
        settings.setVinylMode(mode)
        audioEngine.vinylMode = mode
        // Switching it on mid-song drops the needle, so you hear what you just chose.
        if (mode != io.github.roggzuay.ondalune.data.model.VinylMode.OFF) audioEngine.dropNeedle()
    }

    /** The three bands of what is playing, for the Reactive backdrop. */
    fun readAudioLevels(out: FloatArray) = audioEngine.audioLevels(out)

    /** On only while a backdrop that moves with the music is on screen. */
    fun setAudioLevelsWanted(wanted: Boolean) {
        audioEngine.levelsWanted = wanted
        if (!wanted) audioEngine.clearAudioLevels()
    }

    fun setSoundProfilesOpen(open: Boolean) {
        _isSoundProfilesOpen.value = open
    }

    fun setMixSeedOpen(open: Boolean) {
        _mixSeedOpen.value = open
    }

    /** The decades the library actually has songs from, newest first. */
    val libraryDecades: StateFlow<List<Int>> = allServerTracks
        .map { list ->
            list.asSequence()
                .map { it.year }
                .filter { it in 1900..2100 }
                .map { (it / 10) * 10 }
                .distinct()
                .sortedDescending()
                .toList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Plays a mix made from the dials. */
    fun playMixSeed(seed: io.github.roggzuay.ondalune.data.model.MixSeed) {
        val picks = io.github.roggzuay.ondalune.data.model.mixFromSeed(
            library = allServerTracks.value,
            seed = seed,
            recentIds = _recentTrackIds.value,
            features = songFeatures.value
        )
        if (picks.isEmpty()) {
            _statusBanner.value = "Nothing in your library fits that"
            return
        }
        _mixSeedOpen.value = false
        _statusBanner.value = seed.title
        playback.playInOrder(picks)
    }

    /**
     * The long press on the player's speed button. It resets the sound and, with it, forgets the
     * sound that was in force before a saved one went on: you have just said what you want.
     */
    fun resetSoundByHand() {
        // Called off first: a slide still running would otherwise write a frame over the reset and
        // leave the sound somewhere between where it was and where it was going.
        soundProfiles.onSoundResetByHand()
        sound.resetSpeedAndPitch()
        sound.resetReverbToDry()
    }

    fun resetAllSound() {
        soundProfiles.onSoundResetByHand()
        sound.resetEqAndEffects()
        setCrossfeed(io.github.roggzuay.ondalune.data.model.CrossfeedLevel.OFF)
        setVinylMode(io.github.roggzuay.ondalune.data.model.VinylMode.OFF)
        loops.stop()
    }

    /** Says something on the status banner, for parts of the UI that have no other way to. */
    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    /**
     * The line of the song playing right now, for the shareable card. Empty when the song has no
     * timed lyrics, or when nothing has reached a line yet.
     */
    fun currentLyricLine(): String {
        val lines = lyrics.currentLyrics.value
        if (lines.isEmpty()) return ""
        val at = audiblePositionMs()
        return lines.lastOrNull { it.timeMs in 0..at }?.text.orEmpty()
    }

    fun setShareSongOpen(open: Boolean) {
        _shareSongOpen.value = open && playback.currentTrack.value != null
    }

    fun setListeningStatsOpen(open: Boolean) {
        _isListeningStatsOpen.value = open
    }

    fun setStatsWindow(window: io.github.roggzuay.ondalune.data.model.StatsWindow) {
        _statsWindow.value = window
    }

    /** The first play Ondalune wrote down on this phone; 0 before there is one. */
    val countingSince: StateFlow<Long> = soundProfiles.history
        .map { history -> history.minOfOrNull { it.playedAt } ?: 0L }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    /** Saves the sound as it stands, for the playing song or for its album. */
    fun saveSoundProfile(profileScope: io.github.roggzuay.ondalune.data.model.SoundProfileScope) {
        val track = playback.currentTrack.value ?: return
        val snapshot = sound.pendingSave.value ?: sound.currentSnapshot()
        soundProfiles.save(track, profileScope, snapshot)
        _statusBanner.value = when (profileScope) {
            io.github.roggzuay.ondalune.data.model.SoundProfileScope.TRACK -> "Saved this sound for \"${track.title}\""
            io.github.roggzuay.ondalune.data.model.SoundProfileScope.ALBUM -> "Saved this sound for ${track.album}"
        }
    }

    /** Forgets a saved sound. */
    fun forgetSoundProfile(profile: io.github.roggzuay.ondalune.data.model.SoundProfile) {
        soundProfiles.forget(
            profile.serverId,
            runCatching {
                io.github.roggzuay.ondalune.data.model.SoundProfileScope.valueOf(profile.scope)
            }.getOrDefault(io.github.roggzuay.ondalune.data.model.SoundProfileScope.TRACK),
            profile.scopeId
        )
        _statusBanner.value = "Forgot that sound"
    }

    fun setSpeedPitchSheetOpen(open: Boolean) {
        _isSpeedPitchSheetOpen.value = open
    }

    fun setSleepTimerSheetOpen(open: Boolean) {
        _isSleepTimerSheetOpen.value = open
    }

    fun setUserServerSheetOpen(open: Boolean) {
        _isUserServerSheetOpen.value = open
    }

    fun setAppIconSettingsOpen(open: Boolean) {
        _isAppIconSettingsOpen.value = open
    }

    fun setShowServerOnboarding(show: Boolean) {
        _showServerOnboarding.value = show
    }

    /** The first library sync, shown on the onboarding screen until it reaches 100%. */
    data class OnboardingSync(val found: Int, val total: Int?, val phase: Phase, val error: String? = null) {
        enum class Phase { CONNECTING, SYNCING, DONE, FAILED }

        /** 0..1, or null while the size of the library is unknown. */
        val fraction: Float?
            get() = when {
                phase == Phase.DONE -> 1f
                total == null || total <= 0 -> null
                else -> (found.toFloat() / total).coerceIn(0f, 0.99f)
            }
    }

    private val _onboardingSync = MutableStateFlow<OnboardingSync?>(null)
    val onboardingSync: StateFlow<OnboardingSync?> = _onboardingSync.asStateFlow()

    /**
     * Connects the first server and keeps onboarding open while the library syncs, counting songs
     * up toward the server's library size; at 100% onboarding closes into Home. A failed
     * connection returns to the form with the reason.
     */
    fun connectServerDuringOnboarding(
        name: String,
        baseUrl: String,
        username: String,
        passwordOrToken: String,
        useTokenAuth: Boolean,
        sourceType: SourceType = SourceType.SUBSONIC
    ) {
        if (_onboardingSync.value?.phase == OnboardingSync.Phase.CONNECTING ||
            _onboardingSync.value?.phase == OnboardingSync.Phase.SYNCING
        ) return
        viewModelScope.launch {
            _onboardingSync.value = OnboardingSync(0, null, OnboardingSync.Phase.CONNECTING)
            _isSyncing.value = true
            val current = activeServer()
            val config = SubsonicServerConfig(
                name = name.trim().ifBlank { "OpenSubsonic Server" },
                baseUrl = baseUrl.trim(),
                username = username.trim(),
                passwordOrToken = passwordOrToken,
                useTokenAuth = useTokenAuth,
                transcodeFormat = current.transcodeFormat,
                maxBitRate = current.maxBitRate,
                isDemoServer = false,
                isActive = true,
                sourceType = sourceType.name
            )
            OndaluneMediaBridge.clearRemoteArtworkCache()
            // Only Subsonic servers say up front how many songs there are.
            val total = async { if (sourceType == SourceType.SUBSONIC) repository.client.fetchLibrarySongCount(config) else null }
            // Pages arrive in bursts; the pacer turns them into a steady climb.
            val found = java.util.concurrent.atomic.AtomicInteger(0)
            val pacer = SyncCountPacer(SystemClock.uptimeMillis())
            var shown = 0
            val counter = launch {
                while (true) {
                    val target = found.get()
                    shown = pacer.next(target, SystemClock.uptimeMillis())
                    if (target > 0) {
                        _onboardingSync.value = OnboardingSync(shown, total.takeIf { it.isCompleted }?.getCompleted(), OnboardingSync.Phase.SYNCING)
                    }
                    delay(32L)
                }
            }
            val (saved, diag) = repository.saveAndActivateServer(config) { n -> found.set(n) }
            if (saved.id != 0L && saved.isActive) _activeServerId.value = saved.id
            _pingDiagnostic.value = diag.copy(serverId = saved.id)
            if (!diag.success) {
                counter.cancel()
                total.cancel()
                _isSyncing.value = false
                _onboardingSync.value = OnboardingSync(0, null, OnboardingSync.Phase.FAILED, diag.statusMessage)
                return@launch
            }
            val synced = tracks.value.count { it.serverId == saved.id }.coerceAtLeast(found.get())
            found.set(synced)
            pacer.finish(synced, SystemClock.uptimeMillis())
            withTimeoutOrNull(1500L) { while (shown < synced) delay(32L) }
            counter.cancel()
            markFullSync(saved)
            refreshHomeShelves(saved)
            _isSyncing.value = false
            _onboardingSync.value = OnboardingSync(synced, synced, OnboardingSync.Phase.DONE)
            delay(900L) // let 100% land before zooming in
            completeServerOnboarding()
            _statusBanner.value = "Synced ${countOf(synced, "song")} from ${saved.name}"
        }
    }

    fun completeServerOnboarding() {
        prefs.edit().putBoolean("onboarding_completed", true).apply()
        _showServerOnboarding.value = false
    }

    fun selectNowPlayingTab(tab: NowPlayingSheetTab) {
        _nowPlayingTab.value = tab
    }

    // =========================================================================
    // Settings & Customization Updaters (Persisted + Live)
    // =========================================================================

    fun setAppIconVariant(variant: AppIconVariant) {
        settings.update { it.copy(appIconVariant = variant) }
        AppIconLauncherManager.applyLauncherIconVariant(getApplication(), variant)
        _statusBanner.value = "App Icon updated to ${variant.label}"
    }

    fun setThemeMode(mode: AppThemeMode) {
        settings.update { it.copy(themeMode = mode) }
        followThemeIcon()
    }

    fun setIconFollowsTheme(enabled: Boolean) {
        settings.update { it.copy(iconFollowsTheme = enabled) }
        followThemeIcon()
    }

    /**
     * When the icon follows the theme, switches the launcher icon to the variant nearest the
     * theme's primary colour: Daylight for light mode, Graphite for grey palettes, otherwise the
     * closest hue.
     */
    private fun followThemeIcon() {
        val s = settings.customization.value
        if (!s.iconFollowsTheme) return
        val primary = buildOndaluneColorScheme(getApplication(), null, isDark = true, isAmoled = false).primary
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(primary.toArgb(), hsv)
        val target = when {
            s.themeMode == AppThemeMode.LIGHT -> AppIconVariant.PAPER
            hsv[1] < 0.18f -> AppIconVariant.GRAPHITE
            else -> AppIconVariant.MOONLIGHT
        }
        if (target != s.appIconVariant) {
            settings.update { it.copy(appIconVariant = target) }
            AppIconLauncherManager.applyLauncherIconVariant(getApplication(), target)
        }
    }

    fun setSongAnalysis(enabled: Boolean) {
        settings.update { it.copy(songAnalysis = enabled) }
        if (enabled) startSongAnalysis() else {
            songAnalysisJob?.cancel()
            songAnalysisJob = null
            viewModelScope.launch { songAnalysis.clear() }
        }
    }

    /** Analyses songs stored on the phone (downloads, then its own music) as they arrive, one at a time, while it is on. */
    private fun startSongAnalysis() {
        if (songAnalysisJob?.isActive == true) return
        songAnalysisJob = viewModelScope.launch {
            songAnalysis.load()
            // The playing song first, then downloads, then this phone's own songs.
            combine(
                downloadsMap.map { map -> map.values.analysisInputs() },
                combine(phoneSource, allServerTracks) { phone, all ->
                    if (phone == null) emptyList()
                    else all.filter { it.isOnDevice }.map { t ->
                        AnalysisInput("${phone.id}_${t.id}", Long.MAX_VALUE) { LocalMusicSource.documentUri(getApplication(), t) }
                    }
                },
                playback.currentTrack.map { it?.analysisKey }.distinctUntilChanged()
            ) { downloads, phoneSongs, playing ->
                (downloads + phoneSongs).map { if (it.key == playing) AnalysisInput(it.key, Long.MIN_VALUE, it.path) else it }
            }
                .distinctUntilChangedBy { list -> list.map { it.key to it.order }.toSet() }
                .collectLatest { inputs -> songAnalysis.analysePending(inputs) }
        }
    }

    fun setPauseOnHeadphoneDisconnect(enabled: Boolean) {
        audioEngine.pauseOnHeadphoneDisconnect = enabled
        settings.update { it.copy(pauseOnHeadphoneDisconnect = enabled) }
    }

    fun setHighRefreshRate120Hz(enabled: Boolean) {
        settings.update { it.copy(highRefreshRate120Hz = enabled) }
        _statusBanner.value = if (enabled) {
            "120Hz High-Refresh Display Mode enabled"
        } else {
            "Standard 60Hz refresh rate mode"
        }
    }

    fun setSmartShuffleProfile(profile: SmartShuffleProfile) {
        settings.update { it.copy(smartShuffleProfile = profile) }
        playback.reshuffleIfSmart(profile)
        _statusBanner.value = "Smart Shuffle profile: ${profile.label}"
    }

    fun setDownloadSpeedLimit(limit: DownloadSpeedLimit) {
        settings.update { it.copy(downloadSpeedLimit = limit) }
        _statusBanner.value = "Download bandwidth limit set to ${limit.label}"
    }

    /** Sets the streaming quality for mobile data or Wi-Fi; it applies from the next song. */
    fun setStreamQuality(mobile: Boolean, quality: StreamQuality) {
        settings.update {
            if (mobile) it.copy(mobileTranscodeFormat = quality.format, mobileMaxBitRate = quality.maxBitRate)
            else it.copy(wifiTranscodeFormat = quality.format, wifiMaxBitRate = quality.maxBitRate)
        }
        _statusBanner.value = "${if (mobile) "Mobile data" else "Wi-Fi"}: ${quality.label}"
    }

    fun setWidgetLayoutMode(mode: WidgetLayoutMode) {
        settings.update { it.copy(widgetLayoutMode = mode) }
        _statusBanner.value = "Home Widget Layout: ${mode.label}"
    }

    fun setWidgetThemeMode(mode: WidgetThemeMode) {
        settings.update { it.copy(widgetThemeMode = mode) }
        _statusBanner.value = "Home Widget Theme: ${mode.label}"
    }

    /** Collecting the server's lyrics for songs nobody has played, so search can find their words. */
    fun setIndexServerLyrics(enabled: Boolean) {
        settings.setIndexServerLyrics(enabled)
        _statusBanner.value = if (enabled) "Collecting your server's lyrics" else "Stopped collecting lyrics"
        // Off the main thread: the first call to WorkManager.getInstance builds its database, and
        // on a slow phone that is seconds of a frozen screen under the finger that just tapped.
        viewModelScope.launch(Dispatchers.Default) {
            LyricsIndexWorker.schedule(getApplication(), enabled)
        }
    }

    fun setCheckForUpdates(enabled: Boolean) {
        settings.update { it.copy(checkForUpdates = enabled) }
        UpdateCheckWorker.schedule(getApplication(), enabled)
        if (enabled) updates.refreshUpdateInfo() else updates.clearAvailableUpdate()
    }

    /**
     * Restores all UI, Library, Player, DSP, and Widget preferences back to factory defaults
     * without deleting any saved OpenSubsonic servers, tracks, or playlists.
     */
    fun restoreDefaultCustomizationSettings() {
        val defaults = PlayerCustomizationSettings()
        val defaultTabs = settings.restoreDefaults()
        _libraryViewMode.value = defaultTabs[_libraryFilterTab.value.name]?.viewMode ?: LibraryViewMode.GRID
        _librarySortOption.value = defaultTabs[_libraryFilterTab.value.name]?.sortOption ?: LibrarySortOption.NAME_ASC

        sound.resetSpeedAndPitch()
        sound.resetReverbToDry()
        sound.selectEqualizerPreset(EqualizerPreset.FLAT_STUDIO)
        sound.updateBassDb(0f)
        sound.updateTrebleDb(0f)
        audioEngine.pauseOnHeadphoneDisconnect = defaults.pauseOnHeadphoneDisconnect
        _statusBanner.value = "Restored default appearance, library & DSP settings (Servers & library preserved)"
    }

    /**
     * "Your Mix": favourites, top and recent tracks as seeds, topped up with library songs that
     * share their genres, artists and era, then shuffled so every press sounds different.
     */
    /**
     * Plays a fresh smart mix. The songs are picked in the background straight away; when
     * [startAfter] is given, playback waits for it, so the Your Mix hero can hold the start (heavy
     * main-thread work) until its zoom covers the screen. Returns the job that finishes once the
     * mix is playing, or null when there is nothing to play.
     */
    /** Decodes covers the player is about to show into the image cache, at the player's largest size. */
    private fun prefetchCovers(tracks: List<SubsonicTrack>) {
        val app = getApplication<Application>()
        val px = (420 * app.resources.displayMetrics.density).toInt()
        tracks.map { it.coverArtUrl }.filter { it.isNotBlank() }.forEach { url ->
            val key = artworkCacheKey(url)
            app.imageLoader.enqueue(ImageRequest.Builder(app).data(url).memoryCacheKey(key).diskCacheKey(key).size(px).build())
        }
    }

    /** Plays Your Mix: today's songs, the ones Home's collage shows, or a newly dealt mix when [fresh]. */
    fun playYourMix(startAfter: Job? = null, fresh: Boolean = false): Job? {
        pendingYourMix?.cancel()
        val requestedFilters = _libraryFilters.value
        val sourceId = onlySource(requestedFilters, librarySourceIds.value)
        val library = tracks.value.filter { sourceId == null || it.serverId == sourceId }
        if (library.isEmpty()) return null
        val available = library.mapTo(HashSet()) { it.serverId to it.id }
        val today = yourMixTracks.value.filter { (it.serverId to it.id) in available }
        return viewModelScope.launch {
            // Scoring the whole library is too slow for the main thread on big libraries; it
            // would stall the hero's launch animation.
            val picks = if (!fresh && today.isNotEmpty()) today else withContext(Dispatchers.Default) { dealYourMix(library) }
            if (picks.isEmpty()) return@launch
            // The player opens on the first song: start decoding its cover now, during the zoom,
            // so the player shows the cover rather than an empty tile while it loads.
            prefetchCovers(picks.take(2))
            startAfter?.join()
            if (_libraryFilters.value != requestedFilters) return@launch
            playback.playInOrder(picks)
            _statusBanner.value = "Your Mix: ${countOf(picks.size, "song")} picked for you"
        }.also { pendingYourMix = it }
    }

    fun seekTo(targetMs: Long) {
        playback.seekTo(targetMs)
        OndaluneMediaBridge.updatePlaybackProgress(
            context = getApplication(),
            positionMs = targetMs,
            durationMs = durationMs.value,
            isPlaying = isPlaying.value,
            playbackSpeed = playbackSpeed.value
        )
    }

    fun toggleStarTrack(track: SubsonicTrack) {
        val updatedStarred = !track.starred
        playback.updateCurrent(track.id) { it.copy(starred = updatedStarred) }
        viewModelScope.launch {
            repository.toggleStarTrack(serverFor(track), track)
            playback.reshuffleIfSmart()
        }
    }

    // =========================================================================
    // Offline Downloads & Storage Management
    // =========================================================================

    fun downloadTrackForOffline(track: SubsonicTrack) {
        if (!track.canDownload) return
        viewModelScope.launch {
            val server = activeServer()
            downloadManager.enqueueTrackDownload(
                server = server,
                track = track,
                speedLimit = settings.customization.value.downloadSpeedLimit
            )
            // No banner: the download button that was tapped turns into a spinner, and the
            // download activity button shows it from anywhere else.
        }
    }

    fun downloadAlbumForOffline(albumId: String) {
        // Songs already on the phone stay as they are; only the rest are fetched.
        val albumTracks = tracks.value.filter { it.albumId == albumId && it.canDownload && downloadsMap.value[it.id]?.isCompleted != true }
        if (albumTracks.isEmpty()) return
        viewModelScope.launch {
            val server = activeServer()
            downloadManager.enqueueAlbumDownload(
                server = server,
                albumTracks = albumTracks,
                speedLimit = settings.customization.value.downloadSpeedLimit
            )
        }
    }

    fun cancelOfflineDownload(trackId: String) {
        viewModelScope.launch {
            downloadManager.cancelDownload(_activeServerId.value, trackId)
            _statusBanner.value = "Cancelled download"
        }
    }

    /** Downloads cut off when the app last closed pick up again, in their old queue order. */
    /**
     * Waits for the launch intro to be over, so a sync or a rescan doesn't make it stutter. Never
     * longer than [LAUNCH_INTRO_WAIT_MS]: work isn't held back by an intro that never reports.
     */
    private suspend fun afterLaunchIntro() {
        withTimeoutOrNull(LAUNCH_INTRO_WAIT_MS) {
            io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker.settled.first { it }
        }
    }

    private suspend fun resumeInterruptedDownloads(server: SubsonicServerConfig) {
        val interrupted = downloadManager.interruptedDownloads(server.id).sortedBy { it.updatedAtMs }
        if (interrupted.isEmpty()) return
        val byId = repository.observeTracksForServer(server.id).first().associateBy { it.id }
        interrupted.mapNotNull { byId[it.trackId] }.forEach {
            downloadManager.enqueueTrackDownload(server, it, settings.customization.value.downloadSpeedLimit)
        }
    }

    fun retryOfflineDownloads(trackIds: Collection<String>) {
        val byId = allServerTracks.value.associateBy { it.id }
        val server = activeServer()
        trackIds.mapNotNull { byId[it] }.forEach {
            downloadManager.enqueueTrackDownload(server, it, settings.customization.value.downloadSpeedLimit)
        }
    }

    fun pauseOfflineDownloads(trackIds: Collection<String>) {
        viewModelScope.launch {
            downloadManager.pauseDownloads(_activeServerId.value, trackIds)
        }
    }

    /** Resuming queues the songs again, in the order given. */
    fun resumeOfflineDownloads(trackIds: Collection<String>) =
        retryOfflineDownloads(trackIds.filter { downloadsMap.value[it]?.stateEnum == OfflineDownloadState.PAUSED })

    fun removeOfflineDownloads(trackIds: Collection<String>) {
        viewModelScope.launch {
            trackIds.forEach { downloadManager.removeDownload(_activeServerId.value, it) }
            _statusBanner.value = if (trackIds.size == 1) "Removed offline download" else "Removed ${trackIds.size} offline downloads"
        }
    }

    /** From the downloads sheet: opens the song's album and plays it from there. */
    fun openAndPlayDownloadedTrack(trackId: String) {
        val track = allServerTracks.value.firstOrNull { it.id == trackId } ?: return
        openAlbumAnywhere(track.albumId)
        playback.playTrack(track, allServerTracks.value.filter { it.albumId == track.albumId })
    }

    fun cancelOfflineDownloads(trackIds: Collection<String>) {
        viewModelScope.launch {
            trackIds.forEach { downloadManager.cancelDownload(_activeServerId.value, it) }
            _statusBanner.value = if (trackIds.size == 1) "Cancelled download" else "Cancelled ${trackIds.size} downloads"
        }
    }

    fun removeOfflineDownload(trackId: String) {
        viewModelScope.launch {
            downloadManager.removeDownload(_activeServerId.value, trackId)
            _statusBanner.value = "Removed offline download"
        }
    }

    fun clearAllOfflineDownloads() {
        viewModelScope.launch {
            downloadManager.clearAllDownloadsForServer(_activeServerId.value)
            _statusBanner.value = "Cleared all offline downloads"
        }
    }

    fun clearTemporaryAudioCache() {
        viewModelScope.launch {
            downloadManager.clearTemporaryCache(_activeServerId.value)
            _statusBanner.value = "Cleared temporary audio cache"
        }
    }

    fun createPlaylist(name: String, comment: String, selectedTrackIds: List<String>) {
        if (name.isBlank()) return
        val seedTrack = tracks.value.firstOrNull { it.id in selectedTrackIds } ?: playback.currentTrack.value
        viewModelScope.launch {
            repository.createPlaylist(
                serverId = activeServer().id,
                name = name,
                comment = comment,
                trackIds = selectedTrackIds.ifEmpty { tracks.value.take(4).map { it.id } },
                seedHex = seedTrack?.paletteSeedHex ?: "#FF6B5B",
                accentHex = seedTrack?.accentHex ?: "#70F5FF"
            )
            _statusBanner.value = "Created playlist \"$name\""
        }
    }

    // ---- Bulk track actions (swipe, long-press sheet, multi-select) ----------------------

    fun setTracksFavourite(list: List<SubsonicTrack>, favourite: Boolean) {
        list.filter { it.starred != favourite }.forEach { toggleStarTrack(it) }
        _statusBanner.value = when {
            list.size == 1 && favourite -> "Added \"${list.first().title}\" to favourites"
            list.size == 1 -> "Removed \"${list.first().title}\" from favourites"
            favourite -> "Added ${countOf(list.size, "track")} to favourites"
            else -> "Removed ${countOf(list.size, "track")} from favourites"
        }
    }

    fun downloadTracks(tracks: List<SubsonicTrack>) {
        val list = tracks.filter { it.canDownload && downloadsMap.value[it.id]?.isCompleted != true }
        if (list.isEmpty()) return
        if (list.size == 1) return downloadTrackForOffline(list.first())
        viewModelScope.launch {
            downloadManager.enqueueAlbumDownload(activeServer(), list, settings.customization.value.downloadSpeedLimit)
        }
    }

    fun addTracksToPlaylist(list: List<SubsonicTrack>, playlist: SubsonicPlaylist) {
        viewModelScope.launch {
            _statusBanner.value = when {
                !repository.addTracksToPlaylist(playlist, list.map { it.id }) ->
                    if (list.any { it.isOnDevice }) "Songs on this $deviceWord can't go in a server playlist"
                    else "${activeServer().name} didn't let Ondalune change \"${playlist.name}\""
                list.size == 1 -> "Added \"${list.first().title}\" to ${playlist.name}"
                else -> "Added ${countOf(list.size, "track")} to ${playlist.name}"
            }
        }
    }

    /**
     * Opens [albumId]'s page from anywhere (player, any list), staying on the current tab when it
     * can show albums. Back returns to where you were. Does nothing for an album not in the library.
     */
    fun openAlbumAnywhere(albumId: String) {
        if (albums.value.none { it.id == albumId }) return
        jumpTo("album:$albumId") {
            if (_currentDestination.value !in setOf(PrimaryDestination.HOME, PrimaryDestination.LIBRARY, PrimaryDestination.FAVOURITES, PrimaryDestination.ARTISTS)) {
                showDestination(PrimaryDestination.LIBRARY)
            }
            openAlbumDetail(albumId)
        }
    }

    fun deletePlaylist(playlistId: String) {
        val playlist = playlists.value.find { it.id == playlistId } ?: return
        viewModelScope.launch {
            if (!repository.deletePlaylist(playlist)) {
                _statusBanner.value = "${activeServer().name} didn't let Ondalune delete \"${playlist.name}\""
            }
        }
    }

    private val _isRefreshingPlaylists = MutableStateFlow(false)
    val isRefreshingPlaylists: StateFlow<Boolean> = _isRefreshingPlaylists.asStateFlow()

    /** Reads the server's playlists again; the saved ones stay when it can't be reached. */
    fun refreshServerPlaylists() {
        val server = activeServer()
        if (server.isDemoServer || _isRefreshingPlaylists.value) return
        viewModelScope.launch {
            _isRefreshingPlaylists.value = true
            if (!repository.syncServerPlaylists(server)) {
                _statusBanner.value = "Couldn't reach ${server.name}; showing the playlists saved on this $deviceWord"
            }
            _isRefreshingPlaylists.value = false
        }
    }

    fun testAndSaveServer(
        name: String,
        baseUrl: String,
        username: String,
        passwordOrToken: String,
        useTokenAuth: Boolean,
        transcodeFormat: String,
        maxBitRate: Int,
        sourceType: SourceType = SourceType.SUBSONIC
    ) {
        viewModelScope.launch {
            saveServer(
                SubsonicServerConfig(
                    name = name.trim().ifBlank { "OpenSubsonic Server" },
                    baseUrl = baseUrl.trim(),
                    username = username.trim(),
                    passwordOrToken = passwordOrToken,
                    useTokenAuth = useTokenAuth,
                    transcodeFormat = transcodeFormat,
                    maxBitRate = maxBitRate,
                    isDemoServer = false,
                    isActive = true,
                    sourceType = sourceType.name
                )
            )
        }
    }

    private suspend fun saveServer(config: SubsonicServerConfig): PingDiagnosticResult {
        _isSyncing.value = true
        OndaluneMediaBridge.clearRemoteArtworkCache()
        val (saved, diag) = repository.saveAndActivateServer(config)
        if (saved.id != 0L && saved.isActive) _activeServerId.value = saved.id
        if (diag.success) {
            markFullSync(saved)
            refreshHomeShelves(saved)
        }
        _pingDiagnostic.value = diag.copy(serverId = saved.id)
        _statusBanner.value = diag.statusMessage
        _isSyncing.value = false
        return diag
    }

    private val youTubeSignInAttempt = MutableStateFlow(YouTubeSignInState())

    /**
     * YouTube Music sign-in as the release intro shows it: signed in while a YouTube Music source
     * exists, and the progress or error of a sign-in started there (never an older server test's).
     */
    val youTubeSignIn: StateFlow<YouTubeSignInState> = combine(youTubeSignInAttempt, sources) { attempt, all ->
        if (all.any { it.sourceType == SourceType.YOUTUBE_MUSIC.name }) YouTubeSignInState(signedIn = true) else attempt
    }.stateIn(viewModelScope, SharingStarted.Eagerly, YouTubeSignInState())

    /** Saves YouTube Music next to the server in use, with its sound settings, from the sign-in cookies. */
    fun signInToYouTubeMusic(cookies: String) {
        // One at a time: two would both save a row.
        if (youTubeSignInAttempt.value.signingIn) return
        youTubeSignInAttempt.value = YouTubeSignInState(signingIn = true)
        viewModelScope.launch {
            val active = repository.activeServer()
            val diag = saveServer(
                SubsonicServerConfig(
                    name = "YouTube Music",
                    baseUrl = io.github.roggzuay.ondalune.ytm.YouTubeMusic.BASE_URL,
                    username = "youtube",
                    passwordOrToken = cookies,
                    useTokenAuth = false,
                    transcodeFormat = active?.transcodeFormat ?: "RAW",
                    maxBitRate = active?.maxBitRate ?: 0,
                    isActive = true,
                    sourceType = SourceType.YOUTUBE_MUSIC.name
                )
            )
            // Success shows through the saved source, so removing it later reads as signed out.
            youTubeSignInAttempt.value =
                if (diag.success) YouTubeSignInState() else YouTubeSignInState(error = diag.statusMessage)
        }
    }

    fun activateExistingServer(server: SubsonicServerConfig) {
        viewModelScope.launch {
            _isSyncing.value = true
            OndaluneMediaBridge.clearRemoteArtworkCache()
            val joins = OndaluneRepository.joinsAServer(server, sources.value)
            if (!joins) _activeServerId.value = server.id
            val diag = repository.switchActiveServer(server)
            _pingDiagnostic.value = diag.copy(serverId = server.id)
            refreshHomeShelves(server)
            _statusBanner.value = if (joins) "${server.name} is in your library next to ${activeServer().name}"
                else "Active Server: ${server.name}"
            _isSyncing.value = false
        }
    }

    fun deleteServer(server: SubsonicServerConfig) {
        if (server.isDemoServer) return
        viewModelScope.launch {
            repository.deleteServer(server.id)
            val demo = servers.value.firstOrNull { it.isDemoServer }
            if (demo != null) {
                activateExistingServer(demo)
            }
        }
    }

    fun setRescanFoldersOnLaunch(enabled: Boolean) = settings.setRescanFoldersOnLaunch(enabled)

    fun setLibrarySyncHours(hours: Int) {
        settings.setLibrarySyncHours(hours)
        LibrarySyncWorker.schedule(getApplication(), hours, restart = true)
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        getApplication<Application>().getSystemService(AudioManager::class.java)?.unregisterAudioDeviceCallback(outputDeviceCallback)
        playback.release()
        // These handlers launch in viewModelScope, which is cancelled now: left attached they
        // swallowed every notification command, so music playing on could not be paused or
        // seeked. Detached, the bridge drives the engine directly. A newer screen's handlers stay.
        if (OndaluneMediaBridge.onCommand === bridgeCommand) OndaluneMediaBridge.onCommand = null
        if (OndaluneMediaBridge.onSeekTo === bridgeSeek) OndaluneMediaBridge.onSeekTo = null
        if (OndaluneMediaBridge.onPlayFromMediaId === bridgePlayMediaId) OndaluneMediaBridge.onPlayFromMediaId = null
        if (OndaluneMediaBridge.onPlayFromSearch === bridgePlaySearch) OndaluneMediaBridge.onPlayFromSearch = null
    }
}

private const val PREF_RECENT_TRACKS = "home_recent_track_ids"
private const val CAR_LIBRARY_WAIT_MS = 10_000L
private const val PREF_YOUR_MIX = "your_mix_today"
private const val PREF_FAVOURITE_ARTISTS = "favourite_artist_ids"
private const val PREF_HOME_INTRO_SEEN = "intro_home_learns_seen"
private const val PREF_LYRIC_INTRO_SEEN = "intro_lyric_search_seen"
private val LosslessSuffixes = setOf("FLAC", "ALAC", "WAV", "AIFF", "AIF", "APE", "WV", "DSF", "DFF")

data class LibraryFilters(
    val downloadedOnly: Boolean = false,
    val hideShortTracks: Boolean = false,
    val losslessOnly: Boolean = false,
    /** The one source to show (a server, YouTube Music, this phone); null shows every source. */
    val onlySourceId: Long? = null
) {
    val active: Boolean get() = downloadedOnly || hideShortTracks || losslessOnly || onlySourceId != null
}

/** A source in the library, as the filter sheet offers it. */
data class LibrarySourceChoice(val id: Long, val name: String, val kind: SourceType, val songCount: Int)
private const val PREF_FULL_SYNC_AT = "full_library_sync_at_"

/** Longest launch work waits for the intro (about 1.8 s, after the splash). */
internal const val LAUNCH_INTRO_WAIT_MS = 4_000L
private const val PREF_DOWNLOADS_HINT_SEEN = "hint_downloads_seen"
private const val PREF_LAST_BACKUP = "last_backup_at"

/**
 * The library syncs on its own only once per server, when it has never been fully synced (first
 * run, or a server added outside onboarding). After that only the user starts a sync: pull to
 * refresh on Home, or Sync in the library filter and server sheets.
 */
internal fun shouldSyncOnLaunch(lastFullSyncAt: Long, isDemoServer: Boolean): Boolean =
    !isDemoServer && lastFullSyncAt == 0L

enum class HomeShelfKind(val title: String) {
    JUMP_BACK_IN("Jump back in"),
    RECENTLY_ADDED("Recently added"),
    FAVOURITE_TRACKS("Favourite tracks"),
    MOST_PLAYED("Most played"),
    RECENTLY_PLAYED("Recently played"),
    REDISCOVER("Rediscover")
}

data class HomeShelves(
    val jumpBackIn: List<SubsonicTrack> = emptyList(),
    val recentlyAdded: List<SubsonicAlbum> = emptyList(),
    val favouriteTracks: List<SubsonicTrack> = emptyList(),
    val mostPlayed: List<SubsonicTrack> = emptyList(),
    val recentlyPlayed: List<SubsonicAlbum> = emptyList(),
    val rediscover: List<SubsonicAlbum> = emptyList(),
    val mixes: List<LibraryMix> = emptyList(),
    /** What Your Mix plays today. */
    val yourMix: List<SubsonicTrack> = emptyList()
) {
    fun tracksFor(kind: HomeShelfKind): List<SubsonicTrack>? = when (kind) {
        HomeShelfKind.JUMP_BACK_IN -> jumpBackIn
        HomeShelfKind.FAVOURITE_TRACKS -> favouriteTracks
        HomeShelfKind.MOST_PLAYED -> mostPlayed
        else -> null
    }

    fun albumsFor(kind: HomeShelfKind): List<SubsonicAlbum> = when (kind) {
        HomeShelfKind.RECENTLY_ADDED -> recentlyAdded
        HomeShelfKind.RECENTLY_PLAYED -> recentlyPlayed
        HomeShelfKind.REDISCOVER -> rediscover
        else -> emptyList()
    }
}

/** The key song analysis files a song's result under ("serverId_trackId"). */
private val SubsonicTrack.analysisKey: String get() = "${serverId}_$id"
