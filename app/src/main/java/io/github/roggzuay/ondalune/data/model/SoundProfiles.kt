package io.github.roggzuay.ondalune.data.model

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import io.github.roggzuay.ondalune.data.recipe.*
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A sound profile is a song the way you like to hear it: the speed, the pitch, the reverb and the
 * equalizer, remembered against one track or one album and put back in one tap.
 *
 * Profiles are Ondalune's own, like the song details you correct in the app. Nothing here is ever
 * written to a server or to your files.
 */

/** Whether a saved sound belongs to one song or to a whole album. */
enum class SoundProfileScope { TRACK, ALBUM }

/**
 * The sound as it stands: what the engine is doing right now, or what a profile holds. Enums are
 * kept as names so the row survives an enum that gains or loses a case, and the bands as one
 * comma-joined string so the five of them stay together.
 */
data class StoredSound(
    val speed: Float = 1.0f,
    val pitchMode: String = PitchCorrectionMode.TIME_STRETCH_PRESERVE_PITCH.name,
    val independentPitchRatio: Float = 1.0f,
    val reverbEnabled: Boolean = false,
    val reverbPreset: String = ReverbPreset.OFF.name,
    val wetDryMix: Float = 0.0f,
    val roomSize: Float = 0.52f,
    val decay: Float = 0.46f,
    val damping: Float = 0.50f,
    val eqPreset: String = EqualizerPreset.FLAT_STUDIO.name,
    val eqBandsDb: String = "0,0,0,0,0"
)

/**
 * A saved sound. The key is the server it came from, whether it is a song or an album, and that
 * song or album's id, so the same song on two servers keeps two profiles.
 */
@Entity(tableName = "sound_profiles", primaryKeys = ["serverId", "scope", "scopeId"])
data class SoundProfile(
    val serverId: Long,
    /** A [SoundProfileScope] name. */
    val scope: String,
    val scopeId: String,
    val recipe: String,
    /** Room for a named profile later; nothing sets it yet. */
    val name: String? = null,
    val updatedAt: Long = 0L
) {
    @get:Ignore
    val sound: SoundRecipe get() = (RecipeCodec.decode(recipe) as? RecipeResult.Ok)?.recipe
        ?: SoundRecipe(id = legacyRecipeId("profile:$serverId:$scope:$scopeId"))
}

/** One play, with whatever the sound was doing while it played. */
@Entity(tableName = "play_history")
data class PlayHistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serverId: Long,
    val trackId: String,
    val playedAt: Long,
    val recipe: String,
    /** The song had a saved profile when it played, whether or not it was applied. */
    val hadProfile: Boolean = false
) {
    @get:Ignore
    val sound: SoundRecipe get() = (RecipeCodec.decode(recipe) as? RecipeResult.Ok)?.recipe
        ?: SoundRecipe(id = legacyRecipeId("history:$id"))
}

/** How many plays are kept. Older rows are dropped as new ones arrive. */
const val PlayHistoryLimit = 500

/**
 * The live sound, in the types the rest of the app uses. [SoundController] holds one of these as
 * the sound a track started with, and compares it with the sound now to know whether to offer to
 * save it.
 */
