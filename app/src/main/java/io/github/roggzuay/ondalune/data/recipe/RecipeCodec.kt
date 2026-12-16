package io.github.roggzuay.ondalune.data.recipe

import io.github.roggzuay.ondalune.data.model.PitchCorrectionMode
import io.github.roggzuay.ondalune.data.model.ReverbPreset
import io.github.roggzuay.ondalune.data.model.ReverbState
import io.github.roggzuay.ondalune.data.model.VinylMode
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

sealed interface RecipeResult {
    data class Ok(val recipe: SoundRecipe) : RecipeResult

    /** Every problem found, as `path: what is wrong`. A newer file gives the single reason [RecipeCodec.NewerVersion]. */
    data class Rejected(val reasons: List<String>) : RecipeResult
}

/**
 * Reads and writes a [SoundRecipe] as JSON (see presets/schema/ondalune-preset.schema.json, which says the same
 * things for the gallery check; the fixtures next to it are run against both).
 *
 * Decoding is strict: unknown fields are rejected at every level, types are checked (nothing is coerced from text),
 * values outside their range are rejected and never clamped, and the file is at most [MaxBytes].
 */
object RecipeCodec {
    const val Format = "ondalune-preset"
    const val Version = 1
    const val MaxBytes = 32 * 1024
    const val MaxMoments = 64
    const val MaxName = 60
    const val MaxAuthor = 40
    const val MaxDescription = 280
    const val MaxSongText = 200

    /** The one reason given for a file from a newer Ondalune; the UI says "Update Ondalune to use this preset". */
    const val NewerVersion = "newer-version"

    // These patterns are written in the schema too, character for character; RecipeFixturesTest checks that.
    // Controls (Cc), bidi overrides and isolates, and invisible characters: soft hyphen, ALM, zero-width space, LRM,
    // RLM, line and paragraph separators, word joiner and invisible operators, and the byte order mark. Left allowed on
    // purpose: ZWJ (U+200D), ZWNJ (U+200C) and the variation selectors U+FE0E and U+FE0F, which emoji and Persian need.
    private const val Hidden =
        "\\u0000-\\u001F\\u007F-\\u009F\\u00AD\\u061C\\u200B\\u200E\\u200F\\u2028\\u2029\\u202A-\\u202E\\u2060-\\u2064\\u2066-\\u2069\\uFEFF"
    private const val UrlLike = "[A-Za-z][A-Za-z0-9+.\\-]*://|[Ww][Ww][Ww]\\."

    /** Name, author and description may not contain any of this: hidden characters, < >, or a URL. */
    const val TextForbiddenPattern = "[$Hidden<>]|$UrlLike"

    /** Song title, artist and album: no hidden characters and no URL, but < and > are fine ("I <3 U"). */
    const val SongTextForbiddenPattern = "[$Hidden]|$UrlLike"
    const val IdForbiddenPattern = "[^A-Za-z0-9_-]"
    const val CreatedAtPattern = "^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,9})?Z$"
    const val MusicBrainzIdPattern = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    const val MaxId = 64
    const val MaxCreatedAt = 32
    const val MaxMusicBrainzId = 36
    const val MaxNesting = 10
    const val MaxReasons = 20
    const val MoreReasons = "\u2026and more"
    const val EqBands = 5

