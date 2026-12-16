package io.github.roggzuay.ondalune.data.backup

import io.github.roggzuay.ondalune.data.model.RememberedLoop
import io.github.roggzuay.ondalune.data.model.SoundProfile
import io.github.roggzuay.ondalune.data.model.StoredSound
import io.github.roggzuay.ondalune.data.model.TrackOverride
import io.github.roggzuay.ondalune.data.recipe.RecipeCodec
import io.github.roggzuay.ondalune.data.recipe.RecipeResult
import io.github.roggzuay.ondalune.data.recipe.SavedPreset
import io.github.roggzuay.ondalune.data.recipe.legacyRecipeId
import io.github.roggzuay.ondalune.data.recipe.toRecipe
import io.github.roggzuay.ondalune.data.look.LookCodec
import io.github.roggzuay.ondalune.data.look.LookResult
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * Backup and restore: one readable file holding how you have Ondalune set up.
 *
 * What goes in: every setting, your equalizer curves, the sounds you have saved for songs and
 * albums, and the song details you have corrected.
 *
 * What never goes in: your passwords, your usernames, or your servers' addresses. A backup file
 * is an ordinary file that gets copied into cloud drives, and a file naming the machine your
 * music lives on is both identifying and a map for anyone who finds it.
 *
 * Everything that belongs to a server therefore travels under a one-way name worked out from that
 * server's address and username rather than the row number it happens to have on this phone. Two
 * phones with the same server work the same name out independently, so a restore lands on the
 * right songs without the file ever saying where they are.
 *
 * That name cannot be salted, since nobody is there to share a salt with, so it can be guessed
 * at by anyone holding the file who already suspects an address. It is deliberately slow to
 * compute for that reason. PRIVACY.md says so plainly rather than implying more than it is.
 */
object OndaluneBackup {
    const val Format = "ondalune-backup"
    const val Version = 2

    /**
     * Settings worth carrying to another phone. Anything outside these prefixes stays behind:
     * the queue, what was playing, which notes have been seen, and this phone's own identity.
     */
    private val KeptPrefixes = listOf("cfg_", "eq_", "dsp_", "reverb_", "filter_")
    private val KeptKeys = setOf("repeat_mode", "shuffle_mode", "sound_live")

    /** Settings that describe this phone or this moment, never another one. */
    private val NeverKept = setOf("cfg_initialized")

    /**
     * Settings read back as a Float or a Long. JSON has one kind of number, so 1.0 comes out of a
     * file as the Int 1, and reading that with getFloat throws: the type has to come from the name.
     */
    val FloatSettings = setOf(
        "cfg_contrast", "cfg_loop_beats", "cfg_loop_seconds", "dsp_pitch_ratio", "dsp_speed", "eq_bass", "eq_treble",
        "reverb_damping", "reverb_decay", "reverb_room_size", "reverb_wet_dry"
    )
    val LongSettings = setOf("filter_only_source")

    /** [value] as the type [key] is read with. */
    fun typed(key: String, value: Any): Any = when {
        value is Number && key in FloatSettings -> value.toFloat()
        value is Number && key in LongSettings -> value.toLong()
        else -> value
    }

    /** Puts right the numbers a restore before 2.5 saved as the wrong type, which closed the app at every start. */
    fun repairNumbers(prefs: SharedPreferences) {
        val all = prefs.all
        val wrong = (FloatSettings + LongSettings).mapNotNull { key ->
            val value = all[key] ?: return@mapNotNull null
            typed(key, value).takeIf { it.javaClass != value.javaClass }?.let { key to it }
        }
        if (wrong.isEmpty()) return
        prefs.edit().apply {
            wrong.forEach { (key, value) -> if (value is Float) putFloat(key, value) else putLong(key, value as Long) }
        }.apply()
    }

    fun keeps(key: String): Boolean =
        key !in NeverKept && (key in KeptKeys || KeptPrefixes.any { key.startsWith(it) })

    /** Picks the settings worth keeping out of everything SharedPreferences holds. */
    fun settingsFrom(all: Map<String, *>): Map<String, Any> =
        all.asSequence()
            .filter { keeps(it.key) }
            .mapNotNull { (key, value) ->
                when (value) {
                    is String, is Boolean, is Int, is Long, is Float -> key to value
                    else -> null
                }
            }
            .toMap()

