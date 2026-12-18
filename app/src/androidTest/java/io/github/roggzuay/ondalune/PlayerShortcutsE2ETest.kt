package io.github.roggzuay.ondalune

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.data.recipe.*
import io.github.roggzuay.ondalune.data.source.OpenedFile
import io.github.roggzuay.ondalune.ui.screens.OndaluneLaunchIntroTracker
import io.github.roggzuay.ondalune.ui.viewmodel.OndaluneViewModel
import io.github.roggzuay.ondalune.ui.viewmodel.PlayerLease
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sin

/** Real player gestures, PCM playback and persisted settings; no network service or decoder mocks. */
@RunWith(AndroidJUnit4::class)
class PlayerShortcutsE2ETest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun holdOpensEchoMenuPersistsAndHighlightedEchoResetsThenResetAllFlattens() = withPlayer { fixture ->
        val prefs = fixture.prefs
        val retainedKeys = listOf(
            "dsp_speed", "dsp_pitch_mode", "dsp_pitch_ratio", "reverb_enabled", "reverb_preset",
            "reverb_wet_dry", "reverb_room_size", "reverb_decay", "reverb_damping", "eq_curves"
        )
        val retained = retainedKeys.associateWith { prefs.all[it] }
        val initialSound = fixture.persisted()
        val initialPunch = fixture.persisted().punch
        holdPlay()
        compose.onNodeWithTag("shortcut_echo").assert(state("Off")).performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithTag("shortcut_menu_echo").assertExists()
        capture(fixture.context, "echo")
        compose.onNodeWithTag("now_playing_play_button").assertIsDisplayed()
        compose.onNodeWithTag("effect_echo_mix")
            .performSemanticsAction(SemanticsActions.SetProgress) { it(.7f) }
        compose.waitUntil(10_000) { fixture.persisted().echo?.mix == .7f }
        assertEquals(.7f, fixture.persisted("dsp_recipe").echo!!.mix, .001f)
        compose.onNodeWithTag("shortcut_done").performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithTag("shortcut_menu_echo").assertDoesNotExist()

        fixture.scenario.recreate()
        fixture.awaitFullPlayer()
        holdPlay()
        compose.onNodeWithTag("shortcut_echo").assert(state("On")).performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.waitUntil(10_000) { fixture.persisted().echo == null }
        compose.onNodeWithTag("shortcut_menu_echo").assertDoesNotExist()
        assertEquals(initialPunch, fixture.persisted().punch)
        assertNotNull(fixture.persisted().filter)

