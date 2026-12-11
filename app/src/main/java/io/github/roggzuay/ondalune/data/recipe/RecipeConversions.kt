package io.github.roggzuay.ondalune.data.recipe

import io.github.roggzuay.ondalune.data.model.EqualizerPreset
import io.github.roggzuay.ondalune.data.model.ReverbState
import io.github.roggzuay.ondalune.data.model.SoundSnapshot
import io.github.roggzuay.ondalune.data.model.SpeedPitchState
import io.github.roggzuay.ondalune.data.model.StoredSound
import io.github.roggzuay.ondalune.data.model.snapshot
import java.util.UUID

/** One conversion for the Room migration and old backup files. */
fun StoredSound.toRecipe(id: String): SoundRecipe {
    val snapshot = snapshot()
    return SoundRecipe(id = id, sound = snapshot.toRecipeSound(includeEq = snapshot.eqBandsDb.any { it != 0f }))
}

fun SoundSnapshot.toRecipeSound(includeEq: Boolean): RecipeSound = effects.copy(
    speed = speedPitch.speed,
    pitch = RecipePitch(speedPitch.pitchMode, speedPitch.independentPitchRatio),
    eq = if (includeEq) RecipeEq(eqBandsDb, bassDb, trebleDb) else null,
    reverb = reverb.takeIf { it.isActivelyProcessing }
)

/** Resolve omissions against the listener only at the point of applying a recipe. */
fun RecipeSound.toSnapshot(listener: SoundSnapshot): SoundSnapshot = SoundSnapshot(
    speedPitch = SpeedPitchState(
        speed = speed ?: 1f,
        pitchMode = pitch?.mode ?: SpeedPitchState().pitchMode,
        independentPitchRatio = pitch?.ratio ?: 1f
    ),
    reverb = reverb ?: ReverbState(),
    // A curve that matches no preset keeps the listener's label: calling it Flat relabelled a
    // hand-tweaked curve every time an effect moved.
    eqPreset = eq?.let { settings ->
        EqualizerPreset.entries.firstOrNull { it.bandsDb == settings.bandsDb }
    } ?: listener.eqPreset,
    eqBandsDb = eq?.bandsDb ?: listener.eqBandsDb,
    bassDb = eq?.bassDb ?: listener.bassDb,
    trebleDb = eq?.trebleDb ?: listener.trebleDb,
    // Vinyl remains an optional override; the engine resolves null against global customization.
    effects = copy(speed = null, pitch = null, eq = null, reverb = null)
)

/** A stable, codec-safe id even when old source identifiers contain URLs or punctuation. */
fun legacyRecipeId(key: String): String = UUID.nameUUIDFromBytes(key.toByteArray(Charsets.UTF_8)).toString()
