package io.github.roggzuay.ondalune

import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import io.github.roggzuay.ondalune.ui.viewmodel.LoopSettings
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.screens.NowPlayingStudioOverlay
import io.github.roggzuay.ondalune.ui.screens.PlayerSheetState
import io.github.roggzuay.ondalune.ui.viewmodel.NowPlayingSheetTab
import io.github.roggzuay.ondalune.ui.theme.OndaluneExpressiveTheme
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

    private fun loopCard(loop: LoopUi, bpm: Float? = 120f, durationMs: Long = 273_000, waveform: FloatArray? = null,
                         onHere: () -> Unit = {}, onPlayOn: () -> Unit = {}, onMove: (Long) -> Unit = {}) =
        compose.setContent { MaterialTheme {
            ShortcutMenu(SoundShortcut.LOOP, RecipeSound(), bpm, loop, {}, {}, {}, {}, {}, onMove, { 5_000L }, durationMs,
                waveform, onHere, onPlayOn)
        } }

    @Test fun oneBeatIsSingular() {
        loopCard(LoopUi(available = true, settings = LoopSettings(beats = 1f)))
        compose.onNodeWithText("Length · 1 beat").assertExists()
        compose.onNodeWithText("1 beats").assertDoesNotExist()
    }

    @Test fun barShowsThePartAndDraggingMovesIt() {
        var ui by mutableStateOf(LoopUi(available = true, startMs = 5_300, lengthMs = 8_000))
        loopCard2({ ui }) { ui = ui.copy(startMs = it) }
        compose.onNodeWithTag("loop_part", useUnmergedTree = true).assertTextEquals("Part · 0:05.3 – 0:13.3")
        compose.onNodeWithTag("loop_part_bar").performSemanticsAction(SemanticsActions.SetProgress) { it(65_000f) }
        assertEquals(65_000L, ui.startMs)
        compose.onNodeWithTag("loop_part", useUnmergedTree = true).assertTextEquals("Part · 1:05.0 – 1:13.0")
        // At 120 BPM a beat is half a second.
        compose.onNodeWithTag("loop_later").performClick()
        assertEquals(65_500L, ui.startMs)
        repeat(2) { compose.onNodeWithTag("loop_earlier").performClick() }
        assertEquals(64_500L, ui.startMs)
    }

    @Test fun holdingAnArrowMovesInTenthsUntilLetGo() {
        var ui by mutableStateOf(LoopUi(available = true, startMs = 10_000, lengthMs = 2_000))
        loopCard2({ ui }) { ui = ui.copy(startMs = it) }
        compose.onNodeWithTag("loop_later").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithTag("loop_later").performTouchInput { up() }
        val moved = ui.startMs - 10_000
        assertTrue("several fine steps: $moved", moved >= 300)
        assertEquals("in tenths, never a beat: $moved", 0L, moved % LoopNudgeMs)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals("stops when let go", 10_000 + moved, ui.startMs)
    }

    @Test fun withoutATempoATapMovesATenth() {
        var started = 0L
        loopCard(LoopUi(available = true, startMs = 10_000, lengthMs = 2_000), bpm = null) { started = it }
        compose.onNodeWithTag("loop_later").performClick()
        assertEquals(10_100L, started)
    }

    @Test fun loopHereStartsTheMomentTheFingerLands() {
        var here = 0
        loopCard(LoopUi(available = true, startMs = 10_000, lengthMs = 2_000), onHere = { here++ })
        compose.onNodeWithTag("loop_play_on").assertDoesNotExist()
        compose.onNodeWithTag("loop_here").performTouchInput { down(center) }
        assertEquals("on touch, before the finger lifts", 1, here)
        compose.onNodeWithTag("loop_here").performTouchInput { up() }
        assertEquals("the lift doesn't loop again", 1, here)
    }

    @Test fun aRunningLoopOffersPlayOnInstead() {
        var playOn = 0
        loopCard(LoopUi(available = true, running = LoopState(10_000, 2_000, 4, 1), startMs = 10_000, lengthMs = 2_000),
            onPlayOn = { playOn++ })
        compose.onNodeWithTag("loop_here").assertDoesNotExist()
        compose.onNodeWithTag("loop_play_on").performClick()
        assertEquals(1, playOn)
    }

    @Test fun loopHereIsOffWhilePaused() {
        var here = 0
        loopCard(LoopUi(available = false, startMs = 10_000, lengthMs = 2_000), onHere = { here++ })
        compose.onNodeWithTag("loop_here").assertIsNotEnabled().performClick()
        assertEquals(0, here)
    }

    @Test fun theBarStillMovesTheLoopOverAWaveform() {
        var started = 0L
        loopCard(LoopUi(available = true, startMs = 10_000, lengthMs = 2_000), waveform = FloatArray(200) { it / 200f }) { started = it }
        compose.onNodeWithTag("loop_part_bar").performSemanticsAction(SemanticsActions.SetProgress) { it(100_000f) }
        assertEquals(100_000L, started)
    }

    /** The room the card has on a 412 dp wide phone with three-button navigation. */
    @Config(qualifiers = "w412dp-h915dp")
    @Test fun theWholeLoopCardFitsAPhoneWithoutScrolling() {
        compose.setContent { OndaluneExpressiveTheme { Box(Modifier.size(343.dp, 363.dp)) {
            ShortcutMenu(SoundShortcut.LOOP, RecipeSound(), 120f, LoopUi(available = true, startMs = 5_300, lengthMs = 8_000),
                {}, {}, {}, {}, {}, {}, { 5_000L }, 273_000, FloatArray(200) { .5f })
        } } }
        for (tag in listOf("loop_remember", "shortcut_done", "loop_length_16.0", "loop_repeats", "loop_here", "loop_earlier", "loop_later", "loop_part_bar")) {
            val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
            assertEquals("$tag is cut off", node.size.height.toFloat(), node.boundsInRoot.height, 1f)
        }
    }

    private fun loopCard2(loop: () -> LoopUi, onMove: (Long) -> Unit) = compose.setContent { MaterialTheme {
        ShortcutMenu(SoundShortcut.LOOP, RecipeSound(), 120f, loop(), {}, {}, {}, {}, {}, onMove, { 5_000L }, 273_000)
    } }

    @Test fun aFingerOnTheBarReportsEveryStep() {
        val moves = mutableListOf<Long>()
        loopCard(LoopUi(available = true, lengthMs = 8_000)) { moves += it }
        compose.onNodeWithTag("loop_part_bar").performScrollTo().performTouchInput {
            // From the middle: the bar's edges are next to its arrows.
            down(center); repeat(10) { moveBy(Offset(width / 24f, 0f)) }; up()
        }
        assertTrue("heard while dragging, not only on release: $moves", moves.distinct().size > 5)
        assertEquals(moves.sorted(), moves)
    }

    @Test fun barStopsWhereALoopNoLongerFitsAndRestsWhenPaused() {
        var moved = 0L
        loopCard(LoopUi(available = true, startMs = 4_750, lengthMs = 8_000), durationMs = 5_000) { moved = it }
        compose.onNodeWithTag("loop_part", useUnmergedTree = true).assertTextEquals("Part · 0:04.7 – 0:05.0")
        compose.onNodeWithTag("loop_later").assertIsNotEnabled()
        compose.onNodeWithTag("loop_part_bar").performSemanticsAction(SemanticsActions.SetProgress) { it(5_000f) }
        assertTrue(moved <= 4_750L)
    }

    @Test fun barIsOffWhilePaused() {
        loopCard(LoopUi(available = false, startMs = 5_300, lengthMs = 8_000))
        compose.onNodeWithTag("loop_part_bar").assertIsNotEnabled()
        compose.onNodeWithTag("loop_earlier").assertIsNotEnabled()
    }

    @Test fun loopTimesReadInTenths() {
        assertEquals("0:00.0", loopTime(-5))
        assertEquals("0:05.3", loopTime(5_399))
        assertEquals("12:05.0", loopTime(725_000))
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
