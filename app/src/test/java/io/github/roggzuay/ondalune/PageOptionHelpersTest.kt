package io.github.roggzuay.ondalune

import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.data.model.LibraryOptions
import io.github.roggzuay.ondalune.data.model.LibraryShortcut
import io.github.roggzuay.ondalune.data.model.ListOptions
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.data.model.RowDetail
import io.github.roggzuay.ondalune.data.model.SubsonicTrack
import io.github.roggzuay.ondalune.data.model.SwipeAction
import io.github.roggzuay.ondalune.data.model.TapAction
import io.github.roggzuay.ondalune.ui.components.TrackActions
import io.github.roggzuay.ondalune.ui.components.barAlpha
import io.github.roggzuay.ondalune.ui.components.barBlur
import io.github.roggzuay.ondalune.ui.components.byline
import io.github.roggzuay.ondalune.ui.components.fact
import io.github.roggzuay.ondalune.ui.components.facts
import io.github.roggzuay.ondalune.ui.components.pageVeil
import io.github.roggzuay.ondalune.ui.components.pagesInLibrary
import io.github.roggzuay.ondalune.ui.components.run
import io.github.roggzuay.ondalune.ui.components.shortcuts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class PageOptionHelpersTest {
    private val song = SubsonicTrack(
        id = "s1", serverId = 1, title = "Blue Monday", artist = "New Order", artistId = "a1", album = "Substance", albumId = "al1",
        durationSec = 449, bitRate = 1000, suffix = "FLAC", trackNumber = 4, year = 1983, genre = "Synth-pop", bpm = 130, musicalKey = "Dm", playCount = 12
    )
    private val bare = song.copy(artist = " ", album = "", trackNumber = 0, year = 0, genre = " ", bpm = 0, musicalKey = "")

    /** Records the name of every action called. */
    private val calls = mutableListOf<String>()
    private val actions = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(TrackActions::class.java)) { _, method, _ -> calls += method.name; null } as TrackActions

    @Test fun everyFactSaysWhatTheSongHasAndNothingElse() {
        val full = RowDetail.entries.associateWith { song.fact(it) }
        assertNull(full[RowDetail.NONE])
        assertEquals("7:29", full[RowDetail.DURATION])
        assertEquals("12 plays", full[RowDetail.PLAYS])
        assertEquals(listOf("1983", "Synth-pop", "130 BPM", "Dm", "Track 4", "Substance"),
            listOf(RowDetail.YEAR, RowDetail.GENRE, RowDetail.BPM, RowDetail.KEY, RowDetail.TRACK_NUMBER, RowDetail.ALBUM).map { full[it] })
        for (detail in listOf(RowDetail.YEAR, RowDetail.GENRE, RowDetail.BPM, RowDetail.KEY, RowDetail.TRACK_NUMBER, RowDetail.ALBUM)) assertNull("$detail", bare.fact(detail))
    }

    @Test fun noPairOfDetailsLeavesAStraySeparatorOrRepeats() {
        for (track in listOf(song, bare)) for (a in RowDetail.entries) for (b in RowDetail.entries) for (lines in 1..3) for (compact in listOf(true, false)) {
            val options = ListOptions(lines = lines, detail = a, secondDetail = b)
            for (text in listOf(track.facts(options), track.byline(options, compact))) {
                val parts = if (text.isEmpty()) emptyList() else text.split(" • ")
                assertTrue("'$text'", parts.none { it.isBlank() } && parts.distinct() == parts)
            }
        }
    }

    @Test fun theAlbumIsNamedOnceInARow() {
        assertEquals("New Order • Substance", song.byline(ListOptions(), compact = false))
        assertEquals("New Order", song.byline(ListOptions(detail = RowDetail.ALBUM), compact = false))
        assertEquals("with no third line it stays", "New Order • Substance", song.byline(ListOptions(lines = 2, detail = RowDetail.ALBUM), compact = false))
        assertEquals("New Order • 7:29", song.byline(ListOptions(), compact = true))
    }

    @Test fun libraryShowsChosenTabsInOrderThenPagesTheBarLeftOut() {
        val bar = NavigationLayout.Default
        val chosen = listOf(LibraryShortcut.SONGS, LibraryShortcut.ALBUMS)
        val homeless = bar.pagesInLibrary().map { page -> LibraryShortcut.entries.first { it.key == page.id } }
        assertEquals((chosen + homeless).distinct(), LibraryOptions(tabs = chosen).shortcuts(bar))
        assertEquals(LibraryShortcut.ALBUMS, LibraryOptions(tabs = listOf(LibraryShortcut.ARTISTS)).shortcuts(bar).first())
        val small = NavigationLayout(listOf("home", "library", "settings")).sanitized()
        val all = LibraryOptions().shortcuts(small)
        for (page in small.pagesInLibrary()) assertTrue(page.id, all.any { it.key == page.id })
        assertEquals(all.distinct(), all)
    }

    @Test fun tapsDoWhatWasChosen() {
        var played = 0; var opened = 0
        for (tap in TapAction.entries) tap.run(song, actions, { played++ }, { opened++ })
        assertEquals(1 to 1, played to opened)
        assertEquals(listOf("playNext", "addToQueue"), calls)
        for (tap in TapAction.entries) tap.run(song, null, { played++ }, { opened++ })
        assertEquals("with no queue to add to, a tap plays", 5 to 1, played to opened)
    }

    @Test fun swipesDoWhatWasChosenAndNeverDownloadTwice() {
        var hearts = 0
        for (swipe in SwipeAction.entries) swipe.run(song, actions, saved = false) { hearts++ }
        assertEquals(1, hearts)
        assertEquals(listOf("playNext", "addToQueue", "download"), calls)
        calls.clear()
        SwipeAction.DOWNLOAD.run(song, actions, saved = true) { hearts++ }
        assertTrue(calls.isEmpty())
    }

    @Test fun barGlassRunsFromSolidThroughTheUsualToClear() {
        assertEquals(1f, barAlpha(0.6f, 0), 0.001f)
        assertEquals(0.6f, barAlpha(0.6f, 40), 0.001f)
        assertEquals(0f, barAlpha(0.6f, 100), 0.001f)
        val steps = (0..100).map { barAlpha(0.6f, it) }
        assertEquals(steps.sortedDescending(), steps)
        assertEquals(20.dp, barBlur(20.dp, 40))
        assertTrue("some blur always stays", barBlur(20.dp, 100) > 6.dp)
        assertEquals(barAlpha(0.6f, 100), barAlpha(0.6f, 900), 0f)
    }

    @Test fun dimKeepsTheUsualInTheMiddleAndTheCoverInSight() {
        assertEquals(0.5f, pageVeil(0.5f, 50), 0.001f)
        assertEquals(0.3f, pageVeil(0.5f, 0), 0.001f)
        assertEquals(0.94f, pageVeil(0.5f, 100), 0.001f)
        val steps = (0..100).map { pageVeil(0.5f, it) }
        assertEquals(steps.sorted(), steps)
    }
}
