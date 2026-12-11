package io.github.roggzuay.ondalune

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.RememberedLoop
import io.github.roggzuay.ondalune.data.model.SoundProfileScope
import io.github.roggzuay.ondalune.data.model.SoundSnapshot
import io.github.roggzuay.ondalune.data.model.SpeedPitchState
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.forgetRememberedLoop
import io.github.roggzuay.ondalune.data.model.rememberLoopWithinCap
import io.github.roggzuay.ondalune.data.model.withRememberedLoops
import io.github.roggzuay.ondalune.data.network.OpenSubsonicClient
import io.github.roggzuay.ondalune.data.recipe.Moment
import io.github.roggzuay.ondalune.data.recipe.RecipeCodec
import io.github.roggzuay.ondalune.data.recipe.RecipeResult
import io.github.roggzuay.ondalune.data.recipe.SoundRecipe
import io.github.roggzuay.ondalune.ui.viewmodel.SoundController
import io.github.roggzuay.ondalune.ui.viewmodel.SoundProfileController
import io.github.roggzuay.ondalune.widget.OndalunePlaybackRuntime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Remembered loops: a stretch of a song kept for that song, apart from its sound profile.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RememberedLoopTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var db: OndaluneDatabase
    private lateinit var sound: SoundController
    private val scope = TestScope(UnconfinedTestDispatcher())

    private val track = SubsonicTrack(
        id = "s1", serverId = 1L, title = "Tangerine", artist = "Artist", artistId = "ar1",
        album = "Album", albumId = "al1", durationSec = 200, bitRate = 320, suffix = "FLAC"
    )

    private val slowed = SoundSnapshot(speedPitch = SpeedPitchState(speed = 0.80f))

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(app, OndaluneDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val prefs = app.getSharedPreferences("remembered_loop_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        sound = SoundController(prefs, OndalunePlaybackRuntime.getOrCreateEngine(app, OpenSubsonicClient())) { }
    }

    @After
    fun close() = db.close()

    private fun controller() =
        SoundProfileController(db.dao(), sound, scope, { true }, presets = db.savedPresetDao()) { 10L }

    private fun loop(at: Long, length: Long = 2_000L, repeats: Int = 4, id: String = "s1", server: Long = 1L) =
        RememberedLoop(server, id, at, length, repeats)

    @Test
    fun rememberIsIdempotent() = runBlocking {
        val dao = db.dao()
        assertTrue(rememberLoopWithinCap(dao, loop(5_000)))
        assertTrue(rememberLoopWithinCap(dao, loop(5_000)))
        assertEquals(1, dao.countRememberedLoops(1L, "s1"))
        assertEquals(listOf(loop(5_000)), dao.rememberedLoops(1L, "s1"))
    }

    @Test
    fun rememberingTheSameStartReplacesItsLengthAndRepeats() = runBlocking {
        val dao = db.dao()
        rememberLoopWithinCap(dao, loop(5_000, length = 2_000, repeats = 4))
        rememberLoopWithinCap(dao, loop(5_000, length = 1_000, repeats = 8))
        assertEquals(listOf(loop(5_000, length = 1_000, repeats = 8)), dao.rememberedLoops(1L, "s1"))
    }

    @Test
    fun sixtyFifthLoopRefused() = runBlocking {
        val dao = db.dao()
        for (i in 0 until RememberedLoop.MaxPerTrack) assertTrue(rememberLoopWithinCap(dao, loop(i * 1_000L)))
        assertEquals(64, dao.countRememberedLoops(1L, "s1"))
        assertFalse(rememberLoopWithinCap(dao, loop(999_000L)))
        assertEquals(64, dao.countRememberedLoops(1L, "s1"))
        assertTrue(dao.rememberedLoops(1L, "s1").none { it.atMs == 999_000L })
        // Replacing one that is already there is still fine at the cap.
        assertTrue(rememberLoopWithinCap(dao, loop(3_000L, length = 500)))
        assertEquals(64, dao.countRememberedLoops(1L, "s1"))
        assertEquals(500L, dao.rememberedLoops(1L, "s1").first { it.atMs == 3_000L }.lengthMs)
        // Another song is not held back by this one being full.
        assertTrue(rememberLoopWithinCap(dao, loop(1_000L, id = "s2")))
    }

    @Test
    fun loopsAreKeptPerSongAndComeBackInTimeOrder() = runBlocking {
        val dao = db.dao()
        rememberLoopWithinCap(dao, loop(9_000))
        rememberLoopWithinCap(dao, loop(1_000))
        rememberLoopWithinCap(dao, loop(4_000, id = "s2"))
        assertEquals(listOf(1_000L, 9_000L), dao.rememberedLoops(1L, "s1").map { it.atMs })
        assertEquals(1, dao.countRememberedLoops(1L, "s2"))
        assertEquals(3, dao.allRememberedLoops().size)
        dao.deleteRememberedLoop(1L, "s1", 1_000)
        assertEquals(listOf(9_000L), dao.rememberedLoops(1L, "s1").map { it.atMs })
        dao.deleteRememberedLoop(1L, "s1", 123)
        assertEquals(1, dao.countRememberedLoops(1L, "s1"))
    }

    @Test
    fun theSameTrackIdOnAnotherServerIsAnotherSong() = runBlocking {
        val dao = db.dao()
        // Numeric ids repeat across servers: song "s1" on server 2 is not song "s1" on server 1.
        rememberLoopWithinCap(dao, loop(5_000, length = 2_000))
        rememberLoopWithinCap(dao, loop(5_000, length = 1_000, server = 2L))
        assertEquals(listOf(loop(5_000, length = 2_000)), dao.rememberedLoops(1L, "s1"))
        assertEquals(listOf(loop(5_000, length = 1_000, server = 2L)), dao.rememberedLoops(2L, "s1"))
        dao.deleteRememberedLoop(2L, "s1", 5_000)
        assertTrue(dao.rememberedLoops(2L, "s1").isEmpty())
        assertEquals(1, dao.countRememberedLoops(1L, "s1"))
    }

    @Test
    fun theCapIsPerServerAndSong() = runBlocking {
        val dao = db.dao()
        for (i in 0 until RememberedLoop.MaxPerTrack) assertTrue(rememberLoopWithinCap(dao, loop(i * 1_000L)))
        assertFalse(rememberLoopWithinCap(dao, loop(999_000L)))
        // The same song id on another server has its own 64.
        assertTrue(rememberLoopWithinCap(dao, loop(999_000L, server = 2L)))
        assertEquals(1, dao.countRememberedLoops(2L, "s1"))
        assertEquals(64, dao.countRememberedLoops(1L, "s1"))
    }

    @Test
    fun profileSaveCarriesOnlyItsOwnServersLoops() = runBlocking {
        val dao = db.dao()
        rememberLoopWithinCap(dao, loop(2_000))
        rememberLoopWithinCap(dao, loop(7_000, server = 2L))
        controller().save(track, SoundProfileScope.TRACK, slowed)
        val saved = dao.findSoundProfile(track.serverId, SoundProfileScope.TRACK.name, track.id)!!
        assertEquals(listOf<Moment>(Moment.Loop(atMs = 2_000, lengthMs = 2_000, repeats = 4)),
            (RecipeCodec.decode(saved.recipe) as RecipeResult.Ok).recipe.moments)
        val exported = controller().recipeWithRememberedLoops(track, SoundRecipe(id = "mine"))
        assertEquals(listOf(2_000L), exported.moments.map { it.atMs })
    }

    @Test
    fun forgettingALoopAlsoTakesItOutOfTheSongsOwnProfile() = runBlocking {
        val dao = db.dao()
        rememberLoopWithinCap(dao, loop(2_000))
        rememberLoopWithinCap(dao, loop(6_000))
        controller().save(track, SoundProfileScope.TRACK, slowed)
        val before = dao.findSoundProfile(track.serverId, SoundProfileScope.TRACK.name, track.id)!!
        forgetRememberedLoop(dao, track.serverId, track.id, 2_000)
        assertEquals(listOf(6_000L), dao.rememberedLoops(1L, "s1").map { it.atMs })
        val after = dao.findSoundProfile(track.serverId, SoundProfileScope.TRACK.name, track.id)!!
        val recipe = (RecipeCodec.decode(after.recipe) as RecipeResult.Ok).recipe
        assertEquals(listOf<Moment>(Moment.Loop(atMs = 6_000, lengthMs = 2_000, repeats = 4)), recipe.moments)
        // Only the loop went: the sound, the name and the date are as they were saved.
        assertEquals(.8f, recipe.sound.speed!!, 0.001f)
        assertEquals(before.copy(recipe = after.recipe), after)
        // A loop the profile does not hold leaves it untouched, as does another server's song.
        forgetRememberedLoop(dao, track.serverId, track.id, 9_999)
        forgetRememberedLoop(dao, 2L, track.id, 6_000)
        assertEquals(after, dao.findSoundProfile(track.serverId, SoundProfileScope.TRACK.name, track.id))
    }

    @Test
    fun profileSaveCarriesRememberedLoopsAsMoments() = runBlocking {
        val dao = db.dao()
        rememberLoopWithinCap(dao, loop(8_000, length = 1_500, repeats = 3))
        rememberLoopWithinCap(dao, loop(2_000, length = 2_000, repeats = 4))
        controller().save(track, SoundProfileScope.TRACK, slowed)
        val saved = dao.findSoundProfile(track.serverId, SoundProfileScope.TRACK.name, track.id)!!
        val recipe = (RecipeCodec.decode(saved.recipe) as RecipeResult.Ok).recipe
        assertEquals(.8f, recipe.sound.speed!!, 0.001f)
        assertEquals(
            listOf<Moment>(
                Moment.Loop(atMs = 2_000, lengthMs = 2_000, repeats = 4),
                Moment.Loop(atMs = 8_000, lengthMs = 1_500, repeats = 3)
            ),
            recipe.moments
        )
    }

    @Test
    fun albumProfileCarriesNoLoopsAndATrackWithNoneHasNoMoments() = runBlocking {
        val dao = db.dao()
        rememberLoopWithinCap(dao, loop(2_000))
        controller().save(track, SoundProfileScope.ALBUM, slowed)
        val album = dao.findSoundProfile(track.serverId, SoundProfileScope.ALBUM.name, track.albumId)!!
        assertTrue((RecipeCodec.decode(album.recipe) as RecipeResult.Ok).recipe.moments.isEmpty())
        val other = track.copy(id = "s9")
        controller().save(other, SoundProfileScope.TRACK, slowed)
        val saved = dao.findSoundProfile(other.serverId, SoundProfileScope.TRACK.name, other.id)!!
        assertTrue((RecipeCodec.decode(saved.recipe) as RecipeResult.Ok).recipe.moments.isEmpty())
    }

    @Test
    fun exportedRecipeAppendsLoopsAfterItsOwnMomentsWithinTheLimit() = runBlocking {
        val dao = db.dao()
        for (i in 0 until RememberedLoop.MaxPerTrack) rememberLoopWithinCap(dao, loop(i * 1_000L))
        val base = SoundRecipe(id = "mine", moments = List(10) { Moment.FadeIn(it * 100L, 50) })
        val out = controller().recipeWithRememberedLoops(track, base)
        assertEquals(RecipeCodec.MaxMoments, out.moments.size)
        assertEquals(base.moments, out.moments.take(10))
        assertTrue(out.moments.drop(10).all { it is Moment.Loop })
        assertTrue(RecipeCodec.decode(RecipeCodec.encode(out)) is RecipeResult.Ok)
        // A song with none leaves the recipe as it was.
        assertEquals(base, controller().recipeWithRememberedLoops(track.copy(id = "none"), base))
    }

    @Test
    fun loopsOutsideTheRecipeFormatAreLeftOutOfAnExport() {
        val out = SoundRecipe(id = "x").withRememberedLoops(
            listOf(loop(1_000, length = 5, repeats = 4), loop(2_000, repeats = 0), loop(3_000, repeats = 17), loop(4_000))
        )
        assertEquals(listOf<Moment>(Moment.Loop(atMs = 4_000, lengthMs = 2_000, repeats = 4)), out.moments)
    }

    @Test
    fun rememberNeverCreatesOrChangesSoundProfile() = runBlocking {
        val dao = db.dao()
        // No profile at all: remembering makes none.
        rememberLoopWithinCap(dao, loop(2_000))
        assertTrue(dao.getSoundProfilesOnce().isEmpty())
        assertNull(dao.findSoundProfile(track.serverId, SoundProfileScope.TRACK.name, track.id))
        // A profile that exists is left exactly as it was.
        controller().save(track, SoundProfileScope.TRACK, slowed)
        val before = dao.getSoundProfilesOnce()
        rememberLoopWithinCap(dao, loop(6_000))
        dao.deleteRememberedLoop(1L, "s1", 2_000)
        assertEquals(before, dao.getSoundProfilesOnce())
    }
}
