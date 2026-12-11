package io.github.roggzuay.ondalune

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), OndaluneDatabase::class.java)

    @Test
    fun migrate11to12KeepsEveryProfileAndHistory() {
        helper.createDatabase("migration-recipes", 11).use { db ->
            val columns = "serverId, scope, scopeId, speed, pitchMode, independentPitchRatio, reverbEnabled, reverbPreset, wetDryMix, roomSize, decay, damping, eqPreset, eqBandsDb, name, updatedAt"
            val sound = "0.85, 'INDEPENDENT_SEMITONES', 0.9, 1, 'CUSTOM', 0.4, 0.52, 0.46, 0.5, 'FLAT_STUDIO'"
            for (i in 1..3) {
                val bands = if (i == 2) "3,0,-2,0,1" else "0,0,0,0,0"
                val settings = if (i == 2) sound else "${if (i == 1) 1.0 else .85}, 'TIME_STRETCH_PRESERVE_PITCH', 1.0, 0, 'OFF', 0.0, 0.52, 0.46, 0.5, 'FLAT_STUDIO'"
                db.execSQL("INSERT INTO sound_profiles ($columns) VALUES (7, 'TRACK', 's$i', $settings, '$bands', 'Saved $i', $i)")
            }
            // Dirty rows a long-lived install could hold: a NaN band, an unknown enum, a wrong band count.
            db.execSQL("INSERT INTO sound_profiles ($columns) VALUES (7, 'TRACK', 'x1', 0.9, 'NOT_A_MODE', 1.0, 0, 'NOT_A_PRESET', 0.0, 0.52, 0.46, 0.5, 'NOT_AN_EQ', 'NaN,0,0,0,0', 'Dirty 1', 11)")
            db.execSQL("INSERT INTO sound_profiles ($columns) VALUES (7, 'TRACK', 'x2', 1.0, 'TIME_STRETCH_PRESERVE_PITCH', 1.0, 0, 'OFF', 0.0, 0.52, 0.46, 0.5, 'FLAT_STUDIO', 'Infinity,-Infinity,1,2', 'Dirty 2', 12)")
            for (i in 1..2) db.execSQL("INSERT INTO play_history (id, serverId, trackId, playedAt, speed, pitchMode, independentPitchRatio, reverbEnabled, reverbPreset, wetDryMix, roomSize, decay, damping, eqPreset, eqBandsDb, hadProfile) VALUES ($i, 7, 's$i', $i, $sound, '0,0,0,0,0', 1)")
            db.execSQL("INSERT INTO subsonic_tracks (id, serverId, title, artist, artistId, album, albumId, durationSec, bitRate, suffix, bitDepth, samplingRate, starred, starredAtMs, trackNumber, year, genre, folderPath, coverArtUrl, artistImageUrl, artistBio, artStyleIndex, paletteSeedHex, accentHex, bpm, musicalKey, syncedLyricsRaw, playCount, userRating, channelCount, codec) VALUES ('s1', 7, 'Song', 'Artist', 'ar1', 'Album', 'al1', 200, 640, 'FLAC', 24, 96000, 1, 5, 1, 2020, 'Jazz', '/', '', '', '', 0, '#000000', '#FFFFFF', 0, '', '', 5, 4, 2, 'flac')")
        }
        helper.runMigrationsAndValidate("migration-recipes", 12, true, OndaluneDatabase.MIGRATION_11_12).use { db ->
            // The dirty rows convert rather than failing the migration (and so every start-up).
            db.query("SELECT scopeId, recipe, name, updatedAt FROM sound_profiles WHERE scopeId LIKE 'x%' ORDER BY scopeId").use { c ->
                assertEquals(2, c.count)
                while (c.moveToNext()) {
                    val result = io.github.roggzuay.ondalune.data.recipe.RecipeCodec.decode(c.getString(1))
                    org.junit.Assert.assertTrue(c.getString(0), result is io.github.roggzuay.ondalune.data.recipe.RecipeResult.Ok)
                    val recipe = (result as io.github.roggzuay.ondalune.data.recipe.RecipeResult.Ok).recipe
                    if (c.getString(0) == "x1") assertEquals(.9f, recipe.sound.speed!!)
                    assertEquals("Dirty ${c.position + 1}", c.getString(2))
                    assertEquals(11L + c.position, c.getLong(3))
                }
            }
            db.query("SELECT scopeId, recipe, name, updatedAt FROM sound_profiles WHERE scopeId LIKE 's%' ORDER BY scopeId").use { c ->
                assertEquals(3, c.count)
                while (c.moveToNext()) {
                    val result = io.github.roggzuay.ondalune.data.recipe.RecipeCodec.decode(c.getString(1))
                    org.junit.Assert.assertTrue(result is io.github.roggzuay.ondalune.data.recipe.RecipeResult.Ok)
                    val recipe = (result as io.github.roggzuay.ondalune.data.recipe.RecipeResult.Ok).recipe
                    assertEquals(if (c.getString(0) == "s1") 1f else .85f, recipe.sound.speed!!)
                    if (c.getString(0) == "s2") {
                        assertEquals(.4f, recipe.sound.reverb!!.wetDryMix)
                        assertEquals(3f, recipe.sound.eq!!.bandsDb[0])
                    } else {
                        org.junit.Assert.assertNull(recipe.sound.reverb)
                        org.junit.Assert.assertNull(recipe.sound.eq)
                    }
                    assertEquals("Saved ${c.position + 1}", c.getString(2))
                    assertEquals(c.position + 1L, c.getLong(3))
                }
            }
            db.query("SELECT id, recipe, hadProfile FROM play_history ORDER BY id").use { c ->
                assertEquals(2, c.count)
                while (c.moveToNext()) {
                    assertEquals(c.position + 1L, c.getLong(0))
                    org.junit.Assert.assertTrue(io.github.roggzuay.ondalune.data.recipe.RecipeCodec.decode(c.getString(1)) is io.github.roggzuay.ondalune.data.recipe.RecipeResult.Ok)
                    assertEquals(1, c.getInt(2))
                }
            }
            db.execSQL("INSERT INTO presets (id, recipe, source, updatedAt) VALUES ('p', '{}', 'MINE', 5)")
            db.query("SELECT title, musicBrainzId, playCount FROM subsonic_tracks").use { c ->
                org.junit.Assert.assertTrue(c.moveToFirst())
                assertEquals("Song", c.getString(0))
                org.junit.Assert.assertTrue(c.isNull(1))
                assertEquals(5, c.getInt(2))
            }
            db.execSQL("INSERT INTO play_history (serverId, trackId, playedAt, recipe, hadProfile) SELECT serverId, trackId, 3, recipe, hadProfile FROM play_history WHERE id = 1")
            db.query("SELECT MAX(id) FROM play_history").use { c ->
                c.moveToFirst()
                assertEquals(3L, c.getLong(0))
            }
        }
    }

    @Test
    fun migrate12To13KeepsProfilesAndCreatesTable() {
        val recipe = io.github.roggzuay.ondalune.data.recipe.RecipeCodec.encode(
            io.github.roggzuay.ondalune.data.recipe.SoundRecipe(id = "kept", sound = io.github.roggzuay.ondalune.data.recipe.RecipeSound(speed = .9f))
        )
        helper.createDatabase("migration-loops", 12).use { db ->
            db.execSQL("INSERT INTO sound_profiles (serverId, scope, scopeId, recipe, name, updatedAt) VALUES (7, 'TRACK', 's1', ?, 'Mine', 4)", arrayOf(recipe))
            db.execSQL("INSERT INTO play_history (serverId, trackId, playedAt, recipe, hadProfile) VALUES (7, 's1', 3, ?, 1)", arrayOf(recipe))
        }
        helper.runMigrationsAndValidate("migration-loops", 13, true, OndaluneDatabase.MIGRATION_12_13).use { db ->
            db.query("SELECT scopeId, recipe, name, updatedAt FROM sound_profiles").use { c ->
                assertEquals(1, c.count)
                c.moveToFirst()
                assertEquals("s1", c.getString(0))
                assertEquals(recipe, c.getString(1))
                assertEquals("Mine", c.getString(2))
                assertEquals(4L, c.getLong(3))
            }
            db.query("SELECT COUNT(*) FROM play_history").use { c ->
                c.moveToFirst()
                assertEquals(1, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM remembered_loop").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
            // The key is the server, the song and the start, so the same start twice is one row...
            db.execSQL("INSERT OR REPLACE INTO remembered_loop (serverId, trackId, atMs, lengthMs, repeats) VALUES (7, 's1', 5000, 2000, 4)")
            db.execSQL("INSERT OR REPLACE INTO remembered_loop (serverId, trackId, atMs, lengthMs, repeats) VALUES (7, 's1', 5000, 1000, 8)")
            db.query("SELECT lengthMs, repeats FROM remembered_loop").use { c ->
                assertEquals(1, c.count)
                c.moveToFirst()
                assertEquals(1000L, c.getLong(0))
                assertEquals(8, c.getInt(1))
            }
            // ...while the same song id on another server is another song.
            db.execSQL("INSERT OR REPLACE INTO remembered_loop (serverId, trackId, atMs, lengthMs, repeats) VALUES (8, 's1', 5000, 3000, 2)")
            db.query("SELECT serverId, lengthMs FROM remembered_loop ORDER BY serverId").use { c ->
                assertEquals(2, c.count)
                c.moveToFirst()
                assertEquals(7L, c.getLong(0))
                assertEquals(1000L, c.getLong(1))
                c.moveToNext()
                assertEquals(8L, c.getLong(0))
                assertEquals(3000L, c.getLong(1))
            }
        }
    }

    @Test
    fun `servers, songs and downloads survive 6 to 7 and every server stays a server`() {
        helper.createDatabase("migration-test", 6).use { db ->
            db.execSQL(
                "INSERT INTO subsonic_servers (id, name, baseUrl, username, passwordOrToken, useTokenAuth, transcodeFormat, " +
                    "maxBitRate, isDemoServer, isActive, serverSoftware, extensionsCsv, lastPingMs) " +
                    "VALUES (7, 'Home', 'https://music.example', 'me', 'secret', 1, 'RAW', 0, 0, 1, 'Navidrome', '', 0)"
            )
            db.execSQL(
                "INSERT INTO subsonic_tracks (id, serverId, title, artist, artistId, album, albumId, durationSec, bitRate, suffix, " +
                    "bitDepth, samplingRate, starred, trackNumber, year, genre, folderPath, coverArtUrl, artistImageUrl, artistBio, " +
                    "artStyleIndex, paletteSeedHex, accentHex, bpm, musicalKey, syncedLyricsRaw, playCount, userRating) " +
                    "VALUES ('s1', 7, 'Song', 'Artist', 'ar1', 'Album', 'al1', 200, 320, 'FLAC', 16, 44100, 1, 1, 2020, 'Jazz', '/', '', '', '', " +
                    "0, '#000000', '#FFFFFF', 0, '', '', 5, 4)"
            )
        }
        helper.runMigrationsAndValidate("migration-test", 7, true, OndaluneDatabase.MIGRATION_6_7).use { db ->
            db.query("SELECT name, sourceType, isActive FROM subsonic_servers WHERE id = 7").use { c ->
                c.moveToFirst()
                assertEquals("Home", c.getString(0))
                assertEquals("SUBSONIC", c.getString(1))
                assertEquals(1, c.getInt(2))
            }
            db.query("SELECT title, starred, playCount FROM subsonic_tracks WHERE id = 's1'").use { c ->
                c.moveToFirst()
                assertEquals("Song", c.getString(0))
                assertEquals(1, c.getInt(1))
                assertEquals(5, c.getInt(2))
            }
        }
    }

    @Test
    fun `7 to 8 keeps playlists, clears the made-up 118 BPM and adds folder tables`() {
        helper.createDatabase("migration-test-8", 7).use { db ->
            db.execSQL(
                "INSERT INTO subsonic_tracks (id, serverId, title, artist, artistId, album, albumId, durationSec, bitRate, suffix, " +
                    "bitDepth, samplingRate, starred, trackNumber, year, genre, folderPath, coverArtUrl, artistImageUrl, artistBio, " +
                    "artStyleIndex, paletteSeedHex, accentHex, bpm, musicalKey, syncedLyricsRaw, playCount, userRating) " +
                    "VALUES ('s1', 7, 'Song', 'Artist', 'ar1', 'Album', 'al1', 200, 320, 'FLAC', 16, 44100, 1, 1, 2020, 'Jazz', '/', '', '', '', " +
                    "0, '#000000', '#FFFFFF', 118, 'F Minor', '', 5, 4), " +
                    "('s2', 7, 'Fast', 'Artist', 'ar1', 'Album', 'al1', 200, 320, 'FLAC', 16, 44100, 0, 2, 2020, 'Jazz', '/', '', '', '', " +
                    "0, '#000000', '#FFFFFF', 128, 'A Major', '', 0, 4)"
            )
            db.execSQL(
                "INSERT INTO subsonic_playlists (id, serverId, name, comment, trackIdsCsv, paletteSeedHex, accentHex, updatedAtMs) " +
                    "VALUES ('pl_1', 7, 'Mine', '', 's1,s2', '#000000', '#FFFFFF', 1)"
            )
        }
        helper.runMigrationsAndValidate("migration-test-8", 8, true, OndaluneDatabase.MIGRATION_7_8).use { db ->
            db.query("SELECT id, bpm, musicalKey, starred, playCount FROM subsonic_tracks ORDER BY id").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(1))
                assertEquals("", c.getString(2))
                assertEquals(1, c.getInt(3))
                assertEquals(5, c.getInt(4))
                c.moveToNext()
                assertEquals("a real tempo stays", 128, c.getInt(1))
                assertEquals("A Major", c.getString(2))
            }
            db.query("SELECT name, trackIdsCsv, remoteId, readOnly FROM subsonic_playlists").use { c ->
                c.moveToFirst()
                assertEquals("Mine", c.getString(0))
                assertEquals("s1,s2", c.getString(1))
                assertEquals("", c.getString(2))
                assertEquals(0, c.getInt(3))
            }
            db.query("SELECT COUNT(*) FROM local_folders").use { c -> c.moveToFirst(); assertEquals(0, c.getInt(0)) }
        }
    }

    @Test
    fun `8 to 9 keeps songs and their hearts, with no star date yet`() {
        helper.createDatabase("migration-test-9", 8).use { db ->
            db.execSQL(
                "INSERT INTO subsonic_tracks (id, serverId, title, artist, artistId, album, albumId, durationSec, bitRate, suffix, " +
                    "bitDepth, samplingRate, starred, trackNumber, year, genre, folderPath, coverArtUrl, artistImageUrl, artistBio, " +
                    "artStyleIndex, paletteSeedHex, accentHex, bpm, musicalKey, syncedLyricsRaw, playCount, userRating) " +
                    "VALUES ('s1', 7, 'Song', 'Artist', 'ar1', 'Album', 'al1', 200, 320, 'FLAC', 16, 44100, 1, 1, 2020, 'Jazz', '/', '', '', '', " +
                    "0, '#000000', '#FFFFFF', 0, '', '', 5, 4)"
            )
        }
        helper.runMigrationsAndValidate("migration-test-9", 9, true, OndaluneDatabase.MIGRATION_8_9).use { db ->
            db.query("SELECT title, starred, starredAtMs FROM subsonic_tracks").use { c ->
                c.moveToFirst()
                assertEquals("Song", c.getString(0))
                assertEquals(1, c.getInt(1))
                assertEquals(0L, c.getLong(2))
            }
        }
    }

    @Test
    fun `9 to 10 keeps songs, with channels and codec not yet known`() {
        helper.createDatabase("migration-test-10", 9).use { db ->
            db.execSQL(
                "INSERT INTO subsonic_tracks (id, serverId, title, artist, artistId, album, albumId, durationSec, bitRate, suffix, " +
                    "bitDepth, samplingRate, starred, starredAtMs, trackNumber, year, genre, folderPath, coverArtUrl, artistImageUrl, artistBio, " +
                    "artStyleIndex, paletteSeedHex, accentHex, bpm, musicalKey, syncedLyricsRaw, playCount, userRating) " +
                    "VALUES ('s1', 7, 'Song', 'Artist', 'ar1', 'Album', 'al1', 200, 640, 'M4A', 0, 48000, 1, 5, 1, 2020, 'Jazz', '/', '', '', '', " +
                    "0, '#000000', '#FFFFFF', 0, '', '', 5, 4)"
            )
        }
        helper.runMigrationsAndValidate("migration-test-10", 10, true, OndaluneDatabase.MIGRATION_9_10).use { db ->
            db.query("SELECT title, suffix, channelCount, codec FROM subsonic_tracks").use { c ->
                c.moveToFirst()
                assertEquals("Song", c.getString(0))
                assertEquals("M4A", c.getString(1))
                assertEquals(0, c.getInt(2))
                assertEquals("", c.getString(3))
            }
        }
    }

    @Test
    fun `10 to 11 keeps songs and opens empty tables for saved sounds and plays`() {
        helper.createDatabase("migration-test-11", 10).use { db ->
            db.execSQL(
                "INSERT INTO subsonic_tracks (id, serverId, title, artist, artistId, album, albumId, durationSec, bitRate, suffix, " +
                    "bitDepth, samplingRate, starred, starredAtMs, trackNumber, year, genre, folderPath, coverArtUrl, artistImageUrl, artistBio, " +
                    "artStyleIndex, paletteSeedHex, accentHex, bpm, musicalKey, syncedLyricsRaw, playCount, userRating, channelCount, codec) " +
                    "VALUES ('s1', 7, 'Song', 'Artist', 'ar1', 'Album', 'al1', 200, 640, 'FLAC', 24, 96000, 1, 5, 1, 2020, 'Jazz', '/', '', '', '', " +
                    "0, '#000000', '#FFFFFF', 0, '', '', 5, 4, 2, 'flac')"
            )
        }
        helper.runMigrationsAndValidate("migration-test-11", 11, true, OndaluneDatabase.MIGRATION_10_11).use { db ->
            db.query("SELECT title FROM subsonic_tracks").use { c ->
                c.moveToFirst()
                assertEquals("Song", c.getString(0))
            }
            db.query("SELECT COUNT(*) FROM sound_profiles").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM play_history").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
            // A saved sound written straight into the new table reads back whole.
            db.execSQL(
                "INSERT INTO sound_profiles (serverId, scope, scopeId, speed, pitchMode, independentPitchRatio, " +
                    "reverbEnabled, reverbPreset, wetDryMix, roomSize, decay, damping, eqPreset, eqBandsDb, name, updatedAt) " +
                    "VALUES (7, 'TRACK', 's1', 0.8, 'VARISPEED_NATURAL_LINKED', 1.0, 1, 'AMBIENT', 0.6, 0.95, 0.92, 0.24, 'FLAT_STUDIO', '0,0,0,0,0', NULL, 99)"
            )
            db.query("SELECT scopeId, speed, reverbPreset FROM sound_profiles").use { c ->
                c.moveToFirst()
                assertEquals("s1", c.getString(0))
                assertEquals(0.8f, c.getFloat(1), 0.001f)
                assertEquals("AMBIENT", c.getString(2))
            }
        }
    }
}
