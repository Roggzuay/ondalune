package io.github.roggzuay.ondalune.ui.components

import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import io.github.roggzuay.ondalune.BuildConfig
import io.github.roggzuay.ondalune.data.local.RollbackState
import io.github.roggzuay.ondalune.data.local.UpdateInstallState
import io.github.roggzuay.ondalune.data.network.AppUpdate
import io.github.roggzuay.ondalune.data.network.UpdateCheckStatus
import io.github.roggzuay.ondalune.ui.theme.LocalCornerScale
import java.io.File
import kotlin.math.roundToInt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import io.github.roggzuay.ondalune.data.update.InstallSource

/** What a major or minor release (1.1, 2.0) tells people the first time they open it. */
data class ReleaseNotes(val version: String, val items: List<String>)

/**
 * Notes per major.minor version. Patch releases (1.1.1) have none and never interrupt anyone.
 * Written for people, not for the changelog: features by name, everything else as fixes &
 * improvements.
 */
private val releaseNotes = mapOf(
    "1.1" to listOf(
        "A calmer look: colour now comes from your music, not the buttons",
        "Hold the speed button in the player to reset speed, pitch and reverb",
        "Hold the tab bar and slide to glide between tabs",
        "Fixes & improvements, including a crash while the library syncs"
    ),
    "1.2" to listOf(
        "Ondalune now tells you on Home when a new version is out",
        "Update from inside the app: the notes, download progress and install in one place",
        "Settings → Updates: check any time, or turn the daily check off"
    ),
    "1.3" to listOf(
        "Downloads page: what's downloading, waiting, failed or saved. Open it from the filter button",
        "Downloads retry on their own and carry on after you close the app",
        "Download the playing song from the player; a tick shows it's on your phone",
        "Fresher shuffle: fewer repeats of the same favourites",
        "Fixes & improvements, including two songs playing at once"
    ),
    "1.4" to listOf(
        "Artist pages: a full-size portrait, and the app takes on its colours",
        "Mixes for you on Home, made from your genres, artists and favourites",
        "Smarter autoplay when your queue ends; turn it off in Settings → Playback",
        "Optional song analysis for Upbeat and Calm mixes (off until you turn it on)",
        "Downloads: the cloud becomes a progress ring, with pause and resume",
        "Fixes & improvements, including Home sections that wouldn't switch off"
    ),
    "1.5" to listOf(
        "Music on this phone: play the songs stored on your phone with your server's, even offline. Settings → Music sources",
        "Jellyfin servers, alongside Navidrome and other OpenSubsonic servers",
        "Edit a song's title, artist, genre and year from its options",
        "The player grows out of the mini player and follows your finger when you drag it",
        "Covers and colours fade into the next song, and lyrics glide line by line",
        "Fixes & improvements, including Sonic Lab's mood cards"
    ),
    "1.6" to listOf(
        "Your server's playlists, next to the ones you make in Ondalune",
        "Music folders: only the folders you pick on your phone join your library. Settings → Music sources",
        "Your Mix is fresh every time; ratings are gone and hearts stay",
        "The real audio quality under the cover, and a song's real tempo in the speed controls",
        "Update notices, and an easy way to find your downloads",
        "Fixes & improvements, including details that were made up when the server didn't send them"
    ),
    "1.7" to listOf(
        "A new player where the cover fills the screen. Prefer the old one? Settings → Appearance → Player",
        "Your next songs are saved ahead, so they start right away, even on a slow server",
        "Covers stay on your phone and load instantly",
        "Hi-res, 24-bit and Dolby songs play at their real quality",
        "Lyrics from LRCLIB when your server has none, and Android Auto",
        "Fixes & improvements: a play now counts after 30 seconds of listening"
    ),
    "1.8" to listOf(
        "A new look: a proper light mode, clearer search, and player buttons that show when they're on",
        "Settings in plain words, one row per choice",
        "Updates show up when you open the app, and the previous version is one tap away",
        "Empty Favourites and Playlists tell you how to fill them",
        "Fixes & improvements: switching between dark and light no longer restarts the app"
    ),
    "2.0" to listOf(
        "Ondalune now wears your phone's colours, in light or dark",
        "The player is painted from the cover: the picture, then the same cover blurred behind everything",
        "The mini player and the playing song pick up the cover's colour, wherever you are",
        "Album pages sit on their blurred cover too",
        "Open song files from any app with Ondalune, and pick it as your music player",
        "Fixes & improvements: Dolby Atmos songs play on tablets and phones without Dolby, and Ondalune stays in your recent apps after you leave it"
    )
)

