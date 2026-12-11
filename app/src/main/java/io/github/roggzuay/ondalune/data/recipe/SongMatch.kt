package io.github.roggzuay.ondalune.data.recipe

import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import java.text.Normalizer
import java.util.Locale
import kotlin.math.abs

private val combiningMarks = Regex("\\p{M}+")
private val whitespace = Regex("\\s+")
private val remasterSuffix = Regex("\\s*(?:\\([^()]*remaster[^()]*\\)|\\[[^\\[\\]]*remaster[^\\[\\]]*\\]|\\s+-\\s+.*remaster.*)$")

fun normalizeForMatch(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD)
    .replace(combiningMarks, "")
    .lowercase(Locale.ROOT)
    .replace(whitespace, " ")
    .trim()
    .replace(remasterSuffix, "")
    .trim()

fun MadeOn.matches(track: SubsonicTrack): Boolean {
    if (!musicBrainzId.isNullOrBlank() && musicBrainzId.equals(track.musicBrainzId, ignoreCase = true)) return true
    val normalizedTitle = normalizeForMatch(title)
    val normalizedArtist = normalizeForMatch(artist)
    return normalizedTitle.isNotEmpty() && normalizedArtist.isNotEmpty() && durationMs > 0 && track.durationSec > 0 &&
        normalizedTitle == normalizeForMatch(track.title) && normalizedArtist == normalizeForMatch(track.artist) &&
        abs(durationMs - track.durationSec * 1000L) <= 2_000L
}
