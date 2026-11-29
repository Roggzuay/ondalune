package io.github.roggzuay.ondalune.data.lyrics

import java.text.Normalizer

/**
 * Turning lyrics into something searchable, and finding the line a search matched.
 *
 * Two problems this solves that the old search had:
 *
 *  - **Timestamps were being searched.** `searchTracks` fed raw LRC straight into the matcher, so
 *    "12" matched `[00:12.34]` in every synced song in the library. Only the words are indexed now.
 *  - **Punctuation and accents blocked obvious matches.** "dont stop" found nothing in a song that
 *    says "Don't stop", and "cafe" missed "café". Both sides are folded before comparing.
 */
object SearchableLyrics {

    /**
     * Shorter queries than this are not run against lyrics.
     *
     * Without a floor, "a" and "love" return most of the library and bury the title and artist
     * matches that someone typing two letters is far more likely to want.
     */
    const val MinQueryLength = 3

    /** A whole-line metadata tag: `[ar:Artist]`, `[length:3:21]`. */
    private val MetaTag = Regex("""^\[[a-z]{2,}:[^]]*]$""", RegexOption.IGNORE_CASE)

    /** `[01:23.45]` */
    private val LineTimeTag = Regex("""\[\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?]""")

    /** `<01:23.45>`, used for per-word timing. */
    private val WordTimeTag = Regex("""<\d{1,3}:\d{1,2}(?:[.:]\d{1,3})?>""")

    private val Combining = Regex("""\p{Mn}+""")
    private val NonSearchable = Regex("""[^\p{L}\p{N}\s]""")
    private val Spaces = Regex("""\s+""")

    /**
     * The words of a lyric, one line per line, with every timing and metadata tag removed.
     *
     * Handles both shapes Ondalune stores: synced LRC, which [parseLrc] already understands, and
     * plain unsynced text, which it discards (it keeps only timestamped lines) and which therefore
     * has to be stripped here instead.
     */
    fun plainText(raw: String): String {
        if (raw.isBlank()) return ""
        val lines = raw.lineSequence()
            .map { it.trim() }
            .filterNot { MetaTag.matches(it) }
            .map { line ->
                parseLrc(line).firstOrNull()?.text
                    ?: WordTimeTag.replace(LineTimeTag.replace(line, ""), "").trim()
            }
        return lines.filter { it.isNotBlank() }.joinToString("\n")
    }

    /**
     * Folds a string down to what a search should compare: lower case, no accents, no punctuation,
     * single spaces. Apostrophes are dropped rather than spaced, so "dont" finds "don't".
     */
    fun fold(text: String): String {
        if (text.isEmpty()) return ""
        val withoutAccents = Combining.replace(Normalizer.normalize(text, Normalizer.Form.NFD), "")
        return NonSearchable
            .replace(withoutAccents.lowercase().replace('’', '\'').replace("'", ""), " ")
            .replace(Spaces, " ")
            .trim()
    }

    /** True when [query] is long enough to be worth running against lyrics at all. */
    fun isSearchable(query: String): Boolean = fold(query).length >= MinQueryLength

    /**
     * The first line of [raw] containing [query], in its own words and punctuation so it can be
     * shown as it was written, or null when nothing matches.
     */
    fun matchingLine(raw: String, query: String): String? {
        val needle = fold(query)
        if (needle.length < MinQueryLength) return null
        return plainText(raw)
            .lineSequence()
            .firstOrNull { fold(it).contains(needle) }
            ?.trim()
    }
}
