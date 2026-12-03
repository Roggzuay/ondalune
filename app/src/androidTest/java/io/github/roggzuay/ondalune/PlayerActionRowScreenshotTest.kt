package io.github.roggzuay.ondalune

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.model.RepeatMode
import io.github.roggzuay.ondalune.data.model.ShuffleMode
import io.github.roggzuay.ondalune.data.model.SleepTimerState
import io.github.roggzuay.ondalune.ui.screens.PlayerActionRow
import io.github.roggzuay.ondalune.ui.screens.PlayerDownload
import io.github.roggzuay.ondalune.ui.theme.OndaluneExpressiveTheme
import io.github.roggzuay.ondalune.data.model.AppThemeMode
import io.github.roggzuay.ondalune.ui.viewmodel.NowPlayingSheetTab
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

/**
 * Renders the player's new bottom row on a real device and keeps a picture of it, so the row can be
 * looked at without driving a whole playback session. It asserts what it photographs.
 */
@RunWith(AndroidJUnit4::class)
class PlayerActionRowScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun shot(name: String) {
        compose.waitForIdle()
        Thread.sleep(600)
        val bitmap: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.externalCacheDir, "shots")
        dir.mkdirs()
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun theRowAndItsMoreSheetArePhotographed() {
        compose.setContent {
            OndaluneExpressiveTheme(seedHex = "#C2410C", themeMode = AppThemeMode.DARK) {
                Box(
                    modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    PlayerActionRow(
                        trackKey = "1:song-1",
                        isPlaying = true,
                        lyricsOpen = false,
                        activeTab = NowPlayingSheetTab.COVER,
                        shuffleEnabled = true,
                        shuffleMode = ShuffleMode.SMART,
                        repeatMode = RepeatMode.ONE,
                        sleepTimerState = SleepTimerState(isActive = true, remainingMs = 23 * 60_000L),
                        download = PlayerDownload(null, {}, {}, {}, {}),
                        onSelectTab = {},
                        onTogglePlay = {},
                        onToggleShuffle = {},
                        onCycleRepeat = {},
                        onOpenSleepTimerSheet = {},
                        onShareSong = {},
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 40.dp)
                    )
                }
            }
        }

        compose.onNodeWithTag("player_more_button").assertExists()
        compose.onNodeWithTag("share_song_pill").assertDoesNotExist()
        shot("player-row-resting")

        compose.onNodeWithTag("player_more_button").performClick()
        compose.onNodeWithTag("open_sleep_timer_pill").assertExists()
        compose.onNodeWithTag("share_song_pill").assertExists()
        compose.onNodeWithTag("now_playing_download").assertExists()
        shot("player-row-more-sheet")
    }
}