data class SoundSnapshot(
    val speedPitch: SpeedPitchState = SpeedPitchState(),
    val reverb: ReverbState = ReverbState(),
    val eqPreset: EqualizerPreset = EqualizerPreset.FLAT_STUDIO,
    val eqBandsDb: List<Float> = EqualizerPreset.FLAT_STUDIO.bandsDb,
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f,
    /** Extra recipe effects; the legacy fields above remain authoritative for their controls. */
    val effects: RecipeSound = RecipeSound()
) {
    /** Nothing is being done to the sound: play it as it was mastered. */
    val isNeutral: Boolean
        get() = abs(speedPitch.speed - 1f) < SpeedEpsilon &&
            abs(speedPitch.effectivePitch - 1f) < PitchEpsilon &&
            !reverb.isActivelyProcessing &&
            eqBandsDb.all { abs(it) < BandEpsilon } && abs(bassDb) < BandEpsilon && abs(trebleDb) < BandEpsilon &&
            effects.effectLabels().isEmpty()

    /**
     * Whether this sound is meaningfully different from [other]. Floats are compared with a little
     * slack so dragging a slider back to where it was doesn't count as a change.
     */
    fun differsFrom(other: SoundSnapshot): Boolean {
        if (effects != other.effects) return true
        if (abs(speedPitch.speed - other.speedPitch.speed) >= SpeedEpsilon) return true
        if (speedPitch.pitchMode != other.speedPitch.pitchMode) return true
        if (abs(speedPitch.effectivePitch - other.speedPitch.effectivePitch) >= PitchEpsilon) return true
        if (reverb.isActivelyProcessing != other.reverb.isActivelyProcessing) return true
        if (reverb.isActivelyProcessing) {
            if (reverb.preset != other.reverb.preset) return true
            if (abs(reverb.wetDryMix - other.reverb.wetDryMix) >= MixEpsilon) return true
            if (abs(reverb.roomSize - other.reverb.roomSize) >= MixEpsilon) return true
            if (abs(reverb.decay - other.reverb.decay) >= MixEpsilon) return true
            if (abs(reverb.damping - other.reverb.damping) >= MixEpsilon) return true
        }
        if (eqPreset != other.eqPreset) return true
        if (eqBandsDb.size != other.eqBandsDb.size) return true
        if (abs(bassDb - other.bassDb) >= BandEpsilon || abs(trebleDb - other.trebleDb) >= BandEpsilon) return true
        return eqBandsDb.indices.any { abs(eqBandsDb[it] - other.eqBandsDb[it]) >= BandEpsilon }
    }

    /**
     * The sound in a few words, for the save card and the history ribbon:
     * "0.80x · -3.86 st · Dreamy 60%".
     */
    val summary: String
        get() {
            val parts = mutableListOf<String>()
            if (abs(speedPitch.speed - 1f) >= SpeedEpsilon) {
                parts += String.format(java.util.Locale.US, "%.2fx", speedPitch.speed)
            }
            val semitones = speedPitch.effectiveSemitones
            if (abs(semitones) >= SemitoneEpsilon) {
                parts += String.format(java.util.Locale.US, "%+.2f st", semitones)
            }
            if (reverb.isActivelyProcessing) {
                parts += "${reverb.preset.label} ${(reverb.wetDryMix * 100).roundToInt()}%"
            }
            if (eqPreset != EqualizerPreset.FLAT_STUDIO || eqBandsDb.any { abs(it) >= BandEpsilon } || abs(bassDb) >= BandEpsilon || abs(trebleDb) >= BandEpsilon) {
                parts += eqPreset.label
            }
            parts += effects.effectLabels()
            return if (parts.isEmpty()) "As mastered" else parts.joinToString(" · ")
        }

    /** The shortest thing that still says what was done, for a ribbon across a cover. */
    val ribbon: String?
        get() = when {
            abs(speedPitch.speed - 1f) >= SpeedEpsilon ->
                String.format(java.util.Locale.US, "%.2fx", speedPitch.speed)
            abs(speedPitch.effectiveSemitones) >= SemitoneEpsilon ->
                String.format(java.util.Locale.US, "%+.0f st", speedPitch.effectiveSemitones)
            reverb.isActivelyProcessing -> "Reverb"
            eqPreset != EqualizerPreset.FLAT_STUDIO -> eqPreset.label
            eqBandsDb.any { abs(it) >= BandEpsilon } || abs(bassDb) >= BandEpsilon || abs(trebleDb) >= BandEpsilon -> "EQ"
            else -> effects.effectLabels().firstOrNull()
        }

    fun stored(): StoredSound = StoredSound(
        speed = speedPitch.speed,
        pitchMode = speedPitch.pitchMode.name,
        independentPitchRatio = speedPitch.independentPitchRatio,
        reverbEnabled = reverb.enabled,
        reverbPreset = reverb.preset.name,
        wetDryMix = reverb.wetDryMix,
        roomSize = reverb.roomSize,
        decay = reverb.decay,
        damping = reverb.damping,
        eqPreset = eqPreset.name,
        eqBandsDb = eqBandsDb.joinToString(",")
    )

    companion object {
        /** 0.005x: half of the smallest step the speed buttons take. */
        const val SpeedEpsilon = 0.005f
        const val PitchEpsilon = 0.005f
        const val MixEpsilon = 0.01f
        const val BandEpsilon = 0.05f
        const val SemitoneEpsilon = 0.05f
    }
}

