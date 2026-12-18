package io.github.roggzuay.ondalune

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.audio.LoopState
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.data.recipe.Moment
import io.github.roggzuay.ondalune.ui.viewmodel.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LoopControllerTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val prefs = app.getSharedPreferences("loop_test", Context.MODE_PRIVATE)
    private val clock = TestCoroutineScheduler()
    private val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher(clock))
    private lateinit var db: OndaluneDatabase
    private val playback = FakeLoopPlayback()
    private var track = SubsonicTrack("one", 1, "Song", "Artist", "a", "Album", "al", 100, 320, "FLAC")
    private var features: SongFeatures? = null
    private lateinit var loops: LoopController

    @Before fun setup() {
        prefs.edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(app, OndaluneDatabase::class.java).allowMainThreadQueries()
            .setQueryExecutor { it.run() }.setTransactionExecutor { it.run() }.build()
        loops = controller()
        loops.onTrackChanged()
    }
    private fun controller() = LoopController(prefs, db.dao(), scope, playback, { track }, { features })
    @After fun close() { scope.cancel(); db.close() }

    @Test fun fireUsesPressPositionAndFreshFireUsesCurrent() {
        playback.position = 1200
        loops.press(100)
        playback.position = 1800
        assertTrue(loops.fire(800))
        assertEquals(1200L, playback.fired!!.startSongMs)
        loops.stop()
        assertTrue(loops.fire(900))
        assertEquals(1800L, playback.fired!!.startSongMs)
    }
    @Test fun movingTheBarLoopsThereAtOnceAndKeepsUpWithTheFinger() {
        loops.fire()
        loops.moveTo(30_000)
        assertEquals("the first move is heard at once", listOf(30_000L), playback.moves)
        for (ms in 31_000L..40_000L step 1000L) loops.moveTo(ms)
        assertEquals("the bar follows every move", 40_000L, loops.ui.value.startMs)
        assertEquals("the engine isn't sent a seek for each", 1, playback.moves.size)
        // The position ticks while dragging: the loop still playing must not pull the bar back.
        loops.refresh()
        assertEquals(40_000L, loops.ui.value.startMs)
        clock.advanceTimeBy(LoopController.MoveEveryMs + 1)
        assertEquals(listOf(30_000L, 40_000L), playback.moves)
        clock.advanceUntilIdle()
        assertEquals("nothing is sent twice", listOf(30_000L, 40_000L), playback.moves)
        assertEquals(LoopState(40_000L, 2000L, 4, 1), playback.loopState.value)
    }
    @Test fun lengthChangedMidMoveReachesTheMovedLoop() {
        loops.fire()
        loops.moveTo(30_000)
        loops.setLength(8f)
        loops.setRepeats(6)
        clock.advanceUntilIdle()
        assertEquals(LoopState(30_000L, 8000L, 6, 1), playback.loopState.value)
        assertEquals(8000L, loops.ui.value.lengthMs)
    }
    @Test fun aRememberedLoopMovesInsteadOfLeavingACopyBehind() = runBlocking {
        playback.position = 1000
        loops.fire()
        loops.setRemember(true)
        loops.moveTo(20_000)
        loops.moveTo(25_000)
        assertTrue("Remember stays on while it moves", loops.ui.value.remembered)
        clock.advanceUntilIdle()
        assertEquals(listOf(25_000L), db.dao().rememberedLoops(1, "one").map { it.atMs })
        assertEquals(listOf(25_000L), playback.scheduled.map { it.atMs })
        assertTrue(loops.ui.value.remembered)
        loops.setRemember(false)
        clock.advanceUntilIdle()
        assertTrue(db.dao().rememberedLoops(1, "one").isEmpty())
    }
    @Test fun playOnThenLoopHereLoopsFromWhatIsHeardLessTheReaction() {
        playback.position = 1000
        loops.fire()
        loops.stop()
        assertNull("the song plays on", playback.loopState.value)
        playback.position = 42_000
        assertTrue(loops.loopHere())
        assertEquals(LoopState(42_000L - LoopController.ReactionMs, 2000L, 4, 1), playback.fired)
        assertEquals(42_000L - LoopController.ReactionMs, loops.ui.value.startMs)
    }
    @Test fun loopHereNearTheStartNeverGoesBeforeIt() {
        playback.position = 40
        assertTrue(loops.loopHere())
        assertEquals(0L, playback.fired!!.startSongMs)
    }
    @Test fun loopHereDoesNothingWhenPausedOrCasting() {
        playback.playing = false
        assertFalse(loops.loopHere())
        playback.playing = true
        playback.available = false
        assertFalse(loops.loopHere())
        assertNull(playback.fired)
    }
    @Test fun aRememberedLoopFollowsLoopHere() = runBlocking {
        playback.position = 1000
        loops.fire()
        loops.setRemember(true)
        clock.advanceUntilIdle()
        loops.stop()
        playback.position = 60_000
        loops.loopHere()
        clock.advanceUntilIdle()
        val here = 60_000L - LoopController.ReactionMs
        assertEquals("moved, no copy left at the old place", listOf(here), db.dao().rememberedLoops(1, "one").map { it.atMs })
        assertTrue(loops.ui.value.remembered)
    }
    @Test fun loopHereEndsAMoveStillUnderway() {
        loops.fire()
        loops.moveTo(30_000)
        loops.moveTo(35_000)
        playback.position = 50_000
        loops.loopHere()
        clock.advanceUntilIdle()
        assertEquals("the drag's last step doesn't land after it", 50_000L - LoopController.ReactionMs, playback.loopState.value!!.startSongMs)
    }
    @Test fun forgettingMidMoveForgetsTheOldPlaceToo() = runBlocking {
        playback.position = 1000
        loops.fire()
        loops.setRemember(true)
        loops.moveTo(20_000)
        loops.setRemember(false)
        clock.advanceUntilIdle()
        assertTrue(db.dao().rememberedLoops(1, "one").isEmpty())
        assertFalse(loops.ui.value.remembered)
    }
    @Test fun movingDoesNothingWhenLoopCantRun() {
        for (change in listOf({ playback.playing = false }, { playback.playing = true; playback.available = false })) {
            change()
            loops.moveTo(5000)
            clock.advanceUntilIdle()
        }
        assertTrue(playback.moves.isEmpty())
    }
    @Test fun aNewSongEndsTheMove() {
        loops.fire()
        loops.moveTo(30_000)
        loops.moveTo(40_000)
        track = track.copy(id = "two")
        loops.onTrackChanged()
        clock.advanceUntilIdle()
        assertEquals(listOf(30_000L), playback.moves)
        assertNull(playback.loopState.value)
        assertEquals(0L, loops.ui.value.startMs)
    }
    @Test fun fireAfterEightSecondsUsesCurrentPosition() {
        loops.press(100)
        playback.position = 9000
        assertTrue(loops.fire(8101))
        assertEquals(9000L, playback.fired!!.startSongMs)
    }
    @Test fun trackChangeStopsOldLoopAndNeverRemembersItForTheNewTrack() = runBlocking {
        playback.position = 1000
        loops.fire()
        track = track.copy(id = "two")
        loops.onTrackChanged()
        assertNull(playback.loopState.value)
        loops.setRemember(true)
        assertTrue(db.dao().rememberedLoops(1, "two").isEmpty())
    }
    @Test fun trackChangeDropsPendingPress() {
        playback.position = 1000
        loops.press(100)
        track = track.copy(id = "two")
        loops.onTrackChanged()
        playback.position = 0
        assertTrue(loops.fire(500))
        assertEquals(0L, playback.fired!!.startSongMs)
        assertFalse(loops.ui.value.remembered)
    }
    @Test fun loopUnavailableWhenCasting() = unavailable { playback.available = false }
    @Test fun loopUnavailableWhenPaused() = unavailable { playback.playing = false }
    @Test fun loopUnavailableMidTransition() = unavailable { playback.available = false }
    private fun unavailable(change: () -> Unit) {
        loops.press(0)
        change()
        assertFalse(loops.fire(500))
        assertNull(playback.fired)
        assertFalse(loops.ui.value.available)
    }
    @Test fun beatsWhenTempoKnownSecondsOtherwiseAndLastUsedRememberedPerUnit() {
        loops.setLength(.5f)
        loops.fire()
        assertEquals(500L, playback.fired!!.lengthMs)
        track = track.copy(bpm = 120)
        loops.refresh()
        assertEquals(120f, loops.ui.value.tempoBpm)
        loops.setLength(8f)
        loops.fire()
        assertEquals(4000L, playback.fired!!.lengthMs)
        assertEquals(.5f, loops.ui.value.settings.seconds)
        assertEquals(8f, controller().ui.value.settings.beats)
        assertEquals(.5f, controller().ui.value.settings.seconds)
        track = track.copy(bpm = 0)
        features = SongFeatures(100f, .5f, .5f, .5f)
        loops.refresh()
        assertEquals(100f, loops.ui.value.tempoBpm)
    }
    @Test fun setRepeatsRearmsAndInvalidSettingsAreIgnoredOrClamped() {
        loops.fire()
        loops.setRepeats(8)
        assertEquals(8, playback.loopState.value!!.repeats)
        loops.setLength(4f)
        assertEquals(4000L, playback.loopState.value!!.lengthMs)
        loops.setLength(Float.NaN)
        loops.setLength(3f)
        assertEquals(4f, loops.ui.value.settings.seconds)
        loops.setRepeats(100)
        assertEquals(16, loops.ui.value.settings.repeats)
    }
    @Test fun shortBeatFromLastTrackFallsBackToPlayableLength() {
        prefs.edit().putFloat("cfg_loop_beats", 1f).commit()
        track = track.copy(bpm = 300)
        val next = controller()
        assertEquals(2f, next.ui.value.settings.beats)
        next.fire()
        assertEquals(400L, playback.fired!!.lengthMs)
        next.setLength(1f)
        assertEquals(2f, next.ui.value.settings.beats)
    }
    @Test fun rememberWritesResolvedMsAndOffDeletes() = runBlocking {
        track = track.copy(bpm = 120)
        playback.position = 1234
        loops.fire()
        loops.setRemember(true)
        loops.setRemember(true)
        assertEquals(listOf(RememberedLoop(1, "one", 1234, 2000, 4)), db.dao().rememberedLoops(1, "one"))
        assertTrue(loops.ui.value.remembered)
        assertTrue(db.dao().getSoundProfilesOnce().isEmpty())
        loops.setLength(8f)
        assertEquals(4000L, db.dao().rememberedLoops(1, "one").single().lengthMs)
        loops.setRemember(false)
        assertTrue(db.dao().rememberedLoops(1, "one").isEmpty())
        assertFalse(loops.ui.value.remembered)
    }
    @Test fun capIsVisibleAndRapidRememberTogglesKeepOneRow() = runBlocking {
        repeat(64) { db.dao().insertRememberedLoop(RememberedLoop(1, "one", it.toLong(), 2000, 4)) }
        playback.position = 999
        loops.fire()
        loops.setRemember(true)
        assertEquals("This song already has 64 loops", loops.ui.value.message)
        assertFalse(loops.ui.value.remembered)
        db.dao().deleteRememberedLoop(1, "one", 0)
        repeat(4) { loops.setRemember(true); loops.setRemember(false) }
        loops.setRemember(true)
        assertEquals(64, db.dao().countRememberedLoops(1, "one"))
        assertTrue(loops.ui.value.remembered)
    }
    @Test fun rememberedLoopsScheduledWithAutoApplyOffAndMergedWithRecipe() = runBlocking {
        db.dao().insertRememberedLoop(RememberedLoop(1, "one", 100, 500, 3))
        loops.onTrackChanged()
        assertEquals(listOf(Moment.Loop(100, lengthMs = 500, repeats = 3)), playback.scheduled)
        loops.setRecipeMoments("one", listOf(Moment.Loop(800, lengthMs = 1000, repeats = 4),
            Moment.Loop(100, lengthMs = 500, repeats = 3)))
        assertEquals(listOf(100L, 800L), playback.scheduled.map { it.atMs })
        loops.setRecipeMoments("other", listOf(Moment.Loop(999, lengthMs = 1000, repeats = 2)))
        assertEquals(listOf(100L, 800L), playback.scheduled.map { it.atMs })
    }

    @Test fun forgettingAndEditingRefreshesTheCurrentSongsSchedule() = runBlocking {
        db.dao().insertRememberedLoop(RememberedLoop(1, "one", 1000, 2000, 4))
        loops.onTrackChanged()
        playback.position = 1000
        loops.fire()
        loops.setLength(4f)
        assertEquals(4000L, playback.scheduled.single().lengthMs)
        loops.setRepeats(8)
        assertEquals(8, playback.scheduled.single().repeats)
        loops.setRemember(false)
        assertTrue(playback.scheduled.isEmpty())
    }

    @Test fun theSameTrackIdOnAnotherServerKeepsItsOwnLoops() = runBlocking {
        db.dao().insertRememberedLoop(RememberedLoop(2, "one", 300, 500, 3))
        loops.onTrackChanged()
        assertTrue("another server's song must not schedule here", playback.scheduled.isEmpty())
        playback.position = 1000
        loops.fire()
        loops.setRemember(true)
        assertEquals(listOf(1000L), db.dao().rememberedLoops(1, "one").map { it.atMs })
        assertEquals(listOf(1000L), playback.scheduled.map { it.atMs })
        loops.setRemember(false)
        assertTrue(db.dao().rememberedLoops(1, "one").isEmpty())
        assertEquals(listOf(RememberedLoop(2, "one", 300, 500, 3)), db.dao().rememberedLoops(2, "one"))
    }

    @Test fun rememberOffAlsoUnschedulesTheSameLoopFromTheAppliedProfile() = runBlocking {
        db.dao().insertRememberedLoop(RememberedLoop(1, "one", 1000, 2000, 4))
        loops.onTrackChanged()
        loops.setRecipeMoments("one", listOf(Moment.Loop(1000, lengthMs = 2000, repeats = 4),
            Moment.Loop(5000, lengthMs = 1000, repeats = 2)))
        playback.position = 1000
        loops.fire()
        loops.setRemember(false)
        assertEquals(listOf(5000L), playback.scheduled.map { it.atMs })
    }
}

internal class FakeLoopPlayback : LoopPlayback {
    override val loopState = MutableStateFlow<LoopState?>(null)
    var position = 0L
    var available = true
    var playing = true
    var fired: LoopState? = null
    var scheduled = emptyList<Moment.Loop>()
    override fun canLoop() = available
    override fun isPlaying() = playing
    override fun audiblePositionMs() = position
    override fun triggerLoop(startSongMs: Long, lengthMs: Long, repeats: Int): Boolean {
        fired = LoopState(startSongMs, lengthMs, repeats, 1)
        loopState.value = fired
        return true
    }
    /** Every start the bar asked for, in order. */
    val moves = mutableListOf<Long>()
    override fun loopAt(startSongMs: Long, lengthMs: Long, repeats: Int): Boolean {
        moves += startSongMs
        loopState.value = LoopState(startSongMs, lengthMs, repeats, 1)
        return true
    }
    override fun rearmLoop(lengthMs: Long, repeats: Int) {
        loopState.value = loopState.value?.copy(lengthMs = lengthMs, repeats = repeats)
    }
    override fun stopLoop() { loopState.value = null }
    override fun scheduleLoops(loops: List<Moment.Loop>) { scheduled = loops }
}
