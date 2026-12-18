package io.github.roggzuay.ondalune

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.audio.*
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.data.recipe.*
import io.github.roggzuay.ondalune.ui.viewmodel.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LoopShortcutIntegrationTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
    private val db = Room.inMemoryDatabaseBuilder(app, OndaluneDatabase::class.java).allowMainThreadQueries()
        .setQueryExecutor { it.run() }.setTransactionExecutor { it.run() }.build()
    private val prefs = app.getSharedPreferences("loop_integration", Context.MODE_PRIVATE).also { it.edit().clear().commit() }
    private val track = SubsonicTrack("one", 1, "Song", "Artist", "a", "Album", "al", 100, 320, "FLAC")
    private val engine = OndaluneAudioEngine(app, OpenSubsonicClient(), scope)
    private val fake = FakeLoopPlayback()
    private val sound = SoundController(prefs, engine) { }
    private val profiles = SoundProfileController(db.dao(), sound, scope, presets = db.savedPresetDao())
    private val loops = LoopController(prefs, db.dao(), scope, fake, { track })

    @After fun close() { scope.cancel(); db.close(); engine.release() }

    @Test fun holdThenLoopTriggersEngineFromTouchDown() {
        engine.enterPcmPath(48_000)
        val output = object : LoopPlayback by fake {
            override val loopState = engine.loopState
            override fun canLoop() = engine.canLoop()
            override fun audiblePositionMs() = engine.audiblePositionMs()
            override fun triggerLoop(startSongMs: Long, lengthMs: Long, repeats: Int) = engine.triggerLoop(startSongMs, lengthMs, repeats)
        }
        val controller = LoopController(prefs, db.dao(), scope, output, { track })
        val down = engine.audiblePositionMs()
        controller.press(1000)
        assertTrue(controller.fire(1700))
        assertEquals(LoopState(down, 2000, 4, 1), engine.loopState.value)
        engine.seekTo(10_000)
        assertNull(engine.loopState.value)
    }

    @Test fun profileMomentsWaitForAcceptanceWhileRememberedLoopsAlwaysSchedule() = runBlocking {
        val recipe = SoundRecipe("profile", moments = listOf(Moment.Loop(4000, lengthMs = 1000, repeats = 3)))
        db.dao().insertRememberedLoop(RememberedLoop(track.serverId, track.id, 1000, 500, 2))
        db.dao().upsertSoundProfile(SoundProfile(1, SoundProfileScope.ALBUM.name, track.albumId, RecipeCodec.encode(recipe), null, 1))
        profiles.onRecipeApplied = loops::setRecipeMoments
        loops.onTrackChanged()
        profiles.onTrackStarted(track, autoApply = false)
        assertEquals(listOf(1000L), fake.scheduled.map { it.atMs })
        profiles.applyOffer()
        assertEquals(listOf(1000L, 4000L), fake.scheduled.map { it.atMs })
        assertEquals(1, db.dao().countRememberedLoops(track.serverId, track.id))
    }

    @Test fun autoAppliedProfileAndExplicitRecipeScheduleOnlyLoops() = runBlocking {
        val recipe = SoundRecipe("profile", moments = listOf(Moment.Loop(4000, lengthBeats = 4f, repeats = 3)))
        val tagged = track.copy(bpm = 120)
        val controller = LoopController(prefs, db.dao(), scope, fake, { tagged })
        profiles.onRecipeApplied = controller::setRecipeMoments
        db.dao().upsertSoundProfile(SoundProfile(1, SoundProfileScope.TRACK.name, track.id, RecipeCodec.encode(recipe), null, 1))
        controller.onTrackChanged()
        profiles.onTrackStarted(tagged, autoApply = true)
        assertEquals(listOf(Moment.Loop(4000, lengthMs = 2000, repeats = 3)), fake.scheduled)
        val explicit = recipe.copy(moments = listOf(Moment.Loop(8000, lengthMs = 500, repeats = 4)))
        profiles.playWith(track.id, explicit)
        profiles.onTrackStarted(tagged, autoApply = false)
        assertEquals(explicit.moments, fake.scheduled)
        assertTrue(db.dao().rememberedLoops(track.serverId, track.id).isEmpty())
    }

    @Test fun rememberOffStopsALoopTheSavedTrackProfileCarries() = runBlocking {
        profiles.onRecipeApplied = loops::setRecipeMoments
        loops.onTrackChanged()
        fake.position = 1000
        assertTrue(loops.fire())
        loops.setRemember(true)
        // Saving the song's sound copies its remembered loop into the profile.
        profiles.save(track, SoundProfileScope.TRACK, SoundSnapshot(speedPitch = SpeedPitchState(speed = .9f)))
        val saved = db.dao().findSoundProfile(track.serverId, SoundProfileScope.TRACK.name, track.id)!!
        assertEquals(listOf(1000L), (RecipeCodec.decode(saved.recipe) as RecipeResult.Ok).recipe.moments.map { it.atMs })
        loops.setRemember(false)
        // The next play, with the profile put straight on: nothing may bring the loop back.
        loops.onTrackChanged()
        profiles.onTrackStarted(track, autoApply = true)
        assertEquals(.9f, sound.speedPitchState.value.speed)
        assertEquals(emptyList<Moment.Loop>(), fake.scheduled)
        assertTrue(db.dao().rememberedLoops(track.serverId, track.id).isEmpty())
    }

    @Test fun replayingSameTrackDropsPreviousPendingProfileLookup() = runBlocking {
        val old = SoundRecipe("old", sound = RecipeSound(speed = .8f),
            moments = listOf(Moment.Loop(1000, lengthMs = 500, repeats = 2)))
        db.dao().upsertSoundProfile(SoundProfile(1, SoundProfileScope.TRACK.name, track.id, RecipeCodec.encode(old), null, 1))
        val gate = CompletableDeferred<Unit>()
        val delayed = object : io.github.roggzuay.ondalune.data.local.OndaluneDao by db.dao() {
            override suspend fun findSoundProfile(serverId: Long, scope: String, scopeId: String): SoundProfile? {
                gate.await()
                return db.dao().findSoundProfile(serverId, scope, scopeId)
            }
        }
        val controller = SoundProfileController(delayed, sound, scope, presets = db.savedPresetDao())
        controller.onRecipeApplied = loops::setRecipeMoments
        loops.onTrackChanged()
        controller.onTrackStarted(track, autoApply = true)
        val chosen = SoundRecipe("new", sound = RecipeSound(speed = 1.2f),
            moments = listOf(Moment.Loop(5000, lengthMs = 1000, repeats = 4)))
        controller.playWith(track.id, chosen)
        controller.onTrackStarted(track, autoApply = true)
        gate.complete(Unit)
        assertEquals(1.2f, sound.speedPitchState.value.speed)
        assertEquals(chosen.moments, fake.scheduled)
    }

    @Test fun forgottenLoopDoesNotReplayAfterSeekingBackThroughRealPcmEngine() = runBlocking {
        val rate = 48_000
        val session = engine.enterPcmPath(rate)
        val output = object : LoopPlayback by fake {
            override val loopState = engine.loopState
            override fun canLoop() = engine.canLoop()
            override fun stopLoop() = engine.stopLoop()
            override fun scheduleLoops(loops: List<Moment.Loop>) = engine.scheduleLoops(loops)
        }
        val controller = LoopController(prefs, db.dao(), scope, output, { track })
        val source = object : PcmSource {
            override val sampleRate = rate
            override val durationFrames = rate * 100L
            override var positionFrames = 0L
            override fun read(dst: FloatArray, offset: Int, frames: Int): Int {
                java.util.Arrays.fill(dst, offset * 2, (offset + frames) * 2, .01f)
                positionFrames += frames
                return frames
            }
            override fun seekTo(ms: Long) { positionFrames = ms * rate / 1000 }
            override fun release() {}
        }
        val mixer = TransitionMixer(QueuedSource(track, source, 100_000L))
        val buffer = FloatArray(2048)
        val result = TransitionMixer.Result()
        db.dao().insertRememberedLoop(RememberedLoop(track.serverId, track.id, 1000, 500, 4))
        controller.onTrackChanged()
        repeat(55) { engine.renderPcmChunk(mixer, buffer, 1024, result, rate, session) }
        assertNotNull(engine.loopState.value)
        controller.setRemember(false)
        assertTrue(db.dao().rememberedLoops(track.serverId, track.id).isEmpty())
        engine.seekTo(0)
        engine.applyPendingSeek(mixer, rate, session)
        repeat(100) {
            engine.renderPcmChunk(mixer, buffer, 1024, result, rate, session)
            assertNull("Forgotten loop fired again after seek", engine.loopState.value)
        }
    }

    @Test fun movingTheLoopPlaysTheNewPartThroughRealPcmEngine() = runBlocking {
        val rate = 48_000
        val session = engine.enterPcmPath(rate)
        val output = object : LoopPlayback by fake {
            override val loopState = engine.loopState
            override fun canLoop() = engine.canLoop()
            override fun stopLoop() = engine.stopLoop()
            override fun loopAt(startSongMs: Long, lengthMs: Long, repeats: Int) = engine.loopAt(startSongMs, lengthMs, repeats)
            override fun scheduleLoops(loops: List<Moment.Loop>) = engine.scheduleLoops(loops)
        }
        val controller = LoopController(prefs, db.dao(), scope, output, { track })
        // Each sample says which second of the song it came from.
        val source = object : PcmSource {
            override val sampleRate = rate
            override val durationFrames = rate * 100L
            override var positionFrames = 0L
            override fun read(dst: FloatArray, offset: Int, frames: Int): Int {
                for (i in 0 until frames) {
                    val value = ((positionFrames + i) / rate) / 200f
                    dst[(offset + i) * 2] = value; dst[(offset + i) * 2 + 1] = value
                }
                positionFrames += frames
                return frames
            }
            override fun seekTo(ms: Long) { positionFrames = ms * rate / 1000 }
            override fun release() {}
        }
        val mixer = TransitionMixer(QueuedSource(track, source, 100_000L))
        val buffer = FloatArray(2048)
        val result = TransitionMixer.Result()
        repeat(20) { engine.renderPcmChunk(mixer, buffer, 1024, result, rate, session) }
        // Far ahead of anything played yet, where the plain button could never reach.
        controller.moveTo(30_000)
        engine.applyPendingSeek(mixer, rate, session)
        val length = controller.ui.value.lengthMs
        val heard = mutableSetOf<Int>()
        repeat((length * 3 * rate / 1000 / 1024).toInt()) {
            engine.renderPcmChunk(mixer, buffer, 1024, result, rate, session)
            heard += Math.round(buffer[1024] * 200f)
        }
        assertEquals(30_000L, engine.loopState.value?.startSongMs)
        assertEquals(length, engine.loopState.value?.lengthMs)
        assertTrue("heard seconds $heard", heard.all { it in 30..(30 + (length / 1000).toInt()) })
    }

    @Test fun playOnThenLoopHereLoopsWhatWasJustHeardThroughRealPcmEngine() = runBlocking {
        val rate = 48_000
        val session = engine.enterPcmPath(rate)
        // Each sample says which second of the song it came from.
        val source = object : PcmSource {
            override val sampleRate = rate
            override val durationFrames = rate * 100L
            override var positionFrames = 0L
            override fun read(dst: FloatArray, offset: Int, frames: Int): Int {
                for (i in 0 until frames) {
                    val value = ((positionFrames + i) / rate) / 200f
                    dst[(offset + i) * 2] = value; dst[(offset + i) * 2 + 1] = value
                }
                positionFrames += frames
                return frames
            }
            override fun seekTo(ms: Long) { positionFrames = ms * rate / 1000 }
            override fun release() {}
        }
        val mixer = TransitionMixer(QueuedSource(track, source, 100_000L))
        val output = object : LoopPlayback by fake {
            override val loopState = engine.loopState
            override fun canLoop() = engine.canLoop()
            // No speaker here: what is heard is what the mixer has played.
            override fun audiblePositionMs() = source.positionFrames * 1000 / rate
            override fun triggerLoop(startSongMs: Long, lengthMs: Long, repeats: Int) = engine.triggerLoop(startSongMs, lengthMs, repeats)
            override fun stopLoop() = engine.stopLoop()
            override fun scheduleLoops(loops: List<Moment.Loop>) = engine.scheduleLoops(loops)
        }
        val controller = LoopController(prefs, db.dao(), scope, output, { track })
        val buffer = FloatArray(2048)
        val result = TransitionMixer.Result()
        repeat(20) { engine.renderPcmChunk(mixer, buffer, 1024, result, rate, session) }
        assertTrue(controller.fire())
        controller.stop()
        // The song plays on past the old loop, into its sixth second.
        repeat(5 * rate / 1024) { engine.renderPcmChunk(mixer, buffer, 1024, result, rate, session) }
        val heardNow = output.audiblePositionMs()
        assertTrue(controller.loopHere())
        val start = engine.loopState.value!!.startSongMs
        assertEquals(heardNow - LoopController.ReactionMs, start)
        val length = controller.ui.value.lengthMs
        val heard = mutableSetOf<Int>()
        repeat((length * 2 * rate / 1000 / 1024).toInt()) {
            engine.renderPcmChunk(mixer, buffer, 1024, result, rate, session)
            heard += Math.round(buffer[1024] * 200f)
        }
        val first = (start / 1000).toInt()
        assertTrue("heard seconds $heard from a loop at $start", heard.all { it in first..first + (length / 1000).toInt() })
    }
}