/** The stored row read back into the types the app works in. Anything unreadable falls back. */
fun StoredSound.snapshot(): SoundSnapshot {
    val mode = runCatching { PitchCorrectionMode.valueOf(pitchMode) }
        .getOrDefault(PitchCorrectionMode.TIME_STRETCH_PRESERVE_PITCH)
    val preset = runCatching { ReverbPreset.valueOf(reverbPreset) }.getOrDefault(ReverbPreset.OFF)
    val eq = runCatching { EqualizerPreset.valueOf(eqPreset) }.getOrDefault(EqualizerPreset.FLAT_STUDIO)
    // coerceIn lets NaN through, and "NaN" parses as a Float: a non-finite value falls back here
    // rather than reaching the recipe encoder, which refuses it.
    val bands = eqBandsDb.split(',')
        .mapNotNull { it.trim().toFloatOrNull()?.takeUnless(Float::isNaN)?.coerceIn(-12f, 12f) }
        .takeIf { it.size == eq.bandsDb.size }
        ?: eq.bandsDb
    return SoundSnapshot(
        speedPitch = SpeedPitchState(
            speed = if (speed.isNaN()) 1f else speed.coerceIn(0.80f, 2.00f),
            pitchMode = mode,
            independentPitchRatio = if (independentPitchRatio.isNaN()) 1f else independentPitchRatio.coerceIn(0.50f, 2.00f)
        ),
        reverb = ReverbState(
            enabled = reverbEnabled,
            preset = preset,
            wetDryMix = wetDryMix,
            roomSize = roomSize,
            decay = decay,
            damping = damping
        ).sanitized(),
        eqPreset = eq,
        eqBandsDb = bands
    )
}

/**
 * One frame of the slow slide from this sound into [target], at [fraction] of the way across.
 *
 * Tapping the strip does not switch the sound; it leans the song towards it, and this is the shape
 * of that lean. Everything continuous is simply mixed — the speed, the pitch, the reverb's wetness
 * and shape, each equalizer band. The two things that cannot be half-way are handled rather than
 * snapped:
 *
 * - **Pitch mode.** Between two sounds that use the same mode there is nothing to switch, so the
 *   mode is left alone and the numbers under it travel — which is also the only way the controls
 *   on screen never show a mode you did not choose. Only when the two ends disagree does the
 *   slide run in [PitchCorrectionMode.INDEPENDENT_SEMITONES] and travel along
 *   [SpeedPitchState.effectivePitch], the one number the engine actually hears; the real mode is
 *   then set at the end, when the ratio has arrived and setting it changes nothing audible.
 * - **Reverb.** A room cannot fade in while switched off, so it is switched on at the first frame
 *   and the target's preset taken straight away; only the mix climbs, from silence. Going the other
 *   way the mix falls to nothing and the reverb is switched off at the end, so the tail is never
 *   cut mid-decay. When both ends are rooms that are actually sounding, the preset is left alone
 *   until the slide lands: changing the algorithm under a size and tail that are still travelling
 *   is the jump this exists to avoid.
 *
 * At `fraction >= 1` this is exactly [target], so the slide always lands on the saved sound and
 * never near it.
 */
