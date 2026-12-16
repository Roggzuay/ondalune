package io.github.roggzuay.ondalune.ui.components

import io.github.roggzuay.ondalune.data.model.deviceWord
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
/** [pages] are shown one by one when there are any, [items] as a list when not. */
data class ReleaseNotes(val version: String, val items: List<String>, val pages: List<ReleaseIntroPage>? = null)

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
    THEMES, REMIX, NAVIGATION, BALL, PAGES, ORBITS, SONGS, TABLET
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
    youTube: Boolean = io.github.roggzuay.ondalune.ytm.YouTubeMusic.AVAILABLE,
    tablet: Boolean = false,
    since: String? = null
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
    // 2.5.1 added the tablet's page; the rest is for whoever comes from before 2.5.
    "2.5" -> listOf(tabletPage).filter { tablet && isBefore(since, "2.5.1") } + lookGuide.filter { isBefore(since, "2.5") }
    else -> null
}?.ifEmpty { null }

private val tabletPage = ReleaseIntroPage(
    IntroArt.TABLET, "Room to spread out",
    "Studio fits your playlists, the page and the queue on one screen. Gallery gives covers the full width. Listening leaves the player open while you browse.",
    steps = listOf("Go to Settings → Appearance → Tablet layout.", "Pick Studio, Gallery or Listening. Classic brings back what you had.", "Only want one thing different? Tap that part of the little screen.")
)

/** What 2.5 brought: how the app looks, and where to change it. */
private val lookGuide = listOf(
    ReleaseIntroPage(
        IntroArt.THEMES, "Six looks to try on",
        "Each one repaints the whole app, from the colours to the corners of your covers. Doesn't suit you? Tap Undo and forget it happened.",
        steps = listOf("Go to Settings → Appearance. The themes are first.", "Tap one, then go and look around.", "Found yours? Save look keeps it. The ⋮ on its card has Share, for a friend.")
    ),
    ReleaseIntroPage(
        IntroArt.REMIX, "Feeling lucky?",
        "Remix is a slot machine for looks. Some spins are lovely and some are a bit much, so every one of them can be undone.",
        steps = listOf("Go to Settings → Appearance → Remix a new look.", "Tap Spin. Lock the reels you like and go again.", "Tap Use this look when you land on a good one.")
    ),
    ReleaseIntroPage(
        IntroArt.NAVIGATION, "Put Home under your thumb",
        "The bar takes three to six icons in whatever order you like. Take Playlists off and it waits for you at the top of Library.",
        steps = listOf("Go to Settings → Appearance → Navigation bar.", "Drag the icons around until it feels right.", "Tap an icon and then Take off to send it away. The Add buttons bring it back.")
    ),
    ReleaseIntroPage(
        IntroArt.BALL, "A bar that curls up",
        "Ball turns the navigation bar into a glass marble that naps in the corner. Give it a tap and out it rolls.",
        steps = listOf("Go to Settings → Appearance → Navigation bar and pick Ball.", "Tap the marble to wake it.", "Pick a page and it curls up again. Tapping outside works too.")
    ),
    ReleaseIntroPage(
        IntroArt.PAGES, "Let the pictures breathe",
        "Artist photos reach the very top of the screen now. Album covers can too: choose the Banner header and the page takes on the cover's colours.",
        steps = listOf("Open any album or artist.", "Tap the sliders in the top corner.", "On an album, start with Banner. Cover size is in there as well.")
    ),
    ReleaseIntroPage(
        IntroArt.ORBITS, "Guess the next song",
        "In Orbits, the cover floating behind the player is what's up next, with two more flying round it. Tide, Lava lamp and Stardust are there for calmer days.",
        steps = listOf("Go to Settings → Appearance → Player background.", "Pick Orbits.", "Play an album, open the player and skip a song or two.")
    ),
    ReleaseIntroPage(
        IntroArt.SONGS, "Teach your swipes new tricks",
        "Left can be a heart and right can be the queue, or the other way round. Song rows can show plays, year, BPM or key while you're at it.",
        steps = listOf("Gestures are in Settings → Appearance → Taps and swipes.", "Rows are in Settings → Appearance → Lists.", "Want this tour again? Settings → What's new in 2.5.")
    )
)

/** "1.1.0-preview" → "1.1". */
fun majorMinor(versionName: String): String = versionName.split('.', '-').take(2).joinToString(".")

/** "2.5.1-preview" → "2.5.1", what `whats_new_seen` keeps. Versions before 2.5.1 kept only "2.5". */
fun releaseNumber(versionName: String): String = versionName.substringBefore('-')

/**
 * The notes to show on this launch, or null. Fresh installs see nothing (onboarding covers them);
 * an update shows its version's notes once, until [lastSeen] records that version. A patch has no
 * news, apart from 2.5.1 on a tablet.
 */
fun whatsNewToShow(versionName: String, lastSeen: String?, isUpdate: Boolean, tablet: Boolean = false): ReleaseNotes? {
    val version = majorMinor(versionName)
    if (lastSeen == null && !isUpdate) return null
    val patch = lastSeen != null && majorMinor(lastSeen) == version
    if (patch && !(version == "2.5" && tablet && isBefore(lastSeen, "2.5.1"))) return null
    return newsOf(version, tablet, since = lastSeen)?.let { if (patch) it.copy(version = releaseNumber(versionName)) else it }
}

/** What [version] (like "2.5") brought since [since], or null when it has nothing to show. */
fun newsOf(version: String, tablet: Boolean = false, since: String? = null): ReleaseNotes? {
    val pages = releaseIntroPages(version, tablet = tablet, since = since)
    return (releaseNotes[version] ?: pages?.map { it.title })?.let { ReleaseNotes(version, it, pages) }
}

/** Whether [version] (like "2.3" or "2.5.1") came before [other]; a version never recorded did. */
private fun isBefore(version: String?, other: String): Boolean {
    val (a, b) = listOf(version.orEmpty(), other).map { v -> v.split('.').map { it.toIntOrNull() ?: 0 } }
    val difference = (0..2).map { a.getOrElse(it) { 0 }.compareTo(b.getOrElse(it) { 0 }) }.firstOrNull { it != 0 } ?: 0
    return difference < 0
}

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
        "This clears all of Ondalune's data on this $deviceWord: servers, settings and downloads. " +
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