    fun encode(backup: BackupData): String {
        val root = JSONObject()
        root.put("format", Format)
        root.put("version", Version)
        root.put("createdAt", backup.createdAt)
        root.put("appVersion", backup.appVersion)

        val settings = JSONObject()
        backup.settings.forEach { (key, value) -> settings.put(key, value) }
        root.put("settings", settings)

        root.put(
            "soundProfiles",
            JSONArray().apply {
                backup.soundProfiles.forEach { put(it.toJson()) }
            }
        )
        root.put(
            "trackEdits",
            JSONArray().apply {
                backup.trackEdits.forEach { put(it.toJson()) }
            }
        )
        root.put("presets", JSONArray().apply {
            backup.presets.forEach { preset ->
                put(JSONObject().apply {
                    put("id", preset.id)
                    put("recipe", JSONObject(preset.recipe))
                    put("source", preset.source)
                    put("galleryPath", preset.galleryPath)
                    put("galleryUser", preset.galleryUser)
                    put("updatedAt", preset.updatedAt)
                })
            }
        })
        root.put("rememberedLoops", JSONArray().apply {
            backup.rememberedLoops.forEach { put(it.toJson()) }
        })
        root.put("themes", JSONArray(backup.themes))
        root.put("servers", JSONArray().apply { backup.serverKeys.forEach { put(it) } })
        return root.toString(2)
    }

    /** Reads a backup file. Null when it is not one of ours, or is from a version we can't read. */
    fun decode(text: String): BackupData? {
        val root = runCatching { JSONObject(text) }.getOrNull() ?: return null
        if (root.optString("format") != Format) return null
        if (root.optInt("version", 0) !in 1..Version) return null

        val settings = mutableMapOf<String, Any>()
        root.optJSONObject("settings")?.let { obj ->
            obj.keys().forEach { key ->
                if (!keeps(key)) return@forEach
                when (val value = obj.opt(key)) {
                    is String, is Boolean, is Int, is Long, is Double -> settings[key] = value
                }
            }
        }

        val version = root.getInt("version")
        // One saved sound or preset the strict recipe reader refuses is left out and counted, not
        // allowed to sink the settings, servers, edits and loops in the same file.
        val profileRows = root.optJSONArray("soundProfiles").objects()
        val profiles = profileRows.mapNotNull { json -> runCatching { PortableProfile.from(json, version) }.getOrNull() }
        val presetRows = root.optJSONArray("presets").objects()
        val presets = presetRows.mapNotNull { json -> runCatching { presetFrom(json) }.getOrNull() }
        val unreadable = (profileRows.size - profiles.size) + (presetRows.size - presets.size)
        val themeRows = root.optJSONArray("themes")
        val themes = mutableListOf<String>()
        var themesSkipped = 0
        if (themeRows != null) for (i in 0 until themeRows.length()) {
            val raw = themeRows.opt(i)
            if (raw is String && LookCodec.decode(raw) is LookResult.Ok) themes += raw else themesSkipped++
        }
        return BackupData(
            themes = themes,
            themesSkipped = themesSkipped,
            createdAt = root.optLong("createdAt"),
            appVersion = root.optString("appVersion"),
            settings = settings,
            soundProfiles = profiles,
            presets = presets,
            trackEdits = root.optJSONArray("trackEdits").objects().mapNotNull { PortableEdit.from(it) },
            // Added without a version bump: files from before it simply have none.
            rememberedLoops = rememberedLoopsFrom(root.optJSONArray("rememberedLoops")),
            serverKeys = root.optJSONArray("servers").strings(),
            unreadable = unreadable
        )
    }

    /** A preset row, or null when its recipe does not read or does not match its own id. */
    private fun presetFrom(json: JSONObject): SavedPreset? {
        val recipe = json.optJSONObject("recipe")?.toString() ?: return null
        val decoded = (RecipeCodec.decode(recipe) as? RecipeResult.Ok)?.recipe ?: return null
        if (json.optString("id") != decoded.id || json.optString("source") !in setOf("MINE", "GALLERY", "FILE")) return null
        return SavedPreset(decoded.id, recipe, json.getString("source"),
            json.optString("galleryPath").takeIf { it.isNotBlank() && it != "null" },
            json.optString("galleryUser").takeIf { it.isNotBlank() && it != "null" }, json.optLong("updatedAt"))
    }