        holdPlay()
        compose.onNodeWithTag("shortcut_reset_all").performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.waitUntil(10_000) {
            val sound = fixture.persisted()
            sound.eq?.bandsDb?.all { it == 0f } == true && sound.punch == null && sound.filter == null
        }
        for (key in listOf("sound_live", "dsp_recipe")) {
            val sound = fixture.persisted(key)
            assertEquals(List(5) { 0f }, sound.eq!!.bandsDb)
            assertEquals(0f, sound.eq!!.bassDb, 0f)
            assertEquals(0f, sound.eq!!.trebleDb, 0f)
            assertNull(sound.filter)
            assertNull(sound.echo)
            assertNull(sound.movement)
            assertNull(sound.pan8d)
            assertNull(sound.width)
            assertNull(sound.warmth)
            assertNull(sound.lofi)
            assertNull(sound.punch)
            assertEquals(initialSound.speed, sound.speed)
            assertEquals(initialSound.pitch, sound.pitch)
            assertEquals(initialSound.reverb, sound.reverb)
        }
        assertEquals("FLAT_STUDIO", prefs.getString("eq_preset", null))
        assertTrue(prefs.getString("eq_bands", "")!!.split(',').all { it.toFloat() == 0f })
        assertEquals(0f, prefs.getFloat("eq_bass", -1f), 0f)
        assertEquals(0f, prefs.getFloat("eq_treble", -1f), 0f)
        assertEquals("OFF", prefs.getString("cfg_crossfeed", null))
        assertEquals("OFF", prefs.getString("cfg_vinyl", null))
        retained.forEach { (key, value) -> assertEquals("Reset all changed $key", value, prefs.all[key]) }
        assertNull(fixture.persisted().vinyl)
        holdPlay()
        capture(fixture.context, "ring")
        compose.onNodeWithTag("shortcut_all_sounds").performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithTag("effect_filter_card").assertIsDisplayed()
        compose.onNodeWithTag("close_sonic_lab_button").performClick()
    }

    @Test
    fun loopRunsFromShortcutAndRememberSurvivesRecreationWithoutCreatingSoundProfile() = withPlayer { fixture ->
        val dao = OndaluneDatabase.getInstance(fixture.context).dao()
        val engine = fixture.player.audioEngine
        holdPlay()
        compose.onNodeWithTag("shortcut_loop").assertIsEnabled().performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithTag("shortcut_menu_loop").assertExists()
        capture(fixture.context, "loop")
        compose.waitUntil(10_000) { engine.loopState.value != null }
        val loop = engine.loopState.value!!
        assertEquals(16, loop.repeats)
        compose.onNodeWithTag("loop_remember").assertIsOff().performClick()
        compose.waitUntil(10_000) { runBlocking { dao.countRememberedLoops(fixture.track.serverId, fixture.track.id) == 1 } }
        compose.waitUntil(10_000) { fixture.player.loops.ui.value.remembered == true }
        compose.mainClock.advanceTimeBy(2000)
        val remembered = dao.rememberedLoops(fixture.track.serverId, fixture.track.id).single()
        assertEquals(loop.startSongMs, remembered.atMs)
        assertEquals(loop.lengthMs, remembered.lengthMs)
        assertEquals(loop.repeats, remembered.repeats)
        compose.onNodeWithTag("loop_remember").assertIsOn().performClick()
        compose.waitUntil(10_000) { runBlocking { dao.countRememberedLoops(fixture.track.serverId, fixture.track.id) == 0 } }
        compose.waitUntil(10_000) { fixture.player.loops.ui.value.remembered == false }
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithTag("loop_remember").assertIsOff().performClick()
        compose.waitUntil(10_000) { runBlocking { dao.countRememberedLoops(fixture.track.serverId, fixture.track.id) == 1 } }
        compose.waitUntil(10_000) { fixture.player.loops.ui.value.remembered == true }
        compose.onNodeWithTag("shortcut_done").performClick()
        compose.mainClock.advanceTimeBy(2000)

        fixture.scenario.recreate()
        fixture.awaitFullPlayer()
        assertEquals(listOf(remembered), dao.rememberedLoops(fixture.track.serverId, fixture.track.id))
        // A remembered loop must not create a track profile that hides an album's sound.
        assertTrue(dao.getSoundProfilesOnce().none { it.serverId == fixture.track.serverId })
        holdPlay()
        compose.onNodeWithTag("shortcut_loop").assert(state("On")).performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.waitUntil(10_000) { engine.loopState.value == null }
        assertEquals(listOf(remembered), dao.rememberedLoops(fixture.track.serverId, fixture.track.id))

    }

    @Test
    fun draggingTheBarMovesTheLoopAndTheRememberedLoopFollows() = withPlayer { fixture ->
        val dao = OndaluneDatabase.getInstance(fixture.context).dao()
        val engine = fixture.player.audioEngine
        holdPlay()
        compose.onNodeWithTag("shortcut_loop").assertIsEnabled().performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.waitUntil(10_000) { engine.loopState.value != null }
        compose.onNodeWithTag("loop_remember").performClick()
        compose.waitUntil(10_000) { runBlocking { dao.countRememberedLoops(fixture.track.serverId, fixture.track.id) == 1 } }
        compose.waitUntil(10_000) { fixture.player.loops.ui.value.remembered == true }
        compose.mainClock.advanceTimeBy(2000)
        val before = engine.loopState.value!!

        // A finger on the bar, from the start of the song to about its middle.
        compose.onNodeWithTag("loop_part_bar").performTouchInput {
            down(androidx.compose.ui.geometry.Offset(width * .1f, centerY))
            repeat(8) { moveTo(androidx.compose.ui.geometry.Offset(width * (.1f + .05f * (it + 1)), centerY)) }
            up()
        }
        compose.waitUntil(10_000) { fixture.player.loops.ui.value.startMs in 60_000L..120_000L }
        val wanted = fixture.player.loops.ui.value.startMs
        compose.waitUntil(10_000) { engine.loopState.value?.startSongMs == wanted }
        assertEquals(before.lengthMs, engine.loopState.value!!.lengthMs)
        compose.waitUntil(10_000) { engine.audiblePositionMs() in wanted..(wanted + before.lengthMs) }
        compose.mainClock.advanceTimeBy(2000)
        capture(fixture.context, "loop-part")

        // One nudge later is a tenth of a second, and what is remembered is where it ended up.
        compose.onNodeWithTag("loop_later").performClick()
        compose.waitUntil(10_000) { engine.loopState.value?.startSongMs == wanted + 100 }
        compose.waitUntil(10_000) {
            runBlocking { dao.rememberedLoops(fixture.track.serverId, fixture.track.id) }.map { it.atMs } == listOf(wanted + 100)
        }
    }

    @Test
    fun playOnThenLoopHereLoopsWhereTheFingerLandsOverTheSongsWaveform() = withPlayer { fixture ->
        val engine = fixture.player.audioEngine
        holdPlay()
        compose.onNodeWithTag("shortcut_loop").assertIsEnabled().performClick()
        compose.waitUntil(10_000) { engine.loopState.value != null }
        assertNotNull("the song's file on the phone gives a waveform", fixture.player.currentSongWaveform())
        compose.mainClock.advanceTimeBy(2000)

        compose.onNodeWithTag("loop_play_on").performScrollTo().performClick()
        compose.waitUntil(10_000) { engine.loopState.value == null }
        // The song carries on from where it was, past the old loop.
        val from = engine.audiblePositionMs()
        Thread.sleep(1500)
        assertTrue(engine.audiblePositionMs() > from + 1000)
        val heard = engine.audiblePositionMs()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithTag("loop_here").performScrollTo().assertIsEnabled().performClick()
        compose.waitUntil(10_000) { engine.loopState.value != null }
        val start = engine.loopState.value!!.startSongMs
        assertTrue("the loop starts where the finger landed: $start, heard $heard", start in heard - 1000..heard + 1000)
        compose.waitUntil(10_000) { fixture.player.loops.ui.value.startMs == start }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithTag("loop_play_on").assertExists()
        capture(fixture.context, "loop-here")
    }

    @Test
    fun plainTapTogglesOnceLongHoldNeverTogglesAndPausedLoopIsDisabled() = withPlayer { fixture ->
        val engine = fixture.player.audioEngine
        assertTrue(engine.isPlaying.value)
        compose.onNodeWithTag("now_playing_play_button").performTouchInput { click() }
        compose.waitUntil(10_000) { !engine.isPlaying.value }
        holdPlay()
        assertFalse("A hold must not resume playback", engine.isPlaying.value)
        compose.onNodeWithTag("shortcut_loop").assertIsNotEnabled().performTouchInput { click() }
        compose.onNodeWithTag("shortcut_menu_loop").assertDoesNotExist()
        assertNull(engine.loopState.value)
        // The disabled choice is inert; dismiss using Reset all, which also keeps playback paused.
        compose.onNodeWithTag("shortcut_reset_all").performClick()
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithTag("now_playing_play_button").performTouchInput { click() }
        compose.waitUntil(10_000) { engine.isPlaying.value }
        holdPlay()
        assertTrue("A hold must not pause playback", engine.isPlaying.value)
        compose.onNodeWithTag("shortcut_ring").assertExists()
    }

    private fun capture(context: Context, name: String) {
        compose.mainClock.advanceTimeBy(2000)
        compose.waitForIdle()
        val bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(context.filesDir, "shortcuts-proof-$name.png").outputStream().use {
            check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
        }
        bitmap.recycle()
    }

    private fun state(value: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)

    private fun holdPlay() {
        compose.onNodeWithTag("now_playing_play_button").performTouchInput { longClick() }
        compose.mainClock.advanceTimeBy(2000)
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("shortcut_ring").fetchSemanticsNodes(false).isNotEmpty()
        }
    }

    private inner class Fixture(
        val context: Context,
        val prefs: SharedPreferences,
        val track: SubsonicTrack,
        val scenario: ActivityScenario<MainActivity>,
        val player: OndaluneViewModel
    ) {
        fun persisted(key: String = "sound_live"): RecipeSound =
            (RecipeCodec.decode(prefs.getString(key, "").orEmpty()) as RecipeResult.Ok).recipe.sound

        fun awaitFullPlayer() {
            compose.mainClock.advanceTimeBy(2000)
            compose.waitUntil(30_000) {
                compose.onAllNodesWithTag("now_playing_play_button").fetchSemanticsNodes(false).isNotEmpty() ||
                    compose.onAllNodesWithTag("floating_mini_player").fetchSemanticsNodes(false).isNotEmpty()
            }
            if (compose.onAllNodesWithTag("now_playing_play_button").fetchSemanticsNodes(false).isEmpty()) {
                compose.onNodeWithTag("floating_mini_player").performClick()
                compose.mainClock.advanceTimeBy(2000)
            }
            compose.onNodeWithTag("now_playing_play_button").assertIsDisplayed()
        }
    }

    private fun withPlayer(test: suspend (Fixture) -> Unit) = runBlocking<Unit> {
        // Playback continually retargets the playhead's spring. Drive transitions explicitly;
        // waiting for every animation to stop would wait for the song to end.
        compose.mainClock.autoAdvance = false
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            instrumentation.uiAutomation.grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val prefs = context.getSharedPreferences("ondalune_prefs", Context.MODE_PRIVATE)
        val previous = prefs.all.toMap()
        val dao = OndaluneDatabase.getInstance(context).dao()
        val previousServer = dao.getActiveServer()
        val wav = File(context.cacheDir, "player-shortcuts-e2e.wav")
        writeWav(wav)
        val server = SubsonicServerConfig(
            id = -995, name = "Player shortcuts E2E", baseUrl = "https://example.invalid", username = "", passwordOrToken = "",
            isDemoServer = true, isActive = true
        )
        val track = SubsonicTrack(
            id = OpenedFile.PREFIX + Uri.fromFile(wav), serverId = server.id,
            title = "Player shortcuts fixture", artist = "E2E", artistId = "shortcuts-e2e",
            album = "Player shortcuts fixture", albumId = "shortcuts-e2e", durationSec = 180,
            bitRate = 1536, suffix = "WAV", samplingRate = 48_000, bitDepth = 16, starred = true
        )
        var scenario: ActivityScenario<MainActivity>? = null
        var player: OndaluneViewModel? = null
        try {
            dao.insertServer(server)
            // With the clock stopped, scrolling to a song below the fold never ends, so it must be the only one.
            dao.deleteTracks(server.id, dao.getTrackIdsForServer(server.id))
            dao.insertTracks(listOf(track))
            dao.setActiveServer(server.id)
            val sound = RecipeSound(
                speed = 1.1f, pitch = RecipePitch(PitchCorrectionMode.INDEPENDENT_SEMITONES, 1.1f), eq = RecipeEq(listOf(2f, -1f, 3f, -2f, 1f), 3f, -2f),
                vinyl = VinylMode.LIGHT, reverb = ReverbState.fromPreset(ReverbPreset.SMALL_ROOM),
                filter = FilterSettings(FilterMode.LOW_PASS, 9_000f, .7f),
                movement = MovementSettings(MovementKind.CHORUS, .5f, .2f, .2f, .1f),
                pan8d = AutoPanSettings(6f, .2f), width = 1.2f, warmth = .1f,
                lofi = LofiSettings(12, 1, .1f), punch = .3f
            )
            val encoded = RecipeCodec.encode(SoundRecipe("shortcuts-e2e", sound = sound))
            prefs.edit().clear()
                .putBoolean("onboarding_completed", true).putString("whats_new_seen", guideVersion).putBoolean("intro_home_learns_seen", true)
                .putBoolean("intro_lyric_search_seen", true).putBoolean("hint_speed_hold_reset", true)
                .putBoolean("cfg_auto_sound_profiles", false).putBoolean("cfg_reduce_motion", true)
                .putBoolean("cfg_hide_mini_player_on_scroll", false)
                .putString("cfg_crossfeed", "GENTLE").putString("cfg_vinyl", "LIGHT")
                .putString("eq_preset", "FLAT_STUDIO").putString("eq_bands", "2.0,-1.0,3.0,-2.0,1.0")
                .putFloat("eq_bass", 3f).putFloat("eq_treble", -2f)
                .putString("eq_curves", "E2E curve:1.0,2.0,3.0,2.0,1.0")
                .putString("sound_live", encoded).putString("dsp_recipe", encoded)
                .putFloat("dsp_speed", 1.1f)
                .putString("dsp_pitch_mode", PitchCorrectionMode.INDEPENDENT_SEMITONES.name).putFloat("dsp_pitch_ratio", 1.1f)
                .putBoolean("reverb_enabled", sound.reverb!!.enabled).putString("reverb_preset", sound.reverb!!.preset.name)
                .putFloat("reverb_wet_dry", sound.reverb!!.wetDryMix).putFloat("reverb_room_size", sound.reverb!!.roomSize)
                .putFloat("reverb_decay", sound.reverb!!.decay).putFloat("reverb_damping", sound.reverb!!.damping)
                .putFloat("cfg_loop_seconds", 8f).putInt("cfg_loop_repeats", 16)
                .commit()
            OndaluneLaunchIntroTracker.markCompleted()
            val activeScenario = ActivityScenario.launch(MainActivity::class.java)
            scenario = activeScenario
            lateinit var activePlayer: OndaluneViewModel
            activeScenario.onActivity { activity ->
                activePlayer = ViewModelProvider(activity)[PlayerLease::class.java].player
            }
            player = activePlayer
            compose.mainClock.advanceTimeBy(2000)
            compose.waitUntil(30_000) {
                compose.onAllNodesWithTag("nav_tab_favourites").fetchSemanticsNodes(false).isNotEmpty()
            }
            compose.onNodeWithTag("nav_tab_favourites").performClick()
            compose.mainClock.advanceTimeBy(2000)
            compose.onNodeWithTag("favourites_screen_list").performScrollToNode(hasTestTag("track_row_${track.id}"))
            compose.onNodeWithTag("track_row_${track.id}").performClick()
            compose.waitUntil(30_000) { activePlayer.audioEngine.isPlaying.value && activePlayer.audioEngine.canLoop() }
            val fixture = Fixture(context, prefs, track, activeScenario, activePlayer)
            fixture.awaitFullPlayer()
            test(fixture)
        } finally {
            instrumentation.runOnMainSync { player?.audioEngine?.pausePlayback() }
            scenario?.close()
            dao.rememberedLoops(track.serverId, track.id).forEach { dao.deleteRememberedLoop(track.serverId, track.id, it.atMs) }
            dao.deletePlayHistoryForServer(server.id)
            dao.deleteSoundProfilesForServer(server.id)
            dao.deleteTracks(server.id, listOf(track.id))
            dao.updateServer(server.copy(isDemoServer = false, isActive = false))
            dao.deleteServer(server.id)
            previousServer?.let { dao.setActiveServer(it.id) }
            prefs.edit().clear().apply {
                previous.forEach { (key, value) ->
                    when (value) {
                        is Boolean -> putBoolean(key, value)
                        is Float -> putFloat(key, value)
                        is Int -> putInt(key, value)
                        is Long -> putLong(key, value)
                        is String -> putString(key, value)
                        is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
                    }
                }
            }.commit()
            wav.delete()
        }
    }

    /** A quiet, continuous stereo sine, long enough that every test controls when playback stops. */
    private fun writeWav(file: File) {
        val rate = 48_000
        val frames = rate * 180
        val bytes = frames * 4
        file.outputStream().buffered().use { output ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray()).putInt(36 + bytes).put("WAVEfmt ".toByteArray())
                .putInt(16).putShort(1).putShort(2).putInt(rate).putInt(rate * 4)
                .putShort(4).putShort(16).put("data".toByteArray()).putInt(bytes)
            output.write(header.array())
            val second = ByteBuffer.allocate(rate * 4).order(ByteOrder.LITTLE_ENDIAN)
            repeat(rate) { frame ->
                val sample = (sin(2.0 * Math.PI * 220 * frame / rate) * 1_000).toInt().toShort()
                second.putShort(sample).putShort(sample)
            }
            repeat(180) { output.write(second.array()) }
        }
    }
}
