package io.github.roggzuay.ondalune

import android.content.Context
import androidx.activity.addCallback
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.screens.OndaluneMainShell
import io.github.roggzuay.ondalune.ui.viewmodel.PlayerLease
import kotlin.math.abs

/**
 * Value snapshot of an Android [Display.Mode] for deterministic, unit-testable refresh-rate selection
 * across 60Hz, 90Hz, 120Hz, and 144Hz panels.
 */
data class DisplayModeSnapshot(
    val modeId: Int,
    val physicalWidth: Int,
    val physicalHeight: Int,
    val refreshRate: Float
)

data class DisplayRefreshSelection(
    val selectedModeId: Int,
    val preferredRefreshRate: Float,
    val physicalWidth: Int,
    val physicalHeight: Int
)

/**
 * Pure, deterministic refresh-rate selector that:
 * 1. Filters supported modes to the active physical resolution (`physicalWidth` x `physicalHeight`)
 *    so switching refresh rates never triggers an unintended resolution downgrade.
 * 2. Selects the highest supported refresh-rate mode when [preferHighRefreshRate] is true, or
 *    the standard ~60Hz/lowest refresh-rate mode when false.
 * 3. Never requests a `preferredRefreshRate` higher than the selected `DisplayModeSnapshot.refreshRate`
 *    (eliminating the old `coerceAtLeast(120f)` defect).
 */
object DisplayRefreshRateSelector {

    fun selectDisplayMode(
        activeMode: DisplayModeSnapshot,
        supportedModes: List<DisplayModeSnapshot>,
        preferHighRefreshRate: Boolean
    ): DisplayRefreshSelection {
        val candidates = if (supportedModes.isEmpty()) {
            listOf(activeMode)
        } else {
            supportedModes
        }

        val sameResolutionModes = candidates.filter { mode ->
            mode.physicalWidth == activeMode.physicalWidth &&
                mode.physicalHeight == activeMode.physicalHeight
        }.ifEmpty { listOf(activeMode) }

        val targetMode = if (preferHighRefreshRate) {
            sameResolutionModes.maxByOrNull { it.refreshRate } ?: activeMode
        } else {
            // Prefer standard ~60Hz mode at the active resolution if available, otherwise lowest rate
            sameResolutionModes
                .filter { it.refreshRate in 58.0f..62.0f }
                .minByOrNull { abs(it.refreshRate - 60.0f) }
                ?: sameResolutionModes.minByOrNull { it.refreshRate }
                ?: activeMode
        }

        // Strictly match the selected supported mode's refreshRate; never exceed it.
        val safeRefreshRate = targetMode.refreshRate.coerceAtMost(
            sameResolutionModes.maxOf { it.refreshRate }
        )

        return DisplayRefreshSelection(
            selectedModeId = targetMode.modeId,
            preferredRefreshRate = safeRefreshRate,
            physicalWidth = targetMode.physicalWidth,
            physicalHeight = targetMode.physicalHeight
        )
    }

    fun shouldUpdateWindowAttributes(
        currentPreferredModeId: Int,
        currentPreferredRefreshRate: Float,
        selection: DisplayRefreshSelection
    ): Boolean {
        return currentPreferredModeId != selection.selectedModeId ||
            abs(currentPreferredRefreshRate - selection.preferredRefreshRate) > 0.05f
    }
}

/** How a start of [MainActivity] opens: with the launch intro, or straight on what was asked for. */
enum class LaunchRoute { INTRO, STRAIGHT }

/**
 * Only the app icon (and "open the music player", which means the same) plays the intro. A song
 * file, a link, a notification or a widget tap opens what it points at with nothing in between.
 * Notifications and widgets send explicit intents with no action, so anything that isn't a plain
 * MAIN or MUSIC_PLAYER start goes straight.
 */
internal fun launchRouteFor(intent: Intent?): LaunchRoute {
    if (intent == null) return LaunchRoute.INTRO
    if (intent.data != null) return LaunchRoute.STRAIGHT
    if (intent.getBooleanExtra(io.github.roggzuay.ondalune.data.update.UpdateNotifier.EXTRA_SHOW_UPDATE, false) ||
        intent.getBooleanExtra(io.github.roggzuay.ondalune.widget.OndaluneMediaBridge.EXTRA_OPEN_LYRICS, false)
    ) return LaunchRoute.STRAIGHT
    @Suppress("DEPRECATION")
    return when (intent.action) {
        Intent.ACTION_MAIN, android.provider.MediaStore.INTENT_ACTION_MUSIC_PLAYER -> LaunchRoute.INTRO
        else -> LaunchRoute.STRAIGHT
    }
}

