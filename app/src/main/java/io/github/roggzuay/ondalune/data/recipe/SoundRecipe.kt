package io.github.roggzuay.ondalune.data.recipe

import io.github.roggzuay.ondalune.data.model.PitchCorrectionMode
import io.github.roggzuay.ondalune.data.model.ReverbState
import io.github.roggzuay.ondalune.data.model.VinylMode

/**
 * A remix preset: a sound plus optional marks (moments) in one song. It is the one shape that storage, backup, files
 * and the gallery all share; [RecipeCodec] reads and writes its JSON.
 *
 * In a base [RecipeSound], a null effect means neutral (bypassed), except [RecipeSound.eq] and
 * [RecipeSound.vinyl], where null means "keep the listener's setting".
 */
data class SoundRecipe(
    val id: String,
    val name: String = "",
    val author: String = "",
    val description: String = "",
    /** ISO-8601 UTC, such as 2026-12-07T21:00:00Z. */
    val createdAt: String? = null,
    val madeOn: MadeOn? = null,
    val sound: RecipeSound = RecipeSound(),
    val moments: List<Moment> = emptyList()
)

/** The song the maker had on. Moments only play when the current song matches. */
data class MadeOn(
    val title: String,
    val artist: String,
    val album: String? = null,
    val durationMs: Long,
    val musicBrainzId: String? = null,
    /** The tempo the maker's beat lengths were based on. */
    val bpm: Float? = null
)

/**
 * One whole sound. In a base sound a null field is neutral (see [SoundRecipe]); in a [Moment.Change] a null field is
 * left unchanged. Every effect in here is complete: a recipe never carries half an effect.
 */
data class RecipeSound(
    val speed: Float? = null,
    val pitch: RecipePitch? = null,
    val eq: RecipeEq? = null,
    val vinyl: VinylMode? = null,
    val reverb: ReverbState? = null,
    val filter: FilterSettings? = null,
    val echo: EchoSettings? = null,
    val movement: MovementSettings? = null,
    val pan8d: AutoPanSettings? = null,
    val width: Float? = null,
    val warmth: Float? = null,
    val lofi: LofiSettings? = null,
    val punch: Float? = null
) {
    /** True when nothing is set. */
    val isEmpty: Boolean
        get() = this == RecipeSound()
}

data class RecipePitch(val mode: PitchCorrectionMode, val ratio: Float)

/** Five peaking bands plus a bass and a treble shelf, each in dB. */
data class RecipeEq(
    val bandsDb: List<Float>,
    val bassDb: Float = 0f,
    val trebleDb: Float = 0f
)

enum class FilterMode { OFF, LOW_PASS, HIGH_PASS }

data class FilterSettings(val mode: FilterMode, val cutoffHz: Float, val resonance: Float)

/** A tempo-locked echo time, for when the song's BPM is known. A bar is four beats. */
enum class EchoDivision(val beats: Float) {
    SIXTEENTH(0.25f),
    EIGHTH(0.5f),
    QUARTER(1f),
    HALF(2f),
    BAR(4f)
}

/** Exactly one of [timeMs] and [division] is set. */
data class EchoSettings(
    val timeMs: Float?,
    val division: EchoDivision?,
    val feedback: Float,
    val mix: Float,
    val pingPong: Boolean,
    val toneHz: Float
)

enum class MovementKind { OFF, CHORUS, FLANGER }

data class MovementSettings(
    val kind: MovementKind,
    val rateHz: Float,
    val depth: Float,
    val mix: Float,
    val feedback: Float
)

data class AutoPanSettings(val periodSec: Float, val depth: Float)

data class LofiSettings(val bits: Int, val rateReduction: Int, val mix: Float)

/** A mark in the song. [atMs] is song time: the position in the original track, before speed. */
sealed interface Moment {
    val atMs: Long

    /** Playback of this song starts here. */
    data class Start(override val atMs: Long) : Moment

    /** The song ends here. */
    data class End(override val atMs: Long, val fadeMs: Long) : Moment

    /** Exactly one of [lengthBeats] and [lengthMs] is set. */
    data class Loop(
        override val atMs: Long,
        val lengthBeats: Float? = null,
        val lengthMs: Long? = null,
        val repeats: Int
    ) : Moment

    /** Exactly one of [sliceBeats] and [sliceMs] is set. */
    data class Stutter(
        override val atMs: Long,
        val sliceBeats: Float? = null,
        val sliceMs: Long? = null,
        val holdMs: Long
    ) : Moment

    /** Sets the effects named in [set] (the rest stay as they are), gliding over [glideMs]. */
    data class Change(override val atMs: Long, val set: RecipeSound, val glideMs: Long) : Moment

    data class FadeIn(override val atMs: Long, val ms: Long) : Moment

    data class FadeOut(override val atMs: Long, val ms: Long) : Moment
}
