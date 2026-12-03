package io.github.roggzuay.ondalune

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.roggzuay.ondalune.data.model.RepeatMode
import io.github.roggzuay.ondalune.data.model.ShuffleMode
import io.github.roggzuay.ondalune.data.model.SleepTimerState
import io.github.roggzuay.ondalune.ui.viewmodel.NowPlayingSheetTab
import io.github.roggzuay.ondalune.ui.screens.PlayerActionRow
import io.github.roggzuay.ondalune.ui.screens.PlayerDownload
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The player's bottom row. Five controls rest on screen — lyrics, queue, shuffle, repeat and More —
 * and the occasional three (sleep timer, share, download) live in the More sheet with their state
 * written out.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayerActionsTest {
    @get:Rule val compose = createComposeRule()

    private class Taps {
        var timer = 0
        var share = 0
        var download = 0
    }

    private fun show(
        taps: Taps = Taps(),
        timerState: SleepTimerState = SleepTimerState(),
        shuffleEnabled: Boolean = false,
        repeatMode: RepeatMode = RepeatMode.OFF,
        lyricsOpen: Boolean = false,
        trackKey: () -> String = { "song-1" }
    ): Taps {
        compose.setContent {
            MaterialTheme {
                PlayerActionRow(
                    trackKey = trackKey(),
                    isPlaying = true,
                    lyricsOpen = lyricsOpen,
                    activeTab = if (lyricsOpen) NowPlayingSheetTab.LYRICS else NowPlayingSheetTab.COVER,
                    shuffleEnabled = shuffleEnabled,
                    shuffleMode = if (shuffleEnabled) ShuffleMode.SMART else ShuffleMode.OFF,
                    repeatMode = repeatMode,
                    sleepTimerState = timerState,
                    download = PlayerDownload(
                        state = null,
                        onDownload = { taps.download++ },
                        onCancel = {},
                        onResume = {},
                        onRemove = {}
                    ),
                    onSelectTab = {},
                    onTogglePlay = {},
                    onToggleShuffle = {},
                    onCycleRepeat = {},
                    onOpenSleepTimerSheet = { taps.timer++ },
                    onShareSong = { taps.share++ }
                )
            }
        }
        return taps
    }

    private fun openMore() = compose.onNodeWithTag("player_more_button").performClick()

    @Test
    fun `five controls rest in the row and the occasional three do not`() {
        show()
        compose.onNodeWithTag("now_playing_tab_lyrics").assertExists()
        compose.onNodeWithTag("now_playing_tab_queue").assertExists()
        compose.onNodeWithTag("shuffle_button").assertExists()
        compose.onNodeWithTag("repeat_button").assertExists()
        compose.onNodeWithTag("player_more_button").assertExists()

        compose.onNodeWithTag("open_sleep_timer_pill").assertDoesNotExist()
        compose.onNodeWithTag("share_song_pill").assertDoesNotExist()
        compose.onNodeWithTag("now_playing_download").assertDoesNotExist()
    }

    @Test
    fun `the more sheet carries the timer, share and download with their state`() {
        show()
        openMore()
        compose.onNodeWithTag("open_sleep_timer_pill").assertExists()
        compose.onNodeWithTag("share_song_pill").assertExists()
        compose.onNodeWithTag("now_playing_download").assertExists()
        compose.onNodeWithText("Sleep timer").assertExists()
        compose.onNodeWithText("Off").assertExists()
        compose.onNodeWithText("Share this song").assertExists()
    }

    @Test
    fun `the sleep timer opens once, after the more sheet has closed`() {
        val taps = show()
        openMore()
        compose.onNodeWithTag("open_sleep_timer_pill").performClick()
        compose.waitUntil { taps.timer == 1 }
        assertEquals(1, taps.timer)
        compose.onNodeWithTag("open_sleep_timer_pill").assertDoesNotExist()
    }

    @Test
    fun `sharing runs once from the sheet`() {
        val taps = show()
        openMore()
        compose.onNodeWithTag("share_song_pill").performClick()
        compose.waitUntil { taps.share == 1 }
        assertEquals(1, taps.share)
        assertEquals(0, taps.timer)
    }

    @Test
    fun `more says so when the sleep timer is running`() {
        show(timerState = SleepTimerState(isActive = true, remainingMs = 23 * 60_000L))
        compose.onNodeWithContentDescription("More, sleep timer on").assertExists()
        openMore()
        compose.onNodeWithText("23:00").assertExists()
    }

    @Test
    fun `shuffle and repeat still show their state in the row`() {
        show(shuffleEnabled = true, repeatMode = RepeatMode.ONE)
        compose.onNodeWithTag("shuffle_button").assertIsOn()
        compose.onNodeWithTag("repeat_button").assertIsOn()
        compose.onNodeWithTag("now_playing_tab_lyrics").assertIsOff()
    }

    @Test
    fun `a new song starts the download control fresh`() {
        var key by mutableStateOf("1:song-1")
        val taps = show(trackKey = { key })
        openMore()
        compose.onNodeWithTag("now_playing_download").performClick()
        assertEquals(1, taps.download)
        compose.onNodeWithContentDescription("Download starting, tap to cancel").assertExists()

        // The song changes under the open sheet: the spinner belonged to the song that left.
        key = "1:song-2"
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Download starting, tap to cancel").assertDoesNotExist()
        compose.onNodeWithContentDescription("Download").assertExists()
    }

    @Test
    fun `lyrics keep a play button when the transport folds away`() {
        show(lyricsOpen = true)
        compose.onNodeWithTag("lyrics_play_pause").assertExists()
        compose.onNodeWithTag("player_more_button").assertExists()
    }
}