/** The picture on a page of a release's intro. */
enum class IntroArt {
    YOUTUBE_LIBRARY, CATALOG_SEARCH, STREAM_ONLY, YOUTUBE_SIGN_IN, REPORT, ICON,
    THEMES, REMIX, NAVIGATION, BALL, PAGES, ORBITS, SONGS
}

/**
 * One full-screen page of a release's intro, shown instead of the "What's new" dialog. A
 * [youTubeSignIn] page offers to sign in to YouTube Music there, or later. [steps] says how to get
 * to what the page is about, one thing to do at a time.
 */
data class ReleaseIntroPage(
    val art: IntroArt,
    val title: String,
    val body: String,
    val youTubeSignIn: Boolean = false,
    val steps: List<String> = emptyList()
)

/** YouTube Music sign-in as the release intro shows it. */
data class YouTubeSignInState(val signedIn: Boolean = false, val signingIn: Boolean = false, val error: String? = null)

/**
 * Releases big enough for full pages rather than a dialog. YouTube Music is only described in
 * the GitHub build, the one that has it; the F-Droid and Play builds never mention it.
 */
fun releaseIntroPages(
    version: String,
    youTube: Boolean = io.github.roggzuay.ondalune.ytm.YouTubeMusic.AVAILABLE
): List<ReleaseIntroPage>? = when (version) {
    "2.2" -> buildList {
        if (youTube) {
            add(
                ReleaseIntroPage(
                    IntroArt.YOUTUBE_LIBRARY, "Your YouTube Music, in Ondalune",
                    "New: YouTube Music as a music source. Your songs, liked songs, albums and playlists sit " +
                        "next to your server's music, and the source filter shows one or both."
                )
            )
            add(
                ReleaseIntroPage(
                    IntroArt.CATALOG_SEARCH, "Search beyond your library",
                    "Search also finds songs on YouTube Music that aren't in your library yet. Play one right " +
                        "away, or heart it to add it to your YouTube Music likes."
                )
            )
            add(
                ReleaseIntroPage(
                    IntroArt.STREAM_ONLY, "Streamed, never downloaded",
                    "Songs from YouTube Music play online only. Ondalune never downloads anything from " +
                        "YouTube, so they have no download button and need a connection. Songs from your own " +
                        "server still download for offline listening, as before."
                )
            )
            add(
                ReleaseIntroPage(
                    IntroArt.YOUTUBE_SIGN_IN, "Sign in now, or later",
                    "Sign in to bring your YouTube Music library in. Not now? Tap Later: you can sign in " +
                        "any time in Settings → Music sources.",
                    youTubeSignIn = true
                )
            )
        }
        add(
            ReleaseIntroPage(
                IntroArt.REPORT, "Report a problem",
                "Settings → Report a problem opens the bug form on GitHub and shares a diagnostic report you " +
                    "can read first. Server addresses, names, passwords and sign-in details are removed on " +
                    "your phone. If Ondalune ever closes on its own, it offers to report it the next time."
            )
        )
        add(
            ReleaseIntroPage(
                IntroArt.ICON, "A new icon",
                "The Lunar O: a white disc whose opening ends in a wave, on black with two faint record " +
                    "grooves. Chose Paper, Slate or Graphite? Your choice stays, with the new shape."
            )
        )
    }
    "2.5" -> listOf(
        ReleaseIntroPage(
            IntroArt.THEMES, "Make Ondalune yours",
            "Six themes change the colours, shapes, lists and Home in one tap. Your own choices stay until you pick one.",
            steps = listOf("Open Settings → Appearance.", "Tap a theme at the top. Undo puts your look back.", "Save look, at the end of the row, keeps your own. Share it from its menu.")
        ),
        ReleaseIntroPage(
            IntroArt.REMIX, "Spin a new look",
            "Remix deals a whole look like a fruit machine, with parts that suit each other.",
            steps = listOf("In Settings → Appearance, tap Remix a new look.", "Tap Spin. Lock the reels you like and spin the rest.", "Tap Use this look. Undo is there if you change your mind.")
        ),
        ReleaseIntroPage(
            IntroArt.NAVIGATION, "Your icons, your order",
            "Home in the middle, Favourites on the left: the navigation bar shows what you want, where you want it.",
            steps = listOf("Open Settings → Appearance → Navigation bar.", "Drag an icon to its place.", "Add or take off icons below, from three to six.")
        ),
        ReleaseIntroPage(
            IntroArt.BALL, "A navigation bar that rolls away",
            "Ball is a new bar style: a small glass ball in the corner, so your music has the rest of the screen.",
            steps = listOf("In Settings → Appearance → Navigation bar, choose Ball.", "Tap the ball and the bar rolls out to the left.", "Choose a page, or tap anywhere else, and it rolls up again.")
        ),
        ReleaseIntroPage(
            IntroArt.PAGES, "Covers right up to the top",
            "Artist portraits, and album covers with the Banner header, start at the top edge of the screen and melt into a blur of their own colours.",
            steps = listOf("Open an album or an artist.", "Tap the sliders button at the top right.", "Change anything there. On an album, try Banner.")
        ),
        ReleaseIntroPage(
            IntroArt.ORBITS, "See what plays next",
            "In the Orbits background the next song's cover is the ball in the middle, and the two after it circle it like comets. Tide, Lava lamp and Stardust are new too.",
            steps = listOf("Open Settings → Appearance → Player background.", "Choose Orbits.", "Play something and open the full player.")
        ),
        ReleaseIntroPage(
            IntroArt.SONGS, "Songs, your way",
            "Pick what each song row shows, and what a tap, a hold and each swipe do.",
            steps = listOf("For the rows: Settings → Appearance → Lists.", "For the gestures: Settings → Appearance → Taps and swipes.", "To read these pages again: Settings → What's new in 2.5.")
        )
    )
    else -> null
}