class MainActivity : ComponentActivity() {
    private var preferMaxRefreshRateFlag: Boolean = true
    /** Bumped when the widget's lyric lines are tapped; the shell then opens the player on Lyrics. */
    private val openLyricsRequests = androidx.compose.runtime.mutableIntStateOf(0)
    /** A song file another app opened with Ondalune, waiting to play. */
    private val openedFile = androidx.compose.runtime.mutableStateOf<android.net.Uri?>(null)
    private val openedTheme = androidx.compose.runtime.mutableStateOf<android.net.Uri?>(null)
    private var openedRouteJob: kotlinx.coroutines.Job? = null
    // Taps on the "update available" notification.
    private val showUpdateRequests = androidx.compose.runtime.mutableIntStateOf(0)
    private var displayManager: DisplayManager? = null

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            applyHighRefreshRatePreference(preferMaxRefreshRate = preferMaxRefreshRateFlag)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Decided before the first frame, so a notification, file or link never sees the intro.
        // A restored task can be the first activity in a new process, too.
        OndaluneLaunchIntroTracker.onRoute(launchRouteFor(intent))
        // Hand the system splash to the in-app intro: its first frame draws the icon where the
        // splash has it, so the splash comes off without a visible change and the rings start
        // from the icon's own grooves. With nothing to hand over, the splash just goes.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splash ->
                if (!OndaluneLaunchIntroTracker.introPending()) {
                    splash.remove()
                    OndaluneLaunchIntroTracker.splashGone.value = true
                    return@setOnExitAnimationListener
                }
                OndaluneLaunchIntroTracker.splashExiting.value = true
                splash.iconView?.takeIf { it.width > 0 && it.height > 0 }?.let { icon ->
                    val at = IntArray(2).also(icon::getLocationInWindow)
                    OndaluneLaunchIntroTracker.splashIcon.value = android.graphics.RectF(
                        at[0].toFloat(), at[1].toFloat(), (at[0] + icon.width).toFloat(), (at[1] + icon.height).toFloat()
                    )
                }
                // The intro has already drawn the same picture underneath (this runs after the
                // first frame), so the splash can go now. The short cross-fade hides any sub-pixel
                // difference in how the launcher rasterised the icon.
                splash.animate().alpha(0f).setDuration(90L).withEndAction {
                    splash.remove()
                    OndaluneLaunchIntroTracker.splashGone.value = true
                }.start()
            }
        }
        enableEdgeToEdge()
        displayManager = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        displayManager?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
        applyHighRefreshRatePreference(preferMaxRefreshRate = preferMaxRefreshRateFlag)
        // Not again when the screen is rebuilt (the same intent comes back).
        if (savedInstanceState == null) consumeOpenedFile(intent)
        consumeOpenLyrics(intent)
        // Back on the last page sends Ondalune behind the home screen instead of closing it.
        // Android does that by itself only for an activity with a launcher entry; ours belongs
        // to the icon aliases, so a plain back finished the activity and its task dropped out of
        // Recents. Registered before the content, so every in-app back handler still goes first.
        onBackPressedDispatcher.addCallback(this) { moveTaskToBack(true) }

        setContent {
            val ondaluneViewModel = viewModel<PlayerLease>().player
            val settings by ondaluneViewModel.customizationSettings.collectAsStateWithLifecycle()

            LaunchedEffect(settings.highRefreshRate120Hz) {
                preferMaxRefreshRateFlag = settings.highRefreshRate120Hz
                applyHighRefreshRatePreference(preferMaxRefreshRate = settings.highRefreshRate120Hz)
            }

            // Casting, in the builds that have it. Starting the framework needs an activity, and
            // it is cheap enough to ask for once here rather than threading it through.
            LaunchedEffect(settings.castEnabled) {
                if (ondaluneViewModel.cast.supported && settings.castEnabled) {
                    ondaluneViewModel.cast.attach(this@MainActivity)
                }
            }

            val lyricsRequest = openLyricsRequests.intValue
            LaunchedEffect(lyricsRequest) {
                if (lyricsRequest > 0) {
                    ondaluneViewModel.selectNowPlayingTab(io.github.roggzuay.ondalune.ui.viewmodel.NowPlayingSheetTab.LYRICS)
                    ondaluneViewModel.setPlayerExpanded(true)
                }
            }

            val updateRequest = showUpdateRequests.intValue
            LaunchedEffect(updateRequest) {
                if (updateRequest > 0) ondaluneViewModel.updates.showUpdateDetails()
            }

            val fileToPlay = openedFile.value
            LaunchedEffect(fileToPlay) {
                if (fileToPlay != null) {
                    ondaluneViewModel.playOpenedFile(fileToPlay)
                    openedFile.value = null
                }
            }

            OndaluneMainShell(viewModel = ondaluneViewModel, openedTheme = openedTheme.value, onThemeOpened = { openedTheme.value = null })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // A notification tapped while the intro plays ends it; it never plays again in this process.
        OndaluneLaunchIntroTracker.onRoute(launchRouteFor(intent))
        consumeOpenedFile(intent)
        consumeOpenLyrics(intent)
    }

    private fun consumeOpenedFile(intent: Intent?) {
        // Reopened from Recents, the task hands back the intent that started it: that file played already.
        if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        if (intent.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        openedRouteJob?.cancel()
        val type = intent.type.orEmpty()
        if (type.startsWith("audio/") || type == "application/ogg" || type == "application/x-flac") {
            openedFile.value = uri
        } else openedRouteJob = lifecycleScope.launch {
            when (val route = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                io.github.roggzuay.ondalune.data.look.ThemeFiles.routeOpenedUri(contentResolver, intent)
            }) {
                is io.github.roggzuay.ondalune.data.look.OpenedRoute.Theme -> openedTheme.value = route.uri
                is io.github.roggzuay.ondalune.data.look.OpenedRoute.Song -> openedFile.value = route.uri
                io.github.roggzuay.ondalune.data.look.OpenedRoute.None -> Unit
            }
        }
    }

    private fun consumeOpenLyrics(intent: Intent?) {
        if (intent?.getBooleanExtra(io.github.roggzuay.ondalune.data.update.UpdateNotifier.EXTRA_SHOW_UPDATE, false) == true) {
            intent.removeExtra(io.github.roggzuay.ondalune.data.update.UpdateNotifier.EXTRA_SHOW_UPDATE)
            showUpdateRequests.intValue++
        }
        if (intent?.getBooleanExtra(io.github.roggzuay.ondalune.widget.OndaluneMediaBridge.EXTRA_OPEN_LYRICS, false) == true) {
            intent.removeExtra(io.github.roggzuay.ondalune.widget.OndaluneMediaBridge.EXTRA_OPEN_LYRICS)
            openLyricsRequests.intValue++
        }
    }

    override fun onResume() {
        super.onResume()
        applyHighRefreshRatePreference(preferMaxRefreshRate = preferMaxRefreshRateFlag)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyHighRefreshRatePreference(preferMaxRefreshRate = preferMaxRefreshRateFlag)
        }
    }

    override fun onDestroy() {
        displayManager?.unregisterDisplayListener(displayListener)
        super.onDestroy()
    }

    /**
     * Negotiates the highest supported hardware refresh rate at the active physical display
     * resolution (e.g., 60Hz, 90Hz, 120Hz LTPO, or 144Hz) without ever requesting a refresh rate
     * higher than the selected supported [Display.Mode].
     */
    private fun applyHighRefreshRatePreference(preferMaxRefreshRate: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        try {
            val currentDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            }
            val activeMode = currentDisplay?.mode ?: return
            val activeSnapshot = DisplayModeSnapshot(
                modeId = activeMode.modeId,
                physicalWidth = activeMode.physicalWidth,
                physicalHeight = activeMode.physicalHeight,
                refreshRate = activeMode.refreshRate
            )
            val supportedSnapshots = currentDisplay.supportedModes.map { mode ->
                DisplayModeSnapshot(
                    modeId = mode.modeId,
                    physicalWidth = mode.physicalWidth,
                    physicalHeight = mode.physicalHeight,
                    refreshRate = mode.refreshRate
                )
            }

            val selection = DisplayRefreshRateSelector.selectDisplayMode(
                activeMode = activeSnapshot,
                supportedModes = supportedSnapshots,
                preferHighRefreshRate = preferMaxRefreshRate
            )

            val params: WindowManager.LayoutParams = window.attributes
            if (DisplayRefreshRateSelector.shouldUpdateWindowAttributes(
                    currentPreferredModeId = params.preferredDisplayModeId,
                    currentPreferredRefreshRate = params.preferredRefreshRate,
                    selection = selection
                )
            ) {
                params.preferredDisplayModeId = selection.selectedModeId
                params.preferredRefreshRate = selection.preferredRefreshRate
                window.attributes = params
            }
        } catch (_: Exception) {
        }
    }
}