fun SoundSnapshot.blendTo(target: SoundSnapshot, fraction: Float): SoundSnapshot {
    val t = fraction.coerceIn(0f, 1f)
    if (t >= 1f) return target
    if (t <= 0f) return this
    val wantsReverb = target.reverb.isActivelyProcessing
    val hasReverb = reverb.isActivelyProcessing
    val blended = ReverbState(
        enabled = reverb.enabled || wantsReverb,
        // Off to on there is no room to keep, so the target's preset is taken at once. Between two
        // sounding rooms it is kept: switching from a cathedral to a small room on the first frame
        // put the engine in the small room while it still held the cathedral's size and seven
        // second tail, which is audibly the opposite of easing. t >= 1 returns target, so the
        // change arrives with everything else.
        preset = if (wantsReverb && !hasReverb) target.reverb.preset else reverb.preset,
        // A reverb that is off contributes no wetness to mix from, whatever its stored mix says.
        wetDryMix = mixFloat(
            if (hasReverb) reverb.wetDryMix else 0f,
            if (wantsReverb) target.reverb.wetDryMix else 0f,
            t
        ),
        roomSize = mixFloat(reverb.roomSize, target.reverb.roomSize, t),
        decay = mixFloat(reverb.decay, target.reverb.decay, t),
        damping = mixFloat(reverb.damping, target.reverb.damping, t)
    )
    val speed = mixFloat(speedPitch.speed, target.speedPitch.speed, t).coerceIn(0.80f, 2.00f)
    val sameMode = speedPitch.pitchMode == target.speedPitch.pitchMode
    return SoundSnapshot(
        speedPitch = if (sameMode) {
            SpeedPitchState(
                speed = speed,
                pitchMode = speedPitch.pitchMode,
                independentPitchRatio = mixFloat(
                    speedPitch.independentPitchRatio,
                    target.speedPitch.independentPitchRatio,
                    t
                ).coerceIn(0.50f, 2.00f)
            )
        } else {
            SpeedPitchState(
                speed = speed,
                pitchMode = PitchCorrectionMode.INDEPENDENT_SEMITONES,
                independentPitchRatio = mixFloat(
                    speedPitch.effectivePitch,
                    target.speedPitch.effectivePitch,
                    t
                ).coerceIn(0.50f, 2.00f)
            )
        },
        reverb = blended.sanitized(),
        eqPreset = target.eqPreset,
        eqBandsDb = mixBands(eqBandsDb, target.eqBandsDb, t),
        bassDb = mixFloat(bassDb, target.bassDb, t),
        trebleDb = mixFloat(trebleDb, target.trebleDb, t),
        effects = effects.blendTo(target.effects, t)
    )
}

/** Continuous parameters travel together; discrete switches happen halfway through the glide. */
fun RecipeSound.blendTo(target: RecipeSound, fraction: Float): RecipeSound {
    val t = fraction.coerceIn(0f, 1f)
    if (t <= 0f) return this
    if (t >= 1f) return target
    fun <T> step(from: T, to: T): T = if (t < .5f) from else to
    fun mix(from: Float, to: Float) = mixFloat(from, to, t)
    fun <T> effect(from: T?, to: T?, neutral: (T) -> T, blend: (T, T) -> T): T? {
        if (step(from, to) == null) return null
        val a = from ?: neutral(to!!)
        val b = to ?: neutral(from!!)
        return blend(a, b)
    }
    return RecipeSound(
        speed = if (speed == null && target.speed == null) null else mix(speed ?: 1f, target.speed ?: 1f),
        pitch = effect(pitch, target.pitch, { RecipePitch(SpeedPitchState().pitchMode, 1f) }) { a, b ->
            RecipePitch(step(a.mode, b.mode), mix(a.ratio, b.ratio))
        },
        // EQ resolves against the current listener curve; vinyl null returns to the global mode.
        eq = when { eq == null -> target.eq; target.eq == null -> eq; else ->
            RecipeEq(mixBands(eq.bandsDb, target.eq.bandsDb, t), mix(eq.bassDb, target.eq.bassDb), mix(eq.trebleDb, target.eq.trebleDb)) },
        vinyl = step(vinyl, target.vinyl),
        reverb = effect(reverb, target.reverb, { it.copy(enabled = false, wetDryMix = 0f) }) { a, b ->
            ReverbState(step(a.enabled, b.enabled), step(a.preset, b.preset), mix(a.wetDryMix, b.wetDryMix),
                mix(a.roomSize, b.roomSize), mix(a.decay, b.decay), mix(a.damping, b.damping))
        },
        filter = effect(filter, target.filter, { it.copy(mode = FilterMode.OFF) }) { a, b ->
            FilterSettings(step(a.mode, b.mode), mix(a.cutoffHz, b.cutoffHz), mix(a.resonance, b.resonance))
        },
        echo = effect(echo, target.echo, { it.copy(mix = 0f) }) { a, b ->
            val timing = step(a, b)
            EchoSettings(if (a.timeMs != null && b.timeMs != null) mix(a.timeMs, b.timeMs) else timing.timeMs,
                timing.division, mix(a.feedback, b.feedback), mix(a.mix, b.mix), step(a.pingPong, b.pingPong), mix(a.toneHz, b.toneHz))
        },
        movement = effect(movement, target.movement, { it.copy(kind = MovementKind.OFF, mix = 0f) }) { a, b ->
            MovementSettings(step(a.kind, b.kind), mix(a.rateHz, b.rateHz), mix(a.depth, b.depth), mix(a.mix, b.mix), mix(a.feedback, b.feedback))
        },
        pan8d = effect(pan8d, target.pan8d, { it.copy(depth = 0f) }) { a, b -> AutoPanSettings(mix(a.periodSec, b.periodSec), mix(a.depth, b.depth)) },
        width = if (width == null && target.width == null) null else mix(width ?: 1f, target.width ?: 1f),
        warmth = if (warmth == null && target.warmth == null) null else mix(warmth ?: 0f, target.warmth ?: 0f),
        lofi = effect(lofi, target.lofi, { it.copy(mix = 0f) }) { a, b ->
            LofiSettings(step(a.bits, b.bits), step(a.rateReduction, b.rateReduction), mix(a.mix, b.mix))
        },
        punch = if (punch == null && target.punch == null) null else mix(punch ?: 0f, target.punch ?: 0f)
    )
}