    /** The numeric range of every number field, by schema path. The schema says the same; RecipeFixturesTest compares. */
    internal val Ranges: Map<String, ClosedFloatingPointRange<Double>> = mapOf(
        "madeOn.durationMs" to 1.0..36_000_000.0,
        "madeOn.bpm" to 30.0..300.0,
        "sound.speed" to 0.8..2.0,
        "sound.pitch.ratio" to 0.5..2.0,
        "sound.eq.bandsDb[]" to -12.0..12.0,
        "sound.eq.bassDb" to -12.0..12.0,
        "sound.eq.trebleDb" to -12.0..12.0,
        "sound.reverb.mix" to 0.0..1.0,
        "sound.reverb.roomSize" to 0.0..1.0,
        "sound.reverb.decay" to 0.05..1.0,
        "sound.reverb.damping" to 0.0..1.0,
        "sound.filter.cutoffHz" to 20.0..20_000.0,
        "sound.filter.resonance" to 0.5..8.0,
        "sound.echo.timeMs" to 20.0..2000.0,
        "sound.echo.feedback" to 0.0..0.9,
        "sound.echo.mix" to 0.0..1.0,
        "sound.echo.toneHz" to 1000.0..20_000.0,
        "sound.movement.rateHz" to 0.05..8.0,
        "sound.movement.depth" to 0.0..1.0,
        "sound.movement.mix" to 0.0..1.0,
        "sound.movement.feedback" to 0.0..0.9,
        "sound.pan8d.periodSec" to 2.0..30.0,
        "sound.pan8d.depth" to 0.0..1.0,
        "sound.width" to 0.0..2.0,
        "sound.warmth" to 0.0..1.0,
        "sound.lofi.bits" to 4.0..16.0,
        "sound.lofi.rateReduction" to 1.0..16.0,
        "sound.lofi.mix" to 0.0..1.0,
        "sound.punch" to 0.0..1.0,
        "moment.atMs" to 0.0..36_000_000.0,
        "moment.end.fadeMs" to 0.0..60_000.0,
        "moment.loop.lengthMs" to 10.0..20_000.0,
        "moment.loop.repeats" to 1.0..16.0,
        "moment.stutter.sliceMs" to 5.0..2000.0,
        "moment.stutter.holdMs" to 0.0..60_000.0,
        "moment.change.glideMs" to 0.0..10_000.0,
        "moment.fadeIn.ms" to 0.0..60_000.0,
        "moment.fadeOut.ms" to 0.0..60_000.0
    )

    /** The fields that must be whole numbers (the schema type is "integer"). */
    internal val Whole: Set<String> = setOf(
        "madeOn.durationMs", "sound.lofi.bits", "sound.lofi.rateReduction", "moment.atMs", "moment.end.fadeMs",
        "moment.loop.lengthMs", "moment.loop.repeats", "moment.stutter.sliceMs", "moment.stutter.holdMs",
        "moment.change.glideMs", "moment.fadeIn.ms", "moment.fadeOut.ms"
    )

    private val loopBeats = setOf(1.0, 2.0, 4.0, 8.0, 16.0)
    private val sliceBeats = setOf(0.25, 0.125, 0.0625)

    /** Every allowed value of an enumerated field, by schema path (numbers as Double.toString). */
    internal val EnumValues: Map<String, Set<String>> = mapOf(
        "sound.pitch.mode" to names<PitchCorrectionMode>(),
        "sound.vinyl" to names<VinylMode>(),
        "sound.reverb.preset" to names<ReverbPreset>(),
        "sound.filter.mode" to names<FilterMode>(),
        "sound.echo.division" to names<EchoDivision>(),
        "sound.movement.kind" to names<MovementKind>(),
        "moment.loop.lengthBeats" to loopBeats.map { it.toString() }.toSet(),
        "moment.stutter.sliceBeats" to sliceBeats.map { it.toString() }.toSet()
    )

    private inline fun <reified E : Enum<E>> names(): Set<String> = enumValues<E>().map { it.name }.toSet()

    private val textForbidden = Regex(TextForbiddenPattern)
    private val songTextForbidden = Regex(SongTextForbiddenPattern)
    private val idForbidden = Regex(IdForbiddenPattern)
    private val createdAt = Regex(CreatedAtPattern)
    private val musicBrainzId = Regex(MusicBrainzIdPattern)
    private val hiddenChars = Regex("[$Hidden]")

    private val topKeys = setOf("format", "version", "id", "name", "author", "description", "createdAt", "madeOn", "sound", "moments")
    private val madeOnKeys = setOf("title", "artist", "album", "durationMs", "musicBrainzId", "bpm")
    private val soundKeys = setOf(
        "speed", "pitch", "eq", "vinyl", "reverb", "filter", "echo", "movement", "pan8d", "width", "warmth", "lofi", "punch"
    )

