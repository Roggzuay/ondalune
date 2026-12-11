package io.github.roggzuay.ondalune

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.roggzuay.ondalune.data.recipe.*
import io.github.roggzuay.ondalune.ui.screens.sound.*
import io.github.roggzuay.ondalune.ui.viewmodel.LoopUi
import io.github.roggzuay.ondalune.ui.viewmodel.SoundShortcut
import io.github.roggzuay.ondalune.ui.components.ExpressiveTransportGroup
import io.github.roggzuay.ondalune.audio.LoopState
import androidx.compose.ui.semantics.SemanticsActions
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.screens.NowPlayingStudioOverlay
import io.github.roggzuay.ondalune.ui.screens.PlayerSheetState
import io.github.roggzuay.ondalune.ui.viewmodel.NowPlayingSheetTab
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayerShortcutsTest {
    @get:Rule val compose = createComposeRule()
    private val shortcuts = PlayerShortcutState()
    private var sound by mutableStateOf(RecipeSound())
    private var reset: SoundShortcut? = null

    private fun show(loop: LoopUi = LoopUi()) {
        shortcuts.ringOpen = true
        compose.setContent { MaterialTheme { Column {
            ShortcutRing(shortcuts.ringOpen, sound, loop,
                { shortcut -> shortcuts.choose(shortcut, sound, loop,
                    onChange = { sound = it(sound) }, onReset = { reset = it },
                    onLoopFire = { true }, onLoopStop = {}) }, {}, {}, shortcuts::dismissRing)
            shortcuts.openShortcut?.let {
                ShortcutMenu(it, sound, null, loop, { sound = it(sound) }, {}, {}, {}, shortcuts::closeMenu)
            }
        } } }
    }

    @Test fun highlightedShortcutResetsInsteadOfOpening() {
        sound = RecipeSound(echo = EchoSettings(250f, null, .3f, .25f, false, 12000f))
        show()
        compose.onNodeWithTag("shortcut_echo").performClick()
        assertEquals(SoundShortcut.ECHO, reset)
        compose.onNodeWithTag("shortcut_menu_echo").assertDoesNotExist()
        assertFalse(shortcuts.ringOpen)
    }

    @Test fun offShortcutOpensMenuWithDefault() {
        show()
        compose.onNodeWithTag("shortcut_echo").performClick()
        assertNotNull(sound.echo)
        compose.onNodeWithTag("shortcut_menu_echo").assertExists()
        assertFalse(shortcuts.ringOpen)
    }

    @Test fun loopDisabledWhenUnavailable() {
        show()
        compose.onNodeWithTag("shortcut_loop").assertIsNotEnabled().performClick()
        assertNull(shortcuts.openShortcut)
        assertTrue(shortcuts.ringOpen)
    }

    @Test fun doneClosesMenu() {
        show()
        compose.onNodeWithTag("shortcut_punch").performClick()
        compose.onNodeWithTag("shortcut_done").performClick()
        compose.onNodeWithTag("shortcut_menu_punch").assertDoesNotExist()
    }

    @Test fun runningLoopStopsWithoutOpeningMenu() {
        var stopped = 0
        shortcuts.ringOpen = true
        shortcuts.choose(SoundShortcut.LOOP, RecipeSound(),
            LoopUi(available = true, running = LoopState(1000, 2000, 4, 0)), {}, {},
            { fail("Running loop must stop"); false }, { stopped++ })
        assertEquals(1, stopped)
        assertNull(shortcuts.openShortcut)
        assertFalse(shortcuts.ringOpen)
    }

    @Test fun failedLoopFireLeavesCoverVisible() {
        shortcuts.choose(SoundShortcut.LOOP, RecipeSound(), LoopUi(available = true), {}, {}, { false }, {})
        assertNull(shortcuts.openShortcut)
    }

    @Test fun loopMenuUsesSecondsWithoutTempoAndAtLeastTwoRepeats() {
        var length = 0f
        var repeats = 0
        var remember = false
        compose.setContent { MaterialTheme {
            ShortcutMenu(SoundShortcut.LOOP, RecipeSound(), null, LoopUi(available = true), {},
                { length = it }, { repeats = it }, { remember = it }, {})
        } }
        compose.onNodeWithTag("loop_length_0.5").performClick()
        compose.onNodeWithTag("loop_repeats").performSemanticsAction(SemanticsActions.SetProgress) { it(2f) }
        compose.onNodeWithTag("loop_remember").performClick()
        assertEquals(.5f, length, .001f)
        assertEquals(2, repeats)
        assertTrue(remember)
    }

    @Test fun loopMenuUsesBeatsWithTempo() {
        var length = 0f
        compose.setContent { MaterialTheme {
            ShortcutMenu(SoundShortcut.LOOP, RecipeSound(), 120f, LoopUi(available = true), {},
                { length = it }, {}, {}, {})
        } }
        compose.onNodeWithTag("loop_length_16.0").performClick()
        compose.onNodeWithTag("loop_length_0.5").assertDoesNotExist()
        assertEquals(16f, length, .001f)
    }

    @Test fun beatLengthsBelowEngineMinimumAreDisabled() {
        compose.setContent { MaterialTheme {
            ShortcutMenu(SoundShortcut.LOOP, RecipeSound(), 300f, LoopUi(available = true), {}, {}, {}, {}, {})
        } }
        compose.onNodeWithTag("loop_length_1.0").assertIsNotEnabled()
        compose.onNodeWithTag("loop_length_2.0").assertIsEnabled()
        compose.onNodeWithText("Loops need at least ¼ second").assertExists()
    }

    @Test fun playTapTogglesOnceAndRecordsTouchDown() {
        var toggles = 0
        var presses = 0
        var holds = 0
        compose.setContent { MaterialTheme {
            ExpressiveTransportGroup(false, false, {}, { toggles++ }, {},
                onPlayPress = { presses++ }, onPlayLongPress = { holds++ })
        } }
        compose.onNodeWithTag("now_playing_play_button").performTouchInput { click() }
        compose.runOnIdle {
            assertEquals(1, presses)
            assertEquals(1, toggles)
            assertEquals(0, holds)
        }
    }

    @Test fun playLongPressNeverToggles() {
        var toggles = 0
        var holds = 0
        compose.setContent { MaterialTheme {
            ExpressiveTransportGroup(true, false, {}, { toggles++ }, {},
                onPlayPress = {}, onPlayLongPress = { holds++ })
        } }
        compose.onNodeWithTag("now_playing_play_button").performTouchInput { longClick() }
        compose.runOnIdle {
            assertEquals(1, holds)
            assertEquals(0, toggles)
        }
    }

    @Test fun accessibleLongClickOpensShortcutsWithoutToggling() {
        var toggles = 0
        var holds = 0
        val events = mutableListOf<String>()
        compose.setContent { MaterialTheme {
            ExpressiveTransportGroup(true, false, {}, { toggles++ }, {},
                onPlayPress = { events += "press" }, onPlayLongPress = { events += "hold"; holds++ })
        } }
        compose.onNodeWithTag("now_playing_play_button")
            .performSemanticsAction(SemanticsActions.OnLongClick) { it() }
        compose.runOnIdle {
            assertEquals(1, holds)
            assertEquals(0, toggles)
            assertEquals(listOf("press", "hold"), events)
        }
    }

    @Test
    @Config(qualifiers = "w1000dp-h700dp-land")
    fun holdingPlayFromTabletLyricsReturnsToCoverBeforeShortcuts() {
        var tab by mutableStateOf(NowPlayingSheetTab.LYRICS)
        val track = SubsonicTrack("shortcut-track", 1, "Track", "Artist", "artist", "Album", "album", 180, 128, "mp3")
        val sheet = PlayerSheetState().apply { dragBy(-1f) }
        compose.setContent { MaterialTheme {
            NowPlayingStudioOverlay(
                sheet = sheet, track = track, isPlaying = true, isBuffering = false,
                positionMs = 0, audiblePositionMs = { 0 }, durationMs = 180000,
                speedPitchState = SpeedPitchState(), sleepTimerState = SleepTimerState(),
                shuffleEnabled = false, repeatMode = RepeatMode.OFF, animatedWaveEnabled = false,
                activeTab = tab, lyrics = emptyList(), queue = listOf(track), eqPreset = EqualizerPreset.FLAT_STUDIO,
                onCollapse = {}, onSelectTab = { tab = it }, onTogglePlay = {}, onSkipPrevious = {}, onSkipNext = {},
                onSeek = {}, onToggleShuffle = {}, onCycleRepeat = {}, onToggleStar = {}, onOpenSpeedPitchSheet = {},
                onOpenSleepTimerSheet = {}, onOpenSonicLab = {}, onPlayQueueTrack = {})
        } }
        compose.onNodeWithTag("now_playing_play_button").performSemanticsAction(SemanticsActions.OnLongClick) { it() }
        compose.runOnIdle { assertEquals(NowPlayingSheetTab.COVER, tab) }
        compose.onNodeWithTag("shortcut_echo").performClick()
        compose.onNodeWithTag("shortcut_menu_echo").assertExists()
    }

    @Test fun releaseDraggedOffPlayStillTogglesOnce() {
        var toggles = 0
        var holds = 0
        compose.setContent { MaterialTheme {
            ExpressiveTransportGroup(false, false, {}, { toggles++ }, {},
                onPlayPress = {}, onPlayLongPress = { holds++ })
        } }
        compose.onNodeWithTag("now_playing_play_button").performTouchInput {
            down(center)
            moveTo(center.copy(y = -40f), delayMillis = 50)
            up()
        }
        compose.runOnIdle {
            assertEquals(1, toggles)
            assertEquals(0, holds)
        }
    }
}