    /** Loops a song can hold; a row that is not one, or past the song's limit, is dropped. */
    private fun rememberedLoopsFrom(array: JSONArray?): List<PortableLoop> {
        val perTrack = HashMap<Pair<String, String>, Int>()
        return array.objects().mapNotNull { json ->
            val loop = PortableLoop.from(json) ?: return@mapNotNull null
            val seen = perTrack.merge(loop.serverKey to loop.trackId, 1, Int::plus)!!
            loop.takeIf { seen <= RememberedLoop.MaxPerTrack }
        }
    }

    private fun JSONArray?.objects(): List<JSONObject> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optJSONObject(it) }
    }

    private fun JSONArray?.strings(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotEmpty() } }
    }
}

/** One backup file, read or about to be written. */
data class BackupData(
    val createdAt: Long,
    val appVersion: String,
    val settings: Map<String, Any> = emptyMap(),
    val soundProfiles: List<PortableProfile> = emptyList(),
    val trackEdits: List<PortableEdit> = emptyList(),
    /** The servers these profiles and edits came from, by address, so a restore can say so. */
    val serverKeys: List<String> = emptyList(),
    val presets: List<SavedPreset> = emptyList(),
    /** Loops kept for a song, by server and track id. Absent in files written before they existed. */
    val rememberedLoops: List<PortableLoop> = emptyList(),
    /** Saved sounds and presets in the file that could not be read, so were left out. */
    val unreadable: Int = 0,
    val themes: List<String> = emptyList(),
    val themesSkipped: Int = 0
) {
    /** What the restore sheet says it found, in plain words. */
    fun summary(): String {
        val parts = mutableListOf<String>()
        if (settings.isNotEmpty()) parts += "${settings.size} settings"
        if (soundProfiles.isNotEmpty()) parts += countOf(soundProfiles.size, "saved sound")
        if (presets.isNotEmpty()) parts += countOf(presets.size, "preset")
        if (trackEdits.isNotEmpty()) parts += countOf(trackEdits.size, "corrected song")
        if (rememberedLoops.isNotEmpty()) parts += countOf(rememberedLoops.size, "remembered loop")
        if (themes.isNotEmpty()) parts += countOf(themes.size, "theme")
        if (themesSkipped > 0) parts += "${countOf(themesSkipped, "theme")} skipped"
        if (unreadable > 0) parts += "${countOf(unreadable, "saved sound")} skipped"
        return if (parts.isEmpty()) "Nothing to put back" else parts.joinToString(", ")
    }

    private fun countOf(n: Int, noun: String) = if (n == 1) "1 $noun" else "$n ${noun}s"
}

