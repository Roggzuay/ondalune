package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.lyrics.SearchableLyrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Searching lyrics, including the two faults the old search had: it matched LRC timestamps as if
 * they were words, and it compared punctuation and accents literally.
 */
class SearchableLyricsTest {
    @Test
    fun `mixed timed and untimed lyric lines are both searchable`() {
        val raw = "[ar:Artist]\n[00:01.00]First verse\nUntimed chorus"
        assertEquals("First verse\nUntimed chorus", SearchableLyrics.plainText(raw))
        assertEquals("Untimed chorus", SearchableLyrics.matchingLine(raw, "chorus"))
        assertNull(SearchableLyrics.matchingLine(raw, "artist"))
    }

    @Test
    fun `non Latin lyrics remain searchable`() {
        assertEquals("يا حبيبي", SearchableLyrics.matchingLine("[00:12.34]يا حبيبي", "حبيبي"))
        assertEquals("夜空中的星", SearchableLyrics.matchingLine("夜空中的星", "夜空中"))
        assertTrue(SearchableLyrics.isSearchable("حبيبي"))
    }


    private val synced = """
        [ar:Signal Hill Brass]
        [ti:Processional]
        [00:12.34]I don't stop at the harbour light
        [00:18.00]Café lights along the quay
        [00:24.12]
        [00:30.55]And we carry on
    """.trimIndent()

    private val plain = """
        I don't stop at the harbour light
        Café lights along the quay

        And we carry on
    """.trimIndent()

    private val wordTimed = "[00:05.00]<00:05.00>Hold <00:05.40>the <00:05.90>line"

    // ---- plainText -------------------------------------------------------------------------

    @Test
    fun `synced lyrics keep their words and lose their timestamps`() {
        val text = SearchableLyrics.plainText(synced)
        assertTrue(text.contains("I don't stop at the harbour light"))
        assertFalse("a timestamp survived into the index", text.contains("00:12"))
        assertFalse(text.contains("["))
    }

    @Test
    fun `metadata tags are not indexed as lyrics`() {
        val text = SearchableLyrics.plainText(synced)
        assertFalse(text.contains("ar:"))
        assertFalse(text.contains("Signal Hill Brass"))
    }

    @Test
    fun `unsynced lyrics survive, which parseLrc alone would have dropped`() {
        val text = SearchableLyrics.plainText(plain)
        assertTrue(text.contains("I don't stop at the harbour light"))
        assertTrue(text.contains("And we carry on"))
    }

    @Test
    fun `per-word timing tags are stripped but the words stay joined`() {
        assertEquals("Hold the line", SearchableLyrics.plainText(wordTimed))
    }

    @Test
    fun `blank lines are dropped rather than indexed as empty`() {
        assertFalse(SearchableLyrics.plainText(synced).contains("\n\n"))
    }

    @Test
    fun `empty input gives empty output instead of throwing`() {
        assertEquals("", SearchableLyrics.plainText(""))
        assertEquals("", SearchableLyrics.plainText("   \n  \n"))
    }

    // ---- fold ------------------------------------------------------------------------------

    @Test
    fun `folding removes case, accents and punctuation`() {
        assertEquals("cafe lights", SearchableLyrics.fold("Café, lights!"))
        assertEquals("dont stop", SearchableLyrics.fold("Don't stop"))
        assertEquals("dont stop", SearchableLyrics.fold("Don’t   stop"))
    }

    @Test
    fun `folding collapses runs of whitespace`() {
        assertEquals("a b c", SearchableLyrics.fold("  a\t\tb \n c  "))
    }

    // ---- the timestamp bug -------------------------------------------------------------------

    @Test
    fun `a bare number no longer matches a timestamp`() {
        assertNull("'12' matched the [00:12.34] tag", SearchableLyrics.matchingLine(synced, "12"))
        assertNull(SearchableLyrics.matchingLine(synced, "00:12"))
    }

    // ---- matchingLine ------------------------------------------------------------------------

    @Test
    fun `a phrase from the middle of a song finds its line`() {
        assertEquals(
            "I don't stop at the harbour light",
            SearchableLyrics.matchingLine(synced, "harbour light")
        )
    }

    @Test
    fun `the line comes back with its own punctuation, not folded`() {
        val line = SearchableLyrics.matchingLine(synced, "dont stop")
        assertEquals("I don't stop at the harbour light", line)
    }

    @Test
    fun `an accented word is found by its unaccented spelling and the reverse`() {
        assertEquals("Café lights along the quay", SearchableLyrics.matchingLine(synced, "cafe lights"))
        assertEquals("Café lights along the quay", SearchableLyrics.matchingLine(plain, "café"))
    }

    @Test
    fun `matching works the same on unsynced lyrics`() {
        assertEquals("And we carry on", SearchableLyrics.matchingLine(plain, "carry on"))
    }

    @Test
    fun `a query shorter than the floor matches nothing`() {
        assertNull(SearchableLyrics.matchingLine(synced, "we"))
        assertNull(SearchableLyrics.matchingLine(synced, "a"))
        assertNull(SearchableLyrics.matchingLine(synced, ""))
    }

    @Test
    fun `punctuation-only and whitespace-only queries match nothing`() {
        assertNull(SearchableLyrics.matchingLine(synced, "!!!"))
        assertNull(SearchableLyrics.matchingLine(synced, "   "))
    }

    @Test
    fun `a phrase that is not in the song matches nothing`() {
        assertNull(SearchableLyrics.matchingLine(synced, "never sung here"))
    }

    @Test
    fun `the first matching line wins when several match`() {
        val repeated = "[00:01.00]carry on my friend\n[00:05.00]carry on again"
        assertEquals("carry on my friend", SearchableLyrics.matchingLine(repeated, "carry on"))
    }

    // ---- isSearchable ------------------------------------------------------------------------

    @Test
    fun `isSearchable follows the folded length, not the raw one`() {
        assertTrue(SearchableLyrics.isSearchable("quay"))
        assertTrue(SearchableLyrics.isSearchable("don't"))
        assertFalse(SearchableLyrics.isSearchable("'\"'"))
        assertFalse(SearchableLyrics.isSearchable("ab"))
        assertFalse(SearchableLyrics.isSearchable(""))
    }
}