    /** A file key or value, made safe to show in a reason: no hidden characters, at most 40 characters. */
    private fun safe(s: String): String {
        val clean = hiddenChars.replace(s, "")
        val cut = if (clean.codePointCount(0, clean.length) > 40) clean.substring(0, clean.offsetByCodePoints(0, 40)) + "\u2026" else clean
        return cut
    }

    /**
     * Brackets nested deeper than [MaxNesting]. org.json recurses on nesting and a file of "[" characters would
     * overflow the stack, so the text is checked first. String contents and escapes are skipped. Outside strings only
     * JSON characters are accepted: single quotes, comments and the like (which org.json allows, and which could hide
     * a bracket from this scan) make the file invalid.
     */
    internal fun nestingProblem(text: String): String? {
        var depth = 0
        var inString = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inString) {
                if (c == '\\') i++ else if (c == '"') inString = false
            } else when (c) {
                '"' -> inString = true
                '{', '[' -> if (++depth > MaxNesting) return "file: nested more than $MaxNesting levels deep"
                '}', ']' -> if (depth > 0) depth--
                '\'', '/', '#', ';', '=' , '\\' -> return "file: not valid JSON"
            }
            i++
        }
        return null
    }

    // ---- decode ----

    fun decode(text: String): RecipeResult {
        if (text.toByteArray(Charsets.UTF_8).size > MaxBytes) return reject("file: larger than $MaxBytes bytes")
        nestingProblem(text)?.let { return reject(it) }
        val root = try {
            val tokener = JSONTokener(text)
            val value = tokener.nextValue()
            if (value !is JSONObject) return reject("file: must be a JSON object")
            if (tokener.nextClean() != '\u0000') return reject("file: extra text after the JSON object")
            value
        } catch (e: JSONException) {
            return reject("file: not valid JSON")
        } catch (e: StackOverflowError) {
            return reject("file: nested too deeply")
        }
        if (root.opt("format") != Format) return reject("format: must be \"$Format\"")
        val version = root.opt("version")
        if (version !is Number || !version.toDouble().isWhole()) return reject("version: must be a whole number")
        if (version.toDouble() > Version) return RecipeResult.Rejected(listOf(NewerVersion))
        if (version.toDouble() < 1) return reject("version: must be at least 1")

        val walk = Walk()
        val recipe = walk.recipe(root)
        if (walk.errors.isEmpty() && recipe != null) return RecipeResult.Ok(recipe)
        return RecipeResult.Rejected(if (walk.dropped) walk.errors + MoreReasons else walk.errors.toList())
    }

    private fun reject(reason: String) = RecipeResult.Rejected(listOf(reason))

    private fun Double.isWhole() = !isNaN() && !isInfinite() && this == Math.floor(this)

    private class Walk {
        val errors = mutableListOf<String>()

        /** True when reasons past [MaxReasons] were left out. */
        var dropped = false
            private set

        private fun err(path: String, what: String) {
            if (errors.size < MaxReasons) errors += "$path: $what" else dropped = true
        }

        private fun at(path: String, key: String) = if (path.isEmpty()) key else "$path.$key"

        private fun keys(o: JSONObject, path: String, allowed: Set<String>) {
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                if (k !in allowed) err(at(path, safe(k)), "unknown field")
            }
        }

        /** The value at [key], null (with an error when [required]) when it is not there. A JSON null is an error. */
        private fun raw(o: JSONObject, key: String, path: String, required: Boolean): Any? {
            if (!o.has(key)) {
                if (required) err(at(path, key), "missing")
                return null
            }
            val v = o.opt(key)
            if (v == null || v == JSONObject.NULL) {
                err(at(path, key), "must not be null")
                return null
            }
            return v
        }

        fun obj(o: JSONObject, key: String, path: String, required: Boolean = false): JSONObject? {
            val v = raw(o, key, path, required) ?: return null
            if (v !is JSONObject) {
                err(at(path, key), "must be an object")
                return null
            }
            return v
        }

        private fun num(o: JSONObject, key: String, path: String, range: String, required: Boolean = true): Double? {
            check(range !in Whole)
            val v = raw(o, key, path, required) ?: return null
            if (v !is Number) {
                err(at(path, key), "must be a number")
                return null
            }
            return inRange(v.toDouble(), range, at(path, key))
        }

        private fun inRange(d: Double, range: String, where: String): Double? {
            val r = Ranges.getValue(range)
            // Written so that NaN fails.
            if (!(d >= r.start && d <= r.endInclusive)) {
                err(where, "out of range (${r.start} to ${r.endInclusive})")
                return null
            }
            return d
        }

        private fun float(o: JSONObject, key: String, path: String, range: String, required: Boolean = true): Float? =
            num(o, key, path, range, required)?.toFloat()

        private fun long(o: JSONObject, key: String, path: String, range: String, required: Boolean = true): Long? {
            check(range in Whole)
            val v = raw(o, key, path, required) ?: return null
            if (v !is Number || !v.toDouble().isWhole()) {
                err(at(path, key), "must be a whole number")
                return null
            }
            inRange(v.toDouble(), range, at(path, key)) ?: return null
            return v.toLong()
        }

        /** A number that must be one of [allowed], compared exactly (as a double, before any rounding to Float). */
        private fun oneOfNumbers(o: JSONObject, key: String, path: String, allowed: Set<Double>): Float? {
            val v = raw(o, key, path, false) ?: return null
            if (v !is Number) {
                err(at(path, key), "must be a number")
                return null
            }
            val d = v.toDouble()
            if (d !in allowed) {
                err(at(path, key), "must be one of ${allowed.joinToString()}")
                return null
            }
            return d.toFloat()
        }

        private fun bool(o: JSONObject, key: String, path: String): Boolean? {
            val v = raw(o, key, path, true) ?: return null
            if (v !is Boolean) {
                err(at(path, key), "must be true or false")
                return null
            }
            return v
        }

        private fun string(o: JSONObject, key: String, path: String, required: Boolean): String? {
            val v = raw(o, key, path, required) ?: return null
            if (v !is String) {
                err(at(path, key), "must be text")
                return null
            }
            return v
        }

        /** Text up to [max] characters (code points) that holds nothing matching [forbidden]. */
        private fun text(o: JSONObject, key: String, path: String, max: Int, forbidden: Regex, required: Boolean = false): String? {
            val s = string(o, key, path, required) ?: return null
            if (s.codePointCount(0, s.length) > max) {
                err(at(path, key), "longer than $max characters")
                return null
            }
            if (forbidden.containsMatchIn(s)) {
                err(at(path, key), "contains a control character, markup or a URL that is not allowed")
                return null
            }
            return s
        }

        private inline fun <reified E : Enum<E>> enum(o: JSONObject, key: String, path: String, required: Boolean = true): E? {
            val s = string(o, key, path, required) ?: return null
            val e = enumValues<E>().firstOrNull { it.name == s }
            if (e == null) err(at(path, key), "not one of ${enumValues<E>().joinToString { it.name }}")
            return e
        }

        // ---- the recipe ----

        fun recipe(o: JSONObject): SoundRecipe? {
            keys(o, "", topKeys)
            val id = string(o, "id", "", true)?.also {
                if (it.isEmpty() || it.length > MaxId || idForbidden.containsMatchIn(it)) err("id", "must be 1 to 64 letters, digits, - or _")
            }
            val name = text(o, "name", "", MaxName, textForbidden)
            val author = text(o, "author", "", MaxAuthor, textForbidden)
            val description = text(o, "description", "", MaxDescription, textForbidden)
            val created = string(o, "createdAt", "", false)?.also {
                if (it.length > MaxCreatedAt || !createdAt.matches(it)) err("createdAt", "must be a UTC time like 2026-12-07T21:00:00Z")
            }
            val madeOn = obj(o, "madeOn", "")?.let { madeOn(it) }
            val sound = obj(o, "sound", "")?.let { sound(it, "sound") }
            val moments = moments(o)
            if (id == null) return null
            return SoundRecipe(
                id = id,
                name = name.orEmpty(),
                author = author.orEmpty(),
                description = description.orEmpty(),
                createdAt = created,
                madeOn = madeOn,
                sound = sound ?: RecipeSound(),
                moments = moments
            )
        }

        private fun madeOn(o: JSONObject): MadeOn? {
            keys(o, "madeOn", madeOnKeys)
            val title = text(o, "title", "madeOn", MaxSongText, songTextForbidden, required = true)
            val artist = text(o, "artist", "madeOn", MaxSongText, songTextForbidden, required = true)
            val album = text(o, "album", "madeOn", MaxSongText, songTextForbidden)
            val duration = long(o, "durationMs", "madeOn", "madeOn.durationMs")
            val mbid = string(o, "musicBrainzId", "madeOn", false)?.also {
                if (it.length > MaxMusicBrainzId || !musicBrainzId.matches(it)) err("madeOn.musicBrainzId", "must be a UUID")
            }
            val bpm = float(o, "bpm", "madeOn", "madeOn.bpm", required = false)
            if (title == null || artist == null || duration == null) return null
            return MadeOn(title, artist, album, duration, mbid, bpm)
        }

        private fun sound(o: JSONObject, path: String): RecipeSound {
            keys(o, path, soundKeys)
            return RecipeSound(
                speed = float(o, "speed", path, "sound.speed", required = false),
                pitch = obj(o, "pitch", path)?.let { pitch(it, at(path, "pitch")) },
                eq = obj(o, "eq", path)?.let { eq(it, at(path, "eq")) },
                vinyl = enum<VinylMode>(o, "vinyl", path, required = false),
                reverb = obj(o, "reverb", path)?.let { reverb(it, at(path, "reverb")) },
                filter = obj(o, "filter", path)?.let { filter(it, at(path, "filter")) },
                echo = obj(o, "echo", path)?.let { echo(it, at(path, "echo")) },
                movement = obj(o, "movement", path)?.let { movement(it, at(path, "movement")) },
                pan8d = obj(o, "pan8d", path)?.let { pan(it, at(path, "pan8d")) },
                width = float(o, "width", path, "sound.width", required = false),
                warmth = float(o, "warmth", path, "sound.warmth", required = false),
                lofi = obj(o, "lofi", path)?.let { lofi(it, at(path, "lofi")) },
                punch = float(o, "punch", path, "sound.punch", required = false)
            )
        }

        private fun pitch(o: JSONObject, p: String): RecipePitch? {
            keys(o, p, setOf("mode", "ratio"))
            val mode = enum<PitchCorrectionMode>(o, "mode", p)
            val ratio = float(o, "ratio", p, "sound.pitch.ratio")
            return if (mode == null || ratio == null) null else RecipePitch(mode, ratio)
        }

        private fun eq(o: JSONObject, p: String): RecipeEq? {
            keys(o, p, setOf("bandsDb", "bassDb", "trebleDb"))
            var bands: List<Float>? = null
            val raw = raw(o, "bandsDb", p, true)
            if (raw != null) {
                val bp = at(p, "bandsDb")
                if (raw !is JSONArray) {
                    err(bp, "must be a list of 5 numbers")
                } else if (raw.length() != EqBands) {
                    err(bp, "must hold exactly 5 numbers")
                } else {
                    val list = ArrayList<Float>(EqBands)
                    for (i in 0 until EqBands) {
                        val v = raw.opt(i)
                        if (v !is Number) err("$bp[$i]", "must be a number") else inRange(v.toDouble(), "sound.eq.bandsDb[]", "$bp[$i]")?.let { list += it.toFloat() }
                    }
                    if (list.size == EqBands) bands = list
                }
            }
            val bass = float(o, "bassDb", p, "sound.eq.bassDb", required = false)
            val treble = float(o, "trebleDb", p, "sound.eq.trebleDb", required = false)
            return if (bands == null) null else RecipeEq(bands, bass ?: 0f, treble ?: 0f)
        }

        private fun reverb(o: JSONObject, p: String): ReverbState? {
            keys(o, p, setOf("preset", "mix", "roomSize", "decay", "damping"))
            val preset = enum<ReverbPreset>(o, "preset", p)
            val mix = float(o, "mix", p, "sound.reverb.mix")
            val room = float(o, "roomSize", p, "sound.reverb.roomSize")
            val decay = float(o, "decay", p, "sound.reverb.decay")
            val damping = float(o, "damping", p, "sound.reverb.damping")
            if (preset == null || mix == null || room == null || decay == null || damping == null) return null
            return ReverbState(enabled = preset != ReverbPreset.OFF, preset = preset, wetDryMix = mix, roomSize = room, decay = decay, damping = damping)
        }

        private fun filter(o: JSONObject, p: String): FilterSettings? {
            keys(o, p, setOf("mode", "cutoffHz", "resonance"))
            val mode = enum<FilterMode>(o, "mode", p)
            val cutoff = float(o, "cutoffHz", p, "sound.filter.cutoffHz")
            val q = float(o, "resonance", p, "sound.filter.resonance")
            return if (mode == null || cutoff == null || q == null) null else FilterSettings(mode, cutoff, q)
        }

        private fun echo(o: JSONObject, p: String): EchoSettings? {
            keys(o, p, setOf("timeMs", "division", "feedback", "mix", "pingPong", "toneHz"))
            val timeMs = float(o, "timeMs", p, "sound.echo.timeMs", required = false)
            val division = enum<EchoDivision>(o, "division", p, required = false)
            val oneTime = o.has("timeMs") != o.has("division")
            if (!oneTime) err(p, "needs exactly one of timeMs and division")
            val feedback = float(o, "feedback", p, "sound.echo.feedback")
            val mix = float(o, "mix", p, "sound.echo.mix")
            val pingPong = bool(o, "pingPong", p)
            val tone = float(o, "toneHz", p, "sound.echo.toneHz")
            if (feedback == null || mix == null || pingPong == null || tone == null) return null
            if (!oneTime || (timeMs == null && division == null)) return null
            return EchoSettings(timeMs, division, feedback, mix, pingPong, tone)
        }

        private fun movement(o: JSONObject, p: String): MovementSettings? {
            keys(o, p, setOf("kind", "rateHz", "depth", "mix", "feedback"))
            val kind = enum<MovementKind>(o, "kind", p)
            val rate = float(o, "rateHz", p, "sound.movement.rateHz")
            val depth = float(o, "depth", p, "sound.movement.depth")
            val mix = float(o, "mix", p, "sound.movement.mix")
            val feedback = float(o, "feedback", p, "sound.movement.feedback")
            if (kind == null || rate == null || depth == null || mix == null || feedback == null) return null
            return MovementSettings(kind, rate, depth, mix, feedback)
        }

        private fun pan(o: JSONObject, p: String): AutoPanSettings? {
            keys(o, p, setOf("periodSec", "depth"))
            val period = float(o, "periodSec", p, "sound.pan8d.periodSec")
            val depth = float(o, "depth", p, "sound.pan8d.depth")
            return if (period == null || depth == null) null else AutoPanSettings(period, depth)
        }

        private fun lofi(o: JSONObject, p: String): LofiSettings? {
            keys(o, p, setOf("bits", "rateReduction", "mix"))
            val bits = long(o, "bits", p, "sound.lofi.bits")
            val reduction = long(o, "rateReduction", p, "sound.lofi.rateReduction")
            val mix = float(o, "mix", p, "sound.lofi.mix")
            return if (bits == null || reduction == null || mix == null) null else LofiSettings(bits.toInt(), reduction.toInt(), mix)
        }

        // ---- moments ----

        private fun moments(o: JSONObject): List<Moment> {
            val v = raw(o, "moments", "", false) ?: return emptyList()
            if (v !is JSONArray) {
                err("moments", "must be a list")
                return emptyList()
            }
            if (v.length() > MaxMoments) {
                err("moments", "more than $MaxMoments moments")
                return emptyList()
            }
            val out = ArrayList<Moment>(v.length())
            for (i in 0 until v.length()) {
                val m = v.opt(i)
                if (m !is JSONObject) {
                    err("moments[$i]", "must be an object")
                    continue
                }
                moment(m, "moments[$i]")?.let { out += it }
            }
            return out
        }

        private fun moment(o: JSONObject, p: String): Moment? {
            val action = string(o, "action", p, true) ?: return null
            val atMs = long(o, "atMs", p, "moment.atMs")
            fun only(vararg extra: String) = keys(o, p, setOf("atMs", "action") + extra)
            when (action) {
                "start" -> {
                    only()
                    return atMs?.let { Moment.Start(it) }
                }
                "end" -> {
                    only("fadeMs")
                    val fade = long(o, "fadeMs", p, "moment.end.fadeMs")
                    return if (atMs == null || fade == null) null else Moment.End(atMs, fade)
                }
                "loop" -> {
                    only("lengthBeats", "lengthMs", "repeats")
                    val beats = oneOfNumbers(o, "lengthBeats", p, loopBeats)
                    val ms = long(o, "lengthMs", p, "moment.loop.lengthMs", required = false)
                    val oneLength = o.has("lengthBeats") != o.has("lengthMs")
                    if (!oneLength) err(p, "needs exactly one of lengthBeats and lengthMs")
                    val repeats = long(o, "repeats", p, "moment.loop.repeats")
                    if (atMs == null || repeats == null || !oneLength) return null
                    if ((o.has("lengthBeats") && beats == null) || (o.has("lengthMs") && ms == null)) return null
                    return Moment.Loop(atMs, beats, ms, repeats.toInt())
                }
                "stutter" -> {
                    only("sliceBeats", "sliceMs", "holdMs")
                    val beats = oneOfNumbers(o, "sliceBeats", p, sliceBeats)
                    val ms = long(o, "sliceMs", p, "moment.stutter.sliceMs", required = false)
                    val oneSlice = o.has("sliceBeats") != o.has("sliceMs")
                    if (!oneSlice) err(p, "needs exactly one of sliceBeats and sliceMs")
                    val hold = long(o, "holdMs", p, "moment.stutter.holdMs")
                    if (atMs == null || hold == null || !oneSlice) return null
                    if ((o.has("sliceBeats") && beats == null) || (o.has("sliceMs") && ms == null)) return null
                    return Moment.Stutter(atMs, beats, ms, hold)
                }
                "change" -> {
                    only("set", "glideMs")
                    val glide = long(o, "glideMs", p, "moment.change.glideMs")
                    val set = obj(o, "set", p, required = true)?.let { s ->
                        sound(s, at(p, "set")).also { if (it.isEmpty && errors.none { e -> e.startsWith(at(p, "set")) }) err(at(p, "set"), "must set at least one effect") }
                    }
                    return if (atMs == null || glide == null || set == null) null else Moment.Change(atMs, set, glide)
                }
                "fadeIn", "fadeOut" -> {
                    only("ms")
                    val ms = long(o, "ms", p, "moment.$action.ms")
                    if (atMs == null || ms == null) return null
                    return if (action == "fadeIn") Moment.FadeIn(atMs, ms) else Moment.FadeOut(atMs, ms)
                }
                else -> {
                    err(at(p, "action"), "not one of start, end, loop, stutter, change, fadeIn, fadeOut")
                    return null
                }
            }
        }
    }

    // ---- encode ----

    /** The recipe as compact JSON, in the order the format documents. Throws if a number is NaN or infinite. */
    fun encode(recipe: SoundRecipe): String {
        val o = JSONObject()
        o.put("format", Format)
        o.put("version", Version)
        o.put("id", recipe.id)
        if (recipe.name.isNotEmpty()) o.put("name", recipe.name)
        if (recipe.author.isNotEmpty()) o.put("author", recipe.author)
        if (recipe.description.isNotEmpty()) o.put("description", recipe.description)
        recipe.createdAt?.let { o.put("createdAt", it) }
        recipe.madeOn?.let { m ->
            o.put("madeOn", JSONObject().apply {
                put("title", m.title)
                put("artist", m.artist)
                m.album?.let { put("album", it) }
                put("durationMs", m.durationMs)
                m.musicBrainzId?.let { put("musicBrainzId", it) }
                m.bpm?.let { putF("bpm", it) }
            })
        }
        if (!recipe.sound.isEmpty) o.put("sound", sound(recipe.sound))
        if (recipe.moments.isNotEmpty()) o.put("moments", JSONArray().apply { recipe.moments.forEach { put(moment(it)) } })
        return o.toString()
    }

    /** A Float as the shortest decimal that reads back to it: 0.9f is 0.9, not 0.9000000238418579. */
    private fun JSONObject.putF(key: String, f: Float): JSONObject = put(key, f.toString().toDouble())

    private fun sound(s: RecipeSound): JSONObject = JSONObject().apply {
        s.speed?.let { putF("speed", it) }
        s.pitch?.let { put("pitch", JSONObject().put("mode", it.mode.name).putF("ratio", it.ratio)) }
        s.eq?.let { e ->
            put("eq", JSONObject().apply {
                put("bandsDb", JSONArray().apply { e.bandsDb.forEach { put(it.toString().toDouble()) } })
                putF("bassDb", e.bassDb)
                putF("trebleDb", e.trebleDb)
            })
        }
        s.vinyl?.let { put("vinyl", it.name) }
        s.reverb?.let { r ->
            put("reverb", JSONObject().apply {
                // A switched-off reverb is written as OFF, so a change moment can turn it off.
                put("preset", if (r.enabled) r.preset.name else ReverbPreset.OFF.name)
                putF("mix", r.wetDryMix)
                putF("roomSize", r.roomSize)
                putF("decay", r.decay)
                putF("damping", r.damping)
            })
        }
        s.filter?.let { f ->
            put("filter", JSONObject().put("mode", f.mode.name).putF("cutoffHz", f.cutoffHz).putF("resonance", f.resonance))
        }
        s.echo?.let { e ->
            put("echo", JSONObject().apply {
                e.timeMs?.let { putF("timeMs", it) }
                e.division?.let { put("division", it.name) }
                putF("feedback", e.feedback)
                putF("mix", e.mix)
                put("pingPong", e.pingPong)
                putF("toneHz", e.toneHz)
            })
        }
        s.movement?.let { m ->
            put("movement", JSONObject().apply {
                put("kind", m.kind.name)
                putF("rateHz", m.rateHz)
                putF("depth", m.depth)
                putF("mix", m.mix)
                putF("feedback", m.feedback)
            })
        }
        s.pan8d?.let { put("pan8d", JSONObject().putF("periodSec", it.periodSec).putF("depth", it.depth)) }
        s.width?.let { putF("width", it) }
        s.warmth?.let { putF("warmth", it) }
        s.lofi?.let { put("lofi", JSONObject().put("bits", it.bits).put("rateReduction", it.rateReduction).putF("mix", it.mix)) }
        s.punch?.let { putF("punch", it) }
    }

    private fun moment(m: Moment): JSONObject {
        val o = JSONObject().put("atMs", m.atMs)
        when (m) {
            is Moment.Start -> o.put("action", "start")
            is Moment.End -> o.put("action", "end").put("fadeMs", m.fadeMs)
            is Moment.Loop -> {
                o.put("action", "loop")
                m.lengthBeats?.let { o.putF("lengthBeats", it) }
                m.lengthMs?.let { o.put("lengthMs", it) }
                o.put("repeats", m.repeats)
            }
            is Moment.Stutter -> {
                o.put("action", "stutter")
                m.sliceBeats?.let { o.putF("sliceBeats", it) }
                m.sliceMs?.let { o.put("sliceMs", it) }
                o.put("holdMs", m.holdMs)
            }
            is Moment.Change -> o.put("action", "change").put("glideMs", m.glideMs).put("set", sound(m.set))
            is Moment.FadeIn -> o.put("action", "fadeIn").put("ms", m.ms)
            is Moment.FadeOut -> o.put("action", "fadeOut").put("ms", m.ms)
        }
        return o
    }
}