private fun RecipeSound.effectLabels(): List<String> = buildList {
    if (filter?.mode?.let { it != FilterMode.OFF } == true) add("Filter")
    if ((echo?.mix ?: 0f) >= SoundSnapshot.MixEpsilon) add("Echo")
    if (movement?.kind?.let { it != MovementKind.OFF } == true && (movement?.mix ?: 0f) >= SoundSnapshot.MixEpsilon) add("Movement")
    if ((pan8d?.depth ?: 0f) >= SoundSnapshot.MixEpsilon) add("8D pan")
    if (abs((width ?: 1f) - 1f) >= SoundSnapshot.MixEpsilon) add("Width")
    if ((warmth ?: 0f) >= SoundSnapshot.MixEpsilon) add("Warmth")
    if ((lofi?.mix ?: 0f) >= SoundSnapshot.MixEpsilon) add("Lo-fi")
    if ((punch ?: 0f) >= SoundSnapshot.MixEpsilon) add("Punch")
    if (vinyl != null && vinyl != VinylMode.OFF) add("Vinyl")
}

private fun mixFloat(from: Float, to: Float, t: Float): Float = from + (to - from) * t

/**
 * Bands mix one for one. Two curves of different lengths have nothing to mix, so the target's
 * curve is taken as it is rather than half of a curve that does not fit.
 */
private fun mixBands(from: List<Float>, to: List<Float>, t: Float): List<Float> =
    if (from.size != to.size) to else to.indices.map { mixFloat(from[it], to[it], t) }

/**
 * Eased travel across the slide: still at both ends, quickest in the middle.
 *
 * A straight ramp is audible as two corners — the moment the song starts bending and the moment it
 * stops. Smoothstep has no corners, which is what makes the change feel like the song doing it
 * rather than a setting being moved.
 */