/** A saved sound, keyed by its server's address rather than its row number on one phone. */
data class PortableProfile(
    val serverKey: String,
    val scope: String,
    val scopeId: String,
    val recipe: String,
    val name: String?,
    val updatedAt: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("server", serverKey)
        put("scope", scope)
        put("scopeId", scopeId)
        put("recipe", JSONObject(recipe))
        name?.let { put("name", it) }
        put("updatedAt", updatedAt)
    }

    fun toProfile(serverId: Long) = SoundProfile(
        serverId = serverId,
        scope = scope,
        scopeId = scopeId,
        recipe = recipe,
        name = name,
        updatedAt = updatedAt
    )

    companion object {
        fun of(profile: SoundProfile, serverKey: String) = PortableProfile(
            serverKey = serverKey,
            scope = profile.scope,
            scopeId = profile.scopeId,
            recipe = profile.recipe,
            name = profile.name,
            updatedAt = profile.updatedAt
        )

        fun from(json: JSONObject, version: Int = OndaluneBackup.Version): PortableProfile? {
            val scopeId = json.optString("scopeId").takeIf { it.isNotEmpty() } ?: return null
            val recipe = if (version == 1) {
                val stored = StoredSound(
                    speed = json.optDouble("speed", 1.0).toFloat(),
                    pitchMode = json.optString("pitchMode", StoredSound().pitchMode),
                    independentPitchRatio = json.optDouble("pitchRatio", 1.0).toFloat(),
                    reverbEnabled = json.optBoolean("reverbOn", false),
                    reverbPreset = json.optString("reverbPreset", StoredSound().reverbPreset),
                    wetDryMix = json.optDouble("wetDry", 0.0).toFloat(),
                    roomSize = json.optDouble("roomSize", 0.52).toFloat(),
                    decay = json.optDouble("decay", 0.46).toFloat(),
                    damping = json.optDouble("damping", 0.50).toFloat(),
                    eqPreset = json.optString("eqPreset", StoredSound().eqPreset),
                    eqBandsDb = json.optString("eqBands", StoredSound().eqBandsDb)
                )
                RecipeCodec.encode(stored.toRecipe(legacyRecipeId("backup:${json.optString("server")}:${json.optString("scope")}:$scopeId")))
            } else {
                val text = json.optJSONObject("recipe")?.toString() ?: return null
                if (RecipeCodec.decode(text) !is RecipeResult.Ok) return null
                text
            }
            return PortableProfile(
                serverKey = json.optString("server"),
                scope = json.optString("scope", "TRACK"),
                scopeId = scopeId,
                recipe = recipe,
                name = json.optString("name").takeIf { it.isNotEmpty() },
                updatedAt = json.optLong("updatedAt")
            )
        }
    }
}

/** A loop remembered for a song, keyed by its server the same way as [PortableProfile]. */
data class PortableLoop(
    val serverKey: String,
    val trackId: String,
    val atMs: Long,
    val lengthMs: Long,
    val repeats: Int
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("server", serverKey)
        put("trackId", trackId)
        put("atMs", atMs)
        put("lengthMs", lengthMs)
        put("repeats", repeats)
    }

    fun toLoop(serverId: Long) = RememberedLoop(serverId, trackId, atMs, lengthMs, repeats)

    companion object {
        fun of(loop: RememberedLoop, serverKey: String) =
            PortableLoop(serverKey, loop.trackId, loop.atMs, loop.lengthMs, loop.repeats)

        /** Null for anything that is not a loop a song could hold. */
        fun from(json: JSONObject): PortableLoop? {
            val trackId = json.optString("trackId").takeIf { it.isNotBlank() } ?: return null
            val loop = PortableLoop(json.optString("server"), trackId, json.optLong("atMs", -1L),
                json.optLong("lengthMs", 0L), json.optInt("repeats", 0))
            return loop.takeIf { it.atMs >= 0 && it.lengthMs > 0 && it.repeats >= 1 }
        }
    }
}

/** A song detail you corrected, keyed the same way. */
data class PortableEdit(
    val serverKey: String,
    val trackId: String,
    val title: String?,
    val artist: String?,
    val genre: String?,
    val year: Int?
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("server", serverKey)
        put("trackId", trackId)
        title?.let { put("title", it) }
        artist?.let { put("artist", it) }
        genre?.let { put("genre", it) }
        year?.let { put("year", it) }
    }

    fun toOverride(serverId: Long) = TrackOverride(
        serverId = serverId,
        trackId = trackId,
        title = title,
        artist = artist,
        genre = genre,
        year = year
    )

    companion object {
        fun of(override: TrackOverride, serverKey: String) = PortableEdit(
            serverKey = serverKey,
            trackId = override.trackId,
            title = override.title,
            artist = override.artist,
            genre = override.genre,
            year = override.year
        )

        fun from(json: JSONObject): PortableEdit? {
            val trackId = json.optString("trackId").takeIf { it.isNotEmpty() } ?: return null
            return PortableEdit(
                serverKey = json.optString("server"),
                trackId = trackId,
                title = json.optString("title").takeIf { it.isNotEmpty() },
                artist = json.optString("artist").takeIf { it.isNotEmpty() },
                genre = json.optString("genre").takeIf { it.isNotEmpty() },
                year = json.optInt("year").takeIf { it > 0 }
            )
        }
    }
}