/** "1.1.0-preview" → "1.1". */
fun majorMinor(versionName: String): String = versionName.split('.', '-').take(2).joinToString(".")

/**
 * The notes to show on this launch, or null. Fresh installs see nothing (onboarding covers them);
 * an update shows its version's notes once, until [lastSeen] records that version.
 */
fun whatsNewToShow(versionName: String, lastSeen: String?, isUpdate: Boolean): ReleaseNotes? {
    val version = majorMinor(versionName)
    if (version == lastSeen || (lastSeen == null && !isUpdate)) return null
    return newsOf(version)
}

/** What [version] (like "2.5") brought, or null when it has nothing to show. */
fun newsOf(version: String): ReleaseNotes? =
    (releaseNotes[version] ?: releaseIntroPages(version)?.map { it.title })?.let { ReleaseNotes(version, it) }

/** Opens the version's news again: it is shown once after an update, and is easily skipped. */
@Composable
fun WhatsNewRow(version: String, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    SpringPressableSurface(
        onClick = onOpen,
        color = MaterialTheme.colorScheme.surfaceContainer,
        cornerRadius = 22.dp,
        modifier = modifier.fillMaxWidth().testTag("whats_new_row")
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.NewReleases, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text("What's new in $version", style = MaterialTheme.typography.titleMedium)
                Text("The new features, and where to find them", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun WhatsNewDialog(notes: ReleaseNotes, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("whats_new_dialog"),
        title = { Text("What's new in ${notes.version}") },
        text = { NoteBullets(notes.items) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Got it") } }
    )
}

/** A quiet card at the top of Home while a newer release is out. */
@Composable
fun UpdateBanner(update: AppUpdate, onView: () -> Unit, onLater: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth().testTag("update_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(
                "Ondalune ${update.version} is available",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onLater) { Text("Later") }
            FilledTonalButton(onClick = onView) { Text("View") }
        }
    }
}

/**
 * Shown once, on the first launch: the navigation bar now blends into the page, and this says
 * where to change it back. It sits just above the bar it is about, so there is no need to describe
 * which thing is meant.
 */
@Composable
fun NavBarIntroNote(onOpenAppearance: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth().testTag("nav_bar_intro_note")
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp)) {
            Text(
                "The bar and the mini player blend into the page",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                "Prefer them as a floating capsule? Settings → Appearance → Navigation bar.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.testTag("nav_bar_intro_dismiss")) {
                    Text("Got it")
                }
                FilledTonalButton(onClick = onOpenAppearance, modifier = Modifier.testTag("nav_bar_intro_change")) {
                    Text("Change it")
                }
            }
        }
    }
}

