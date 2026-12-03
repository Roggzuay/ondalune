package io.github.roggzuay.ondalune.ytm

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Fixtures are real public YouTube Music responses (Nov 2026), trimmed. No account involved. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InnerTubeParserTest {

    private fun fixture(name: String) = JSONObject(javaClass.classLoader!!.getResource("ytm/$name")!!.readText())

    @Test
    fun `first playlist page gives its songs and the next page token`() {
        val page = InnerTubeParser.songPage(fixture("playlist_page1.json"))
        assertEquals(listOf("IwOfCgkyEj0", "eUpb-ALfUzc", "rAn-AWXtHv0"), page.songs.map { it.videoId })
        assertNotNull(page.continuation)
        val imagine = page.songs[2]
        assertEquals("Imagine", imagine.title)
        assertEquals("John Lennon", imagine.artist)
        assertEquals("Imagine", imagine.album)
        assertTrue(imagine.albumId!!.startsWith("MPREb_"))
        assertEquals(188, imagine.durationSec)
    }

    @Test
    fun `a song without an album link has no album`() {
        val first = InnerTubeParser.songPage(fixture("playlist_page1.json")).songs[0]
        assertEquals("Like a Rolling Stone (Official Audio)", first.title)
        assertEquals("Bob Dylan", first.artist)
        assertNull(first.album)
        assertNull(first.albumId)
        assertEquals(360, first.durationSec)
        assertNotNull(first.artistId)
    }

    @Test
    fun `last continuation page has songs and no further token`() {
        val page = InnerTubeParser.songPage(fixture("playlist_page2.json"))
        assertEquals(listOf("Fortunate Son", "Crazy"), page.songs.map { it.title })
        assertNull(page.continuation)
    }

    @Test
    fun `several linked artists are joined in order`() {
        val crazy = InnerTubeParser.songPage(fixture("playlist_page2.json")).songs[1]
        assertEquals("Gnarls Barkley, CeeLo Green, Danger Mouse", crazy.artist)
        assertEquals("St. Elsewhere", crazy.album)
    }

    @Test
    fun `google image thumbnails are asked for at 544px`() {
        val thumbs = InnerTubeParser.songPage(fixture("playlist_page1.json")).songs.mapNotNull { it.thumbnailUrl }
        assertEquals(3, thumbs.size)
        thumbs.filter { "googleusercontent" in it }.forEach { assertTrue(it, it.endsWith("=w544-h544-l90-rj")) }
    }

    @Test
    fun `a response without a song shelf gives an empty last page`() {
        val page = InnerTubeParser.songPage(JSONObject("""{"contents":{}}"""))
        assertTrue(page.songs.isEmpty())
        assertNull(page.continuation)
    }

    @Test
    fun `a row without a video id is skipped`() {
        val row = JSONObject("""{"flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Gone"}]}}}]}""")
        assertNull(InnerTubeParser.song(row))
    }

    @Test
    fun `a row without columns is skipped`() {
        assertNull(InnerTubeParser.song(JSONObject("""{"playlistItemData":{"videoId":"abc"}}""")))
    }

    @Test
    fun `playlist cards keep playlists and drop albums`() {
        val lists = InnerTubeParser.playlists(fixture("home_carousels.json"))
        assertEquals(5, lists.size)
        assertTrue(lists.none { it.id.startsWith("VL") || it.id.startsWith("MPREb") })
        val pop = lists.single { it.title == "Pop Motivation" }
        assertEquals("RDCLAK5uy_mlCByo5eM1tLBhUdMyn2GphTXICCM_W1w", pop.id)
        assertTrue(pop.thumbnailUrl!!.endsWith("=w544-h544-l90-rj"))
    }

    @Test
    fun `playlist song count is read from the subtitle`() {
        val card = JSONObject(
            """{"x":{"musicTwoRowItemRenderer":{"title":{"runs":[{"text":"Mine"}]},
              "subtitle":{"runs":[{"text":"Playlist"},{"text":" • "},{"text":"1,204 songs"}]},
              "navigationEndpoint":{"browseEndpoint":{"browseId":"VLPLmine"}}}}}"""
        )
        assertEquals(YtmPlaylistRef("PLmine", "Mine", 1204, null), InnerTubeParser.playlists(card).single())
    }

    @Test
    fun `the new playlist card is not a playlist`() {
        val card = JSONObject("""{"musicTwoRowItemRenderer":{"title":{"runs":[{"text":"New playlist"}]},"navigationEndpoint":{"createPlaylistEndpoint":{}}}}""")
        assertTrue(InnerTubeParser.playlists(JSONObject().put("x", card)).isEmpty())
    }

    @Test
    fun `logged in is read from the tracking params`() {
        assertTrue(InnerTubeParser.isLoggedIn(fixture("playlist_page1.json")))
        assertFalse(InnerTubeParser.isLoggedIn(fixture("playlist_page2.json")))
        assertFalse(InnerTubeParser.isLoggedIn(fixture("home_carousels.json")))
    }

    @Test
    fun `durations parse minutes and hours and reject other text`() {
        assertEquals(185, InnerTubeParser.parseDuration("3:05"))
        assertEquals(3723, InnerTubeParser.parseDuration("1:02:03"))
        assertEquals(0, InnerTubeParser.parseDuration("Song"))
        assertEquals(0, InnerTubeParser.parseDuration(""))
        assertEquals(0, InnerTubeParser.parseDuration("2019"))
    }

    @Test
    fun `thumbnail of nothing is null`() {
        assertNull(InnerTubeParser.bestThumbnail(null))
        assertNull(InnerTubeParser.bestThumbnail(JSONObject()))
    }

    @Test
    fun `every song reads all of history's dated shelves in order`() {
        val titles = InnerTubeParser.everySong(fixture("history.json")).map { it.title }
        assertEquals(listOf("Fortunate Son", "Crazy", "Like a Rolling Stone (Official Audio)", "(I Can't Get No) Satisfaction (Mono)", "Imagine"), titles)
        assertTrue(InnerTubeParser.everySong(JSONObject("{}")).isEmpty())
    }

    @Test
    fun `a songs search reads title, artist, album and the duration from the details column`() {
        val songs = InnerTubeParser.everySong(fixture("search_songs.json"))
        assertEquals(5, songs.size)
        val top = songs.first()
        assertEquals("rAn-AWXtHv0", top.videoId)
        assertEquals("Imagine", top.title)
        assertEquals("John Lennon", top.artist)
        assertEquals("Imagine", top.album)
        assertEquals("MPREb_gDaohH1B2Wz", top.albumId)
        assertEquals(188, top.durationSec)
        assertTrue(songs.all { it.durationSec > 0 && it.artist.isNotBlank() })
    }
}
