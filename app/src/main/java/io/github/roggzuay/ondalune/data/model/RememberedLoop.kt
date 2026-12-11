package io.github.roggzuay.ondalune.data.model

import androidx.room.Entity
import io.github.roggzuay.ondalune.data.local.OndaluneDao
import io.github.roggzuay.ondalune.data.recipe.Moment
import io.github.roggzuay.ondalune.data.recipe.RecipeCodec
import io.github.roggzuay.ondalune.data.recipe.RecipeResult
import io.github.roggzuay.ondalune.data.recipe.SoundRecipe

/**
 * A stretch of one song the listener asked to hear again every time that song plays.
 *
 * Kept apart from sound profiles on purpose: a loop must never change the listener's sound, so it
 * lives in a table of its own and a profile is never created or touched by remembering one.
 * Forgetting one is the exception: it also leaves the song's own profile, which may hold a copy
 * (see [forgetRememberedLoop]).
 *
 * The song is named by [serverId] and [trackId], the same pair a track-scoped [SoundProfile] uses
 * (`serverId`, `scopeId`): a track id is only unique within one server, so two servers can both
 * have a song "1234" and a loop kept for one must never play over the other.
 * Both [atMs] and [lengthMs] are song time, resolved to milliseconds when the loop is remembered,
 * so playing it back never depends on the song's tempo being known. [repeats] is the total number
 * of plays of the stretch, the first included.
 */
@Entity(tableName = "remembered_loop", primaryKeys = ["serverId", "trackId", "atMs"])
data class RememberedLoop(
    val serverId: Long,
    val trackId: String,
    val atMs: Long,
    val lengthMs: Long,
    val repeats: Int
) {
    companion object {
        /** The most a song can keep: a recipe holds at most this many moments. */
        const val MaxPerTrack = RecipeCodec.MaxMoments
    }

    /** Whether the recipe format can hold this loop as a [Moment.Loop]. */
    internal val fitsRecipe: Boolean
        get() = atMs in 0L..RecipeMomentMaxAtMs && lengthMs in RecipeLoopMinMs..RecipeLoopMaxMs && repeats in 1..RecipeLoopMaxRepeats

    internal fun toMoment() = Moment.Loop(atMs = atMs, lengthMs = lengthMs, repeats = repeats)
}

// The recipe format's own ranges (see RecipeCodec's range table).
private const val RecipeMomentMaxAtMs = 36_000_000L
private const val RecipeLoopMinMs = 10L
private const val RecipeLoopMaxMs = 20_000L
private const val RecipeLoopMaxRepeats = 16

/**
 * Remembers [loop] unless the song already keeps [RememberedLoop.MaxPerTrack] others.
 *
 * Remembering the same start again replaces that row, so it still counts as within the cap.
 * Returns whether the loop was stored.
 */
suspend fun rememberLoopWithinCap(dao: OndaluneDao, loop: RememberedLoop): Boolean =
    dao.insertRememberedLoopWithinCap(loop, RememberedLoop.MaxPerTrack)

/**
 * Forgets the loop that starts at [atMs] in this song: its row goes, and so does the same loop in
 * the song's own saved sound.
 *
 * Saving a song's sound copies the loops it remembers into that profile, so deleting the row alone
 * left the copy there, and the next time the profile went on the "forgotten" loop played again.
 * Only loop moments at that start are dropped; the rest of the profile is left exactly as it was.
 */
suspend fun forgetRememberedLoop(dao: OndaluneDao, serverId: Long, trackId: String, atMs: Long) {
    dao.deleteRememberedLoop(serverId, trackId, atMs)
    val profile = dao.findSoundProfile(serverId, SoundProfileScope.TRACK.name, trackId) ?: return
    val recipe = (RecipeCodec.decode(profile.recipe) as? RecipeResult.Ok)?.recipe ?: return
    val kept = recipe.moments.filterNot { it is Moment.Loop && it.atMs == atMs }
    if (kept.size == recipe.moments.size) return
    dao.upsertSoundProfile(profile.copy(recipe = RecipeCodec.encode(recipe.copy(moments = kept))))
}

/**
 * These loops as loop moments, in song order, at most [room] of them. Anything outside the ranges
 * the recipe format accepts is left out so a recipe holding the result still reads back.
 */
fun List<RememberedLoop>.asMoments(room: Int = RecipeCodec.MaxMoments): List<Moment> =
    asSequence().filter { it.fitsRecipe }.sortedBy { it.atMs }.take(room.coerceAtLeast(0)).map { it.toMoment() }.toList()

/** This recipe with [loops] appended after the moments it already has, within the recipe's limit. */
fun SoundRecipe.withRememberedLoops(loops: List<RememberedLoop>): SoundRecipe {
    val extra = loops.asMoments(RecipeCodec.MaxMoments - moments.size)
    return if (extra.isEmpty()) this else copy(moments = moments + extra)
}