/**
 * The update's details: this version and the new one, its date and notes, and the way to update
 * that fits how this copy was installed. A GitHub copy downloads and installs it here (Android asks
 * to confirm); an F-Droid copy is sent to F-Droid, which builds and signs its own; any other copy
 * gets instructions, never an APK that wouldn't install over it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateDetailsSheet(
    update: AppUpdate,
    installedVersion: String,
    source: InstallSource,
    install: UpdateInstallState,
    onUpdate: () -> Unit,
    onAllowInstalls: () -> Unit,
    onInstall: (File) -> Unit,
    onCancel: () -> Unit,
    onOpenLink: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .testTag("update_details"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Ondalune ${update.version}" + if (update.prerelease) " (pre-release)" else "",
                style = MaterialTheme.typography.headlineSmall
            )
            StatusText(listOfNotNull("You have $installedVersion", update.publishedOn.takeIf { it.isNotBlank() }?.let { "released $it" }).joinToString(" · "))
            NoteBullets(
                update.notes.ifEmpty { listOf("Fixes & improvements") },
                Modifier.weight(1f, fill = false).heightIn(max = 320.dp).verticalScroll(rememberScrollState())
            )
            when (source) {
                InstallSource.GITHUB -> when (install) {
                    UpdateInstallState.Idle -> Unit
                    is UpdateInstallState.Downloading -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LinearProgressIndicator(progress = { install.progress }, modifier = Modifier.fillMaxWidth())
                        StatusText("Downloading… ${(install.progress * 100).roundToInt()}%")
                    }
                    is UpdateInstallState.NeedsPermission ->
                        StatusText("To install it, allow Ondalune to install apps. You'll come straight back here.")
                    is UpdateInstallState.Ready ->
                        StatusText("Android will ask you to confirm. Ondalune closes while it updates; open it again afterwards.")
                    is UpdateInstallState.Failed -> StatusText(install.message, MaterialTheme.colorScheme.error)
                }
                InstallSource.FDROID ->
                    StatusText("Ondalune came from F-Droid, so F-Droid delivers this update once it has built it. Update it there.")
                InstallSource.OTHER ->
                    StatusText(
                        "This copy of Ondalune wasn't installed from its GitHub releases or F-Droid, so it can't update " +
                            "itself, and a release APK wouldn't install over it. Update it the way you installed it."
                    )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.End).padding(bottom = 12.dp)) {
                TextButton(onClick = onDismiss) { Text("Not now") }
                TextButton(onClick = { onOpenLink(update.pageUrl) }) { Text("Release notes") }
                when (source) {
                    InstallSource.GITHUB -> when (install) {
                        UpdateInstallState.Idle -> FilledTonalButton(onClick = onUpdate, modifier = Modifier.testTag("update_now")) { Text("Update") }
                        is UpdateInstallState.Downloading -> TextButton(onClick = onCancel) { Text("Cancel") }
                        is UpdateInstallState.NeedsPermission -> FilledTonalButton(onClick = onAllowInstalls) { Text("Open settings") }
                        is UpdateInstallState.Ready -> FilledTonalButton(onClick = { onInstall(install.apk) }) { Text("Install") }
                        is UpdateInstallState.Failed -> FilledTonalButton(onClick = onUpdate) { Text("Try again") }
                    }
                    InstallSource.FDROID -> FilledTonalButton(onClick = { onOpenLink(FDROID_PAGE) }) { Text("Open F-Droid") }
                    InstallSource.OTHER -> Unit
                }
            }
        }
    }
}

/** F-Droid's page for Ondalune; the F-Droid app opens it. */
private const val FDROID_PAGE = "https://f-droid.org/packages/io.github.roggzuay.ondalune/"

