package io.github.roggzuay.ondalune

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.backup.BackupData
import io.github.roggzuay.ondalune.data.backup.OndaluneBackup
import io.github.roggzuay.ondalune.data.backup.PortableEdit
import io.github.roggzuay.ondalune.data.backup.PortableLoop
import io.github.roggzuay.ondalune.data.backup.PortableProfile
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.model.PitchCorrectionMode
import io.github.roggzuay.ondalune.data.model.ReverbPreset
import io.github.roggzuay.ondalune.data.model.RememberedLoop
import io.github.roggzuay.ondalune.data.model.ReverbState
import io.github.roggzuay.ondalune.data.model.SoundProfileScope
import io.github.roggzuay.ondalune.data.model.SoundSnapshot
import io.github.roggzuay.ondalune.data.model.SpeedPitchState
import io.github.roggzuay.ondalune.data.model.SubsonicServerConfig
import io.github.roggzuay.ondalune.data.model.TrackOverride
import io.github.roggzuay.ondalune.data.model.snapshot
import io.github.roggzuay.ondalune.data.model.soundProfileOf
import io.github.roggzuay.ondalune.ui.viewmodel.BackupController
import kotlinx.coroutines.runBlocking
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
 * A backup holds how Ondalune is set up. It must carry the settings and the saved sounds across,
 * key them by the server's address rather than a row number, and never, ever carry a password.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupTest {
    @Test fun themesRoundTripAndOldFilesRemainCompatible() {
        val text = java.io.File("../themes/schema/fixtures/valid/full.json").readText()
        val backup = BackupData(createdAt = 1L, appVersion = "test", themes = listOf(text))
        assertEquals(listOf(text), OndaluneBackup.decode(OndaluneBackup.encode(backup))!!.themes)
        assertTrue(OndaluneBackup.decode("""{"format":"ondalune-backup","version":2}""")!!.themes.isEmpty())
    }
    @Test fun unreadableThemeIsCountedSeparatelyFromSounds() {
        val good = java.io.File("../themes/schema/fixtures/valid/minimal.json").readText()
        val newer = org.json.JSONObject(good).put("version", 99).toString()
        val json = org.json.JSONObject(OndaluneBackup.encode(BackupData(createdAt = 1L, appVersion = "test")))
            .put("themes", org.json.JSONArray(listOf(good, newer, 7)))
        val data = OndaluneBackup.decode(json.toString())!!
        assertEquals(listOf(good), data.themes)
        assertEquals(2, data.themesSkipped)
        assertTrue(data.summary().contains("1 theme")); assertTrue(data.summary().contains("2 themes skipped"))
        val result = io.github.roggzuay.ondalune.ui.viewmodel.RestoreResult(0,0,0,0,emptyList(), themesSkipped = 1)
        assertTrue(result.message().contains("1 theme skipped"))
    }

    @Test
    fun v2RoundTripKeepsPresetsAndRecipes() = runBlocking {
        val full = io.github.roggzuay.ondalune.data.recipe.RecipeCodec.decode(
            java.io.File("../presets/schema/fixtures/valid/full-every-effect.json").readText()
        ) as io.github.roggzuay.ondalune.data.recipe.RecipeResult.Ok
        val json = io.github.roggzuay.ondalune.data.recipe.RecipeCodec.encode(full.recipe)
        val preset = io.github.roggzuay.ondalune.data.recipe.SavedPreset(full.recipe.id, json, "FILE", updatedAt = 123)
        db.savedPresetDao().upsert(preset)
        val text = controller().let { it.encode(it.build()) }
        val root = org.json.JSONObject(text)
        assertEquals(2, root.getInt("version"))
        val data = controller().decode(text)!!
        assertEquals(listOf(preset), data.presets)
        db.savedPresetDao().delete(preset.id)
        controller().apply(data)
        assertEquals(listOf(preset), db.savedPresetDao().getAllOnce())
    }

    @Test
    fun v1FileStillRestoresAsARecipe() {
        val text = """{"format":"ondalune-backup","version":1,"soundProfiles":[{"server":"old","scope":"TRACK","scopeId":"song","speed":0.85,"eqBands":"0,0,0,0,0"}]}"""
        val profile = controller().decode(text)!!.soundProfiles.single().toProfile(7)
        assertEquals(.85f, profile.snapshot.speedPitch.speed)
        assertNull(profile.sound.sound.eq)
    }

    @Test fun liveRecipeIsIncludedInBackups() {
        assertTrue(OndaluneBackup.keeps("sound_live"))
    }

    @Test fun wholeNumbersComeBackAsTheTypeTheyAreReadWith() = runBlocking {
        prefs.edit().apply {
            OndaluneBackup.FloatSettings.forEach { putFloat(it, 1f) }
            OndaluneBackup.LongSettings.forEach { putLong(it, -1L) }
            putInt("eq_preset_index", 3)
        }.commit()
        val text = controller().let { it.encode(it.build()) }
        prefs.edit().clear().commit()
        controller().apply(controller().decode(text)!!)
        OndaluneBackup.FloatSettings.forEach { assertEquals(it, 1f, prefs.getFloat(it, 0f)) }
        OndaluneBackup.LongSettings.forEach { assertEquals(it, -1L, prefs.getLong(it, 0L)) }
        assertEquals(3, prefs.getInt("eq_preset_index", 0))
    }

    @Test fun numbersAnOlderRestoreSavedAsTheWrongTypeArePutRight() {
        prefs.edit().putInt("dsp_speed", 1).putInt("eq_bass", 0).putInt("filter_only_source", -1)
            .putFloat("eq_treble", 2.5f).putString("cfg_contrast", "odd").putInt("cfg_page", 4).commit()
        OndaluneBackup.repairNumbers(prefs)
        assertEquals(1f, prefs.getFloat("dsp_speed", 0f))
        assertEquals(0f, prefs.getFloat("eq_bass", 9f))
        assertEquals(-1L, prefs.getLong("filter_only_source", 0L))
        assertEquals(2.5f, prefs.getFloat("eq_treble", 0f))
        assertEquals("odd", prefs.getString("cfg_contrast", null))
        assertEquals(4, prefs.getInt("cfg_page", 0))
    }

    /** A new float or long setting has to be named in OndaluneBackup, or a restore breaks it. */
    @Test fun everyFloatAndLongSettingIsNamed() {
        val sources = java.io.File("src/main/java").walkTopDown().filter { it.extension == "kt" }.map { it.readText() }.toList()
        fun keys(call: String) = sources.flatMap { Regex("""\.$call\("([a-z_]+)"""").findAll(it).map { m -> m.groupValues[1] } }.filter(OndaluneBackup::keeps).toSet()
        assertEquals(OndaluneBackup.FloatSettings, keys("putFloat"))
        assertEquals(OndaluneBackup.LongSettings, keys("putLong"))
    }

    @Test fun restoringLegacySettingsDoesNotLeaveANewerLiveRecipeInForce() = runBlocking {
        prefs.edit().putString("dsp_recipe", "stale recipe").putString("sound_live", "stale live recipe").commit()
        controller().apply(BackupData(1, "old", settings = mapOf("dsp_speed" to .85f)))
        assertFalse(prefs.contains("dsp_recipe"))
        assertFalse(prefs.contains("sound_live"))
        assertEquals(.85f, prefs.getFloat("dsp_speed", 1f))
    }

    @Test
    fun v3IsRefused() {
        assertNull(controller().decode("""{"format":"ondalune-backup","version":3}"""))
    }

    @Test
    fun v2ProfileStoresARecipeObjectAndSkipsOnlyTheInvalidRecipes() = runBlocking {
        val id = addServer("Home", "https://music.example", "me")
        db.dao().upsertSoundProfile(soundProfileOf(id, SoundProfileScope.TRACK, "song", slowed, 1))
        db.dao().upsertSoundProfile(soundProfileOf(id, SoundProfileScope.TRACK, "fine", slowed, 2))
        db.dao().insertRememberedLoop(RememberedLoop(id, "song", 1_000, 1_000, 4))
        val preset = io.github.roggzuay.ondalune.data.recipe.SavedPreset("p1",
            io.github.roggzuay.ondalune.data.recipe.RecipeCodec.encode(io.github.roggzuay.ondalune.data.recipe.SoundRecipe("p1")), "MINE", updatedAt = 3)
        db.savedPresetDao().upsert(preset)
        prefs.edit().putString("cfg_crossfeed", "WIDE").commit()
        val text = controller().let { it.encode(it.build()) }
        val root = org.json.JSONObject(text)
        val profiles = root.getJSONArray("soundProfiles")
        val bad = (0 until profiles.length()).map { profiles.getJSONObject(it) }.first { it.getString("scopeId") == "song" }
        assertEquals("ondalune-preset", bad.getJSONObject("recipe").getString("format"))
        bad.getJSONObject("recipe").getJSONObject("sound").put("speed", 99)
        root.getJSONArray("presets").put(org.json.JSONObject().put("id", "p2").put("source", "MINE")
            .put("recipe", org.json.JSONObject().put("format", "ondalune-preset").put("version", 99)))
        // One bad saved sound and one bad preset no longer sink the settings, sounds and loops beside them.
        val data = controller().decode(root.toString())!!
        assertEquals(listOf("fine"), data.soundProfiles.map { it.scopeId })
        assertEquals(listOf(preset), data.presets)
        assertEquals(2, data.unreadable)
        assertEquals(1, data.rememberedLoops.size)
        assertEquals("WIDE", data.settings["cfg_crossfeed"])
        assertTrue(data.summary(), data.summary().contains("2 saved sounds skipped"))
        val result = controller().apply(data)
        assertTrue(result.message(), result.message().contains("2 saved sounds skipped"))
    }

    @Test
    fun aV1FileWithOneUnreadableRowStillRestoresTheRest() {
        val text = """{"format":"ondalune-backup","version":1,"settings":{"cfg_crossfeed":"WIDE"},"soundProfiles":[
            {"server":"old","scope":"TRACK","scopeId":"song","speed":0.85,"eqBands":"0,0,0,0,0"},
            {"server":"old","scope":"TRACK","scopeId":""},
            {"server":"old","scope":"TRACK","scopeId":"nan","eqBands":"NaN,0,0,0,0"}]}"""
        val data = controller().decode(text)!!
        assertEquals("WIDE", data.settings["cfg_crossfeed"])
        // The NaN band no longer reaches the encoder: that row reads, with the band at its default.
        assertEquals(listOf("song", "nan"), data.soundProfiles.map { it.scopeId })
        assertEquals(1, data.unreadable)
    }
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private lateinit var db: OndaluneDatabase
    private lateinit var prefs: android.content.SharedPreferences

    private val slowed = SoundSnapshot(
        speedPitch = SpeedPitchState(speed = 0.80f, pitchMode = PitchCorrectionMode.VARISPEED_NATURAL_LINKED),
        reverb = ReverbState.fromPreset(ReverbPreset.AMBIENT).copy(enabled = true).sanitized()
    )

    @Before
    fun open() {
        db = Room.inMemoryDatabaseBuilder(app, OndaluneDatabase::class.java).allowMainThreadQueries().build()
        prefs = app.getSharedPreferences("backup_test", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
    }

    @After
    fun close() = db.close()

    private fun controller(now: Long = 1_000L) =
        BackupController(prefs, db.dao(), appVersion = "2.1.0", presets = db.savedPresetDao(), now = { now })

    private suspend fun addServer(name: String, url: String, user: String): Long =
        db.dao().insertServer(
            SubsonicServerConfig(
                name = name,
                baseUrl = url,
                username = user,
                passwordOrToken = "hunter2",
                serverSoftware = "Navidrome"
            )
        )

    // ---- What is kept, and what is never kept ----

    @Test
    fun `settings worth carrying are kept`() {
        assertTrue(OndaluneBackup.keeps("cfg_crossfeed"))
        assertTrue(OndaluneBackup.keeps("eq_curves"))
        assertTrue(OndaluneBackup.keeps("dsp_speed"))
        assertTrue(OndaluneBackup.keeps("reverb_preset"))
        assertTrue(OndaluneBackup.keeps("repeat_mode"))
    }

    @Test
    fun `this phone's own business is left behind`() {
        assertFalse(OndaluneBackup.keeps("jellyfin_device_id"))
        assertFalse(OndaluneBackup.keeps("saved_queue_ids"))
        assertFalse(OndaluneBackup.keeps("last_played_track_id"))
        assertFalse(OndaluneBackup.keeps("onboarding_completed"))
        assertFalse(OndaluneBackup.keeps("whats_new_seen"))
        assertFalse(OndaluneBackup.keeps("hint_speed_hold_reset"))
        assertFalse(OndaluneBackup.keeps("cfg_initialized"))
    }

    @Test
    fun `no password ever reaches the file`() = runBlocking {
        addServer("Home", "https://music.example", "me")
        val text = controller().let { it.encode(it.build()) }
        assertFalse(text, text.contains("hunter2"))
        assertFalse(text, text.contains("passwordOrToken"))
    }

    @Test
    fun `the file never says where your music lives`() = runBlocking {
        val id = addServer("Home", "https://music.example/", "rogg")
        db.dao().upsertSoundProfile(soundProfileOf(id, SoundProfileScope.TRACK, "s1", slowed, 5L))
        db.dao().upsertOverride(TrackOverride(id, "s1", title = "Fixed"))
        val controller = controller()
        val text = controller.encode(controller.build())
        assertFalse(text, text.contains("music.example"))
        assertFalse(text, text.contains("rogg"))
        assertFalse(text, text.contains("hunter2"))
    }

    @Test
    fun `a server travels under a one-way name, the same on any phone`() = runBlocking {
        val id = addServer("Home", "https://music.example/", "me")
        db.dao().upsertSoundProfile(soundProfileOf(id, SoundProfileScope.TRACK, "s1", slowed, 5L))
        val key = controller().build().serverKeys.single()
        // A SHA-256 of the address and username: 64 hex characters, and neither of them readable.
        assertEquals(64, key.length)
        assertTrue(key, key.all { it.isDigit() || it in 'a'..'f' })
        assertFalse(key, key.contains("music.example"))
    }

    @Test
    fun `the same server on another phone works out the same name`() = runBlocking {
        val here = addServer("Home", "https://music.example/", "me")
        db.dao().upsertSoundProfile(soundProfileOf(here, SoundProfileScope.TRACK, "s1", slowed, 5L))
        val file = controller().build()

        // Another phone: the same server added under a different name, with a trailing slash gone.
        db.dao().deleteSoundProfilesForServer(here)
        db.dao().deleteServer(here)
        val there = addServer("My music", "https://music.example", "me")
        val result = controller().apply(file)
        assertEquals(1, result.soundProfiles)
        assertEquals(there, db.dao().getSoundProfilesOnce().single().serverId)
    }

    @Test
    fun `a file from an earlier preview, with the address in the clear, still restores`() = runBlocking {
        val id = addServer("Home", "https://music.example", "me")
        val data = BackupData(
            createdAt = 1L,
            appVersion = "2.1.0",
            soundProfiles = listOf(
                PortableProfile.of(
                    soundProfileOf(id, SoundProfileScope.TRACK, "s1", slowed, 5L),
                    "https://music.example|me"
                )
            )
        )
        assertEquals(1, controller().apply(data).soundProfiles)
    }

    // ---- The file itself ----

    @Test
    fun `a file written out reads straight back in`() = runBlocking {
        val id = addServer("Home", "https://music.example", "me")
        db.dao().upsertSoundProfile(soundProfileOf(id, SoundProfileScope.TRACK, "s1", slowed, 5L))
        db.dao().upsertOverride(TrackOverride(id, "s1", title = "Proper title", year = 1979))
        prefs.edit().putString("cfg_crossfeed", "NATURAL").putBoolean("cfg_keep_sound_history", false).commit()

        val controller = controller()
        val back = OndaluneBackup.decode(controller.encode(controller.build()))!!
        assertEquals("NATURAL", back.settings["cfg_crossfeed"])
        assertEquals(false, back.settings["cfg_keep_sound_history"])
        assertEquals(1, back.soundProfiles.size)
        assertEquals("s1", back.soundProfiles.first().scopeId)
        assertEquals("Proper title", back.trackEdits.first().title)
        assertEquals(1979, back.trackEdits.first().year)
    }

    @Test
    fun `a saved sound comes back exactly as it went in`() = runBlocking {
        val id = addServer("Home", "https://music.example", "me")
        db.dao().upsertSoundProfile(soundProfileOf(id, SoundProfileScope.TRACK, "s1", slowed, 5L))
        val controller = controller()
        val back = OndaluneBackup.decode(controller.encode(controller.build()))!!
        val restored = back.soundProfiles.first().toProfile(id).snapshot
        assertFalse(restored.differsFrom(slowed))
    }

    @Test
    fun `something that is not a backup is refused rather than half read`() {
        assertNull(OndaluneBackup.decode("{}"))
        assertNull(OndaluneBackup.decode("not json at all"))
        assertNull(OndaluneBackup.decode("""{"format":"someone-elses-backup","version":1}"""))
        assertNull(OndaluneBackup.decode("""{"format":"ondalune-backup","version":99}"""))
    }

    @Test
    fun `a file smuggling a password in its settings has it dropped on the way in`() {
        val text = """
            {"format":"ondalune-backup","version":1,"createdAt":1,"appVersion":"x",
             "settings":{"cfg_crossfeed":"WIDE","jellyfin_device_id":"abc","saved_queue_ids":"1,2"}}
        """.trimIndent()
        val back = OndaluneBackup.decode(text)!!
        assertEquals("WIDE", back.settings["cfg_crossfeed"])
        assertNull(back.settings["jellyfin_device_id"])
        assertNull(back.settings["saved_queue_ids"])
    }

    // ---- Putting one back ----

    @Test
    fun `a restore puts the settings and the saved sounds back`() = runBlocking {
        val id = addServer("Home", "https://music.example", "me")
        val data = BackupData(
            createdAt = 1L,
            appVersion = "2.1.0",
            settings = mapOf("cfg_crossfeed" to "WIDE"),
            soundProfiles = listOf(
                PortableProfile.of(
                    soundProfileOf(id, SoundProfileScope.TRACK, "s1", slowed, 5L),
                    "https://music.example|me"
                )
            ),
            trackEdits = listOf(PortableEdit("https://music.example|me", "s1", "Fixed", null, null, 1980))
        )
        val result = controller().apply(data)
        assertEquals(1, result.settings)
        assertEquals(1, result.soundProfiles)
        assertEquals(1, result.trackEdits)
        assertEquals(0, result.skipped)
        assertEquals("WIDE", prefs.getString("cfg_crossfeed", null))
        assertEquals("s1", db.dao().getSoundProfilesOnce().single().scopeId)
        assertEquals("Fixed", db.dao().getOverridesOnce().single().title)
    }

    @Test
    fun `a saved sound lands on the right server, whatever row number it has here`() = runBlocking {
        // The backup came from a phone where this server happened to be row 1; here it is row 2.
        addServer("Other", "https://other.example", "me")
        val home = addServer("Home", "https://music.example", "me")
        val data = BackupData(
            createdAt = 1L,
            appVersion = "2.1.0",
            soundProfiles = listOf(
                PortableProfile.of(
                    soundProfileOf(1L, SoundProfileScope.TRACK, "s1", slowed, 5L),
                    "https://music.example|me"
                )
            )
        )
        controller().apply(data)
        assertEquals(home, db.dao().getSoundProfilesOnce().single().serverId)
    }

    @Test
    fun `a sound for a server you haven't added here is left, and said so`() = runBlocking {
        addServer("Home", "https://music.example", "me")
        val data = BackupData(
            createdAt = 1L,
            appVersion = "2.1.0",
            soundProfiles = listOf(
                PortableProfile.of(
                    soundProfileOf(1L, SoundProfileScope.TRACK, "s1", slowed, 5L),
                    "https://somewhere.else|you"
                )
            )
        )
        val result = controller().apply(data)
        assertEquals(0, result.soundProfiles)
        assertEquals(1, result.skipped)
        assertTrue(result.message(), result.message().contains("haven't added"))
        assertTrue(db.dao().getSoundProfilesOnce().isEmpty())
    }

    @Test
    fun `a restore adds to what is here instead of wiping it`() = runBlocking {
        val id = addServer("Home", "https://music.example", "me")
        db.dao().upsertSoundProfile(soundProfileOf(id, SoundProfileScope.TRACK, "already-here", slowed, 1L))
        val data = BackupData(
            createdAt = 1L,
            appVersion = "2.1.0",
            soundProfiles = listOf(
                PortableProfile.of(
                    soundProfileOf(id, SoundProfileScope.TRACK, "from-the-file", slowed, 5L),
                    "https://music.example|me"
                )
            )
        )
        controller().apply(data)
        assertEquals(
            setOf("already-here", "from-the-file"),
            db.dao().getSoundProfilesOnce().map { it.scopeId }.toSet()
        )
    }

    @Test
    fun `an empty backup says there was nothing to put back`() = runBlocking {
        val result = controller().apply(BackupData(createdAt = 1L, appVersion = "2.1.0"))
        assertEquals("Nothing to put back", result.message())
    }

    @Test
    fun `the summary counts things in plain words`() {
        val one = BackupData(
            createdAt = 1L,
            appVersion = "x",
            soundProfiles = listOf(PortableProfile("k", "TRACK", "s1", io.github.roggzuay.ondalune.data.recipe.RecipeCodec.encode(io.github.roggzuay.ondalune.data.recipe.SoundRecipe("test")), null, 1L))
        )
        assertTrue(one.summary(), one.summary().contains("1 saved sound"))
    }

    @Test
    fun backupRoundTripKeepsRememberedLoops() = runBlocking {
        val dao = db.dao()
        val home = addServer("Home", "https://music.example", "me")
        val other = addServer("Other", "https://other.example", "me")
        val kept = listOf(
            RememberedLoop(home, "s1", 2_000, 1_500, 4),
            RememberedLoop(home, "s1", 9_000, 2_000, 16),
            RememberedLoop(home, "s2", 500, 1_000, 2),
            // The same song id on another server is another song, and stays on that server.
            RememberedLoop(other, "s1", 2_000, 1_000, 8)
        )
        kept.forEach { dao.insertRememberedLoop(it) }
        val text = controller().let { it.encode(it.build()) }
        val written = org.json.JSONObject(text).getJSONArray("rememberedLoops")
        assertEquals(4, written.length())
        // Each loop names its server the way profiles do: by the one-way key, never the address.
        val keys = org.json.JSONObject(text).getJSONArray("servers").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
        (0 until written.length()).forEach { assertTrue(written.getJSONObject(it).getString("server") in keys) }
        assertFalse(text.contains("music.example"))
        val data = controller().decode(text)!!
        assertEquals(4, data.rememberedLoops.size)
        assertTrue(data.summary(), data.summary().contains("4 remembered loops"))
        dao.allRememberedLoops().forEach { dao.deleteRememberedLoop(it.serverId, it.trackId, it.atMs) }
        val result = controller().apply(data)
        assertEquals(kept.toSet(), dao.allRememberedLoops().toSet())
        assertTrue(result.message(), result.message().contains("4 remembered loops"))
    }

    @Test
    fun aRememberedLoopLandsOnItsOwnServerWhateverRowNumberItHasHere() = runBlocking {
        // Written on a phone where Home was row 1; here Home is row 2 and row 1 is another server.
        val other = addServer("Other", "https://other.example", "me")
        val home = addServer("Home", "https://music.example", "me")
        val data = BackupData(
            createdAt = 1L, appVersion = "2.3.0",
            rememberedLoops = listOf(
                PortableLoop.of(RememberedLoop(1L, "s1", 2_000, 1_000, 4), "https://music.example|me"),
                PortableLoop.of(RememberedLoop(1L, "s1", 4_000, 1_000, 4), "https://gone.example|me")
            )
        )
        val result = controller().apply(data)
        assertEquals(listOf(RememberedLoop(home, "s1", 2_000, 1_000, 4)), db.dao().allRememberedLoops())
        assertTrue(db.dao().rememberedLoops(other, "s1").isEmpty())
        // A loop for a server that is not on this phone is left, and said so, like a profile.
        assertEquals(1, result.rememberedLoops)
        assertEquals(1, result.skipped)
        assertEquals(listOf("https://gone.example|me"), result.missingServers)
    }

    @Test
    fun olderBackupWithoutLoopsStillRestores() = runBlocking {
        val id = addServer("Home", "https://music.example", "me")
        db.dao().upsertSoundProfile(soundProfileOf(id, SoundProfileScope.TRACK, "song", slowed, 1))
        db.dao().insertRememberedLoop(RememberedLoop(id, "keep", 1_000, 1_000, 4))
        val root = org.json.JSONObject(controller().let { it.encode(it.build()) })
        root.remove("rememberedLoops")
        val data = controller().decode(root.toString())!!
        assertTrue(data.rememberedLoops.isEmpty())
        db.dao().deleteSoundProfile(id, SoundProfileScope.TRACK.name, "song")
        val result = controller().apply(data)
        assertEquals(1, result.soundProfiles)
        // A restore adds to what is here; it never wipes the loops already on the phone.
        assertEquals(1, db.dao().countRememberedLoops(id, "keep"))
        // Version 1 files never knew about loops either.
        assertTrue(controller().decode("""{"format":"ondalune-backup","version":1}""")!!.rememberedLoops.isEmpty())
    }

    @Test
    fun restoreSkipsMalformedLoopsAndKeepsTheCap() = runBlocking {
        val id = addServer("Home", "https://music.example", "me")
        val root = org.json.JSONObject(controller().let { it.encode(it.build()) })
        val server = root.getJSONArray("servers").getString(0)
        val arr = org.json.JSONArray()
        fun add(track: String?, at: Long, length: Long, repeats: Int, key: String = server) = arr.put(org.json.JSONObject().apply {
            put("server", key)
            if (track != null) put("trackId", track)
            put("atMs", at); put("lengthMs", length); put("repeats", repeats)
        })
        add("ok", 1_000, 1_000, 4)
        add(null, 1_000, 1_000, 4)
        add("bad-length", 1_000, 0, 4)
        add("bad-repeats", 1_000, 1_000, 0)
        add("bad-at", -1, 1_000, 4)
        for (i in 0 until 70) add("many", i * 1_000L, 1_000, 4)
        // The cap is per server and song: the same id under another server is counted apart.
        for (i in 0 until 3) add("many", i * 1_000L, 1_000, 4, key = "another-server")
        root.put("rememberedLoops", arr)
        val data = controller().decode(root.toString())!!
        assertEquals(setOf("ok", "many"), data.rememberedLoops.map { it.trackId }.toSet())
        assertEquals(1 + RememberedLoop.MaxPerTrack + 3, data.rememberedLoops.size)
        controller().apply(data)
        assertEquals(1, db.dao().countRememberedLoops(id, "ok"))
        assertEquals(RememberedLoop.MaxPerTrack, db.dao().countRememberedLoops(id, "many"))
    }
}