fun soundGlideEase(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

val SoundProfile.snapshot: SoundSnapshot get() = sound.sound.toSnapshot(SoundSnapshot())

val PlayHistoryEntry.snapshot: SoundSnapshot get() = sound.sound.toSnapshot(SoundSnapshot())

/** This play did something to the sound, so it is worth marking in the history. */
val PlayHistoryEntry.adjusted: Boolean get() = !snapshot.isNeutral

fun soundProfileOf(
    serverId: Long,
    scope: SoundProfileScope,
    scopeId: String,
    snapshot: SoundSnapshot,
    updatedAt: Long,
    name: String? = null,
    moments: List<Moment> = emptyList()
): SoundProfile = SoundProfile(
    serverId = serverId,
    scope = scope.name,
    scopeId = scopeId,
    recipe = RecipeCodec.encode(SoundRecipe(
        id = legacyRecipeId("profile:$serverId:${scope.name}:$scopeId"),
        sound = snapshot.toRecipeSound(includeEq = snapshot.eqBandsDb.any { it != 0f } || snapshot.bassDb != 0f || snapshot.trebleDb != 0f),
        moments = moments
    )),
    name = name,
    updatedAt = updatedAt
)

/** A song as it was played: the track, and what the sound was doing at the time. */
data class PlayedSound(
    val playedAt: Long,
    val track: SubsonicTrack,
    val snapshot: SoundSnapshot,
    /** The song had a saved profile when it played. */
    val hadProfile: Boolean
) {
    /** The short word for the ribbon across the cover; null when nothing was changed. */
    val ribbon: String? get() = snapshot.ribbon
}

/**
 * The play history as the Home card shows it: newest first, one row per song, and only songs the
 * library still holds. [adjustedOnly] keeps the plays that actually did something to the sound,
 * which is what the card is for.
 */
fun playedSounds(
    history: List<PlayHistoryEntry>,
    tracks: List<SubsonicTrack>,
    limit: Int = 12,
    adjustedOnly: Boolean = true
): List<PlayedSound> {
    if (history.isEmpty() || tracks.isEmpty()) return emptyList()
    val byId = tracks.associateBy { it.id }
    val seen = HashSet<String>()
    val out = ArrayList<PlayedSound>(limit)
    for (entry in history.sortedByDescending { it.playedAt }) {
        if (out.size >= limit) break
        if (!seen.add(entry.trackId)) continue
        val track = byId[entry.trackId] ?: continue
        if (track.serverId != entry.serverId) continue
        val snapshot = entry.snapshot
        if (adjustedOnly && snapshot.isNeutral) continue
        out += PlayedSound(entry.playedAt, track, snapshot, entry.hadProfile)
    }
    return out
}

/** A saved sound with the song or album it belongs to, ready to list. */
data class SavedSound(
    val profile: SoundProfile,
    val title: String,
    val subtitle: String,
    val coverArtUrl: String,
    val seedHex: String,
    val accentHex: String,
    val artStyleIndex: Int,
    /** The song to play when this row is tapped; null for an album whose songs are gone. */
    val track: SubsonicTrack?
) {
    val snapshot: SoundSnapshot get() = profile.snapshot
    val isAlbum: Boolean get() = profile.scope == SoundProfileScope.ALBUM.name
}

/**
 * Saved sounds matched to the songs and albums they belong to, newest first. A profile whose song
 * or album has left the library is dropped from the list rather than shown as an empty row; the
 * row itself stays in the database until it is forgotten.
 */
fun savedSounds(
    profiles: List<SoundProfile>,
    tracks: List<SubsonicTrack>,
    albums: List<SubsonicAlbum>
): List<SavedSound> {
    if (profiles.isEmpty()) return emptyList()
    val trackById = tracks.associateBy { it.id }
    val albumById = albums.associateBy { it.id }
    val firstTrackOfAlbum = tracks.groupBy { it.albumId }
    return profiles.sortedByDescending { it.updatedAt }.mapNotNull { profile ->
        when (profile.scope) {
            SoundProfileScope.ALBUM.name -> {
                val album = albumById[profile.scopeId] ?: return@mapNotNull null
                SavedSound(
                    profile = profile,
                    title = album.name,
                    subtitle = album.artist,
                    coverArtUrl = album.coverArtUrl,
                    seedHex = album.paletteSeedHex,
                    accentHex = album.accentHex,
                    artStyleIndex = album.artStyleIndex,
                    track = firstTrackOfAlbum[album.id]?.minByOrNull { it.trackNumber }
                )
            }
            else -> {
                val track = trackById[profile.scopeId] ?: return@mapNotNull null
                SavedSound(
                    profile = profile,
                    title = track.title,
                    subtitle = track.artist,
                    coverArtUrl = track.coverArtUrl,
                    seedHex = track.paletteSeedHex,
                    accentHex = track.accentHex,
                    artStyleIndex = track.artStyleIndex,
                    track = track
                )
            }
        }
    }
}