/** A small, lasting reminder at the top of Home once the update banner is put off with "Later". */
@Composable
fun UpdateIndicator(update: AppUpdate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier.testTag("update_indicator")
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
            Spacer(Modifier.width(10.dp))
            Text("Update available: ${update.version}", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun UpdatesCard(
    available: AppUpdate?,
    status: UpdateCheckStatus,
    autoCheck: Boolean,
    onCheckNow: () -> Unit,
    onView: () -> Unit,
    onSetAutoCheck: (Boolean) -> Unit,
    notify: Boolean = true,
    onSetNotify: (Boolean) -> Unit = {},
    prereleases: Boolean = false,
    onSetPrereleases: (Boolean) -> Unit = {},
    previous: AppUpdate? = null,
    onGoBack: (() -> Unit)? = null,
    onAllVersions: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape((22.dp * LocalCornerScale.current).coerceAtMost(40.dp)),
        modifier = modifier.fillMaxWidth().testTag("updates_card")
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(20.dp))
                Column(Modifier.weight(1f)) {
                    Text("Updates", style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            available != null -> "Ondalune ${available.version} is available"
                            status == UpdateCheckStatus.CHECKING -> "Checking…"
                            status == UpdateCheckStatus.UP_TO_DATE -> "Version ${BuildConfig.VERSION_NAME} · up to date"
                            status == UpdateCheckStatus.FAILED -> "Couldn't reach GitHub. Try again later"
                            else -> "Version ${BuildConfig.VERSION_NAME}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                when {
                    available != null -> FilledTonalButton(onClick = onView) { Text("View") }
                    status == UpdateCheckStatus.CHECKING ->
                        CircularProgressIndicator(Modifier.padding(horizontal = 12.dp).size(24.dp), strokeWidth = 3.dp)
                    else -> FilledTonalButton(onClick = onCheckNow, modifier = Modifier.testTag("check_updates_now")) {
                        Text("Check now")
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text("Check automatically", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "In the background, and whenever you open the app or pull Home down, asks GitHub for a newer version",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = autoCheck,
                    onCheckedChange = onSetAutoCheck,
                    modifier = Modifier.testTag("toggle_check_updates")
                )
            }
            if (autoCheck) {
                SwitchLine("Notify me", "A quiet notification once per new version; Home keeps showing it until you update", notify, onSetNotify, "toggle_update_notifications")
            }
            SwitchLine("Include pre-releases", "Test versions before they are released. Off: stable releases only", prereleases, onSetPrereleases, "toggle_update_prereleases")
            if (previous != null && onGoBack != null) ActionLine(
                "Previous version", "Go back to ${previous.version}. Clears the app's data", "Go back", onGoBack, "go_back_version"
            )
            ActionLine("All versions", "Pick any release on GitHub", "Open", onAllVersions, "all_versions")
        }
    }
}

@Composable
private fun ActionLine(title: String, detail: String, button: String, onClick: () -> Unit, tag: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onClick, modifier = Modifier.testTag(tag)) { Text(button) }
    }
}

/**
 * Going back one version. Android only lets an older version in once this one is removed, which
 * clears the app's data, so this says so plainly and saves the older APK before asking to remove.
 */
@Composable
fun RollbackDialog(state: RollbackState, onStart: () -> Unit, onRemove: () -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        modifier = Modifier.testTag("rollback_dialog"),
        title = { Text("Go back to ${state.version}?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (state) {
                    is RollbackState.Confirm -> {
                        StatusText(
                            "Android only installs an older version after this one is removed. " +
                                "Ondalune saves ${state.version} to your Downloads folder first."
                        )
                        DataLossNote()
                    }
                    is RollbackState.Downloading -> {
                        LinearProgressIndicator(progress = { state.progress }, modifier = Modifier.fillMaxWidth())
                        StatusText("Downloading… ${(state.progress * 100).roundToInt()}%")
                    }
                    is RollbackState.Saved -> {
                        StatusText(
                            "${state.fileName} is in your Downloads. Next, remove this version when Android asks, then open " +
                                "that file from Downloads to install ${state.version}."
                        )
                        DataLossNote()
                    }
                    is RollbackState.Failed -> StatusText(state.message, MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            when (state) {
                is RollbackState.Confirm -> TextButton(onClick = onStart, modifier = Modifier.testTag("rollback_start")) { Text("Continue") }
                is RollbackState.Downloading -> Unit
                is RollbackState.Saved -> TextButton(onClick = onRemove, modifier = Modifier.testTag("rollback_remove")) { Text("Remove this version") }
                is RollbackState.Failed -> TextButton(onClick = onStart) { Text("Try again") }
            }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(if (state is RollbackState.Saved) "Not now" else "Cancel") } }
    )
}

/** The cost of going back, in the error colour so it isn't skimmed past. */
@Composable
private fun DataLossNote() {
    Text(
        "This clears all of Ondalune's data on this phone: servers, settings and downloads. " +
            "Your music on the server and any files in Downloads stay.",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.testTag("rollback_data_warning")
    )
}

@Composable
private fun SwitchLine(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
    }
}

@Composable
private fun StatusText(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
}

@Composable
private fun NoteBullets(items: List<String>, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.forEach { item ->
            Row {
                Box(
                    Modifier
                        .padding(top = 8.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    item,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
