package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.ui.components.NavigationEntries
import io.github.roggzuay.ondalune.ui.components.entryFor
import io.github.roggzuay.ondalune.ui.components.pagesInLibrary
import org.junit.Assert.*
import org.junit.Test

class NavigationLayoutTest {
    private val homeInMiddle = NavigationLayout(listOf("favourites", "library", "home", "artists", "playlists"))

    @Test fun defaultsKeepTodaysCentres() {
        assertEquals(listOf(36f, 108f, 180f, 252f, 324f), NavigationLayout.Default.slots(360f).map { it.center })
    }

    @Test fun favouritesLeftHomeMiddlePlaylistsRightShareTheBarEvenly() {
        for (width in listOf(320f, 360f, 411f, 760f)) {
            val slots = homeInMiddle.slots(width)
            assertEquals(listOf("favourites", "library", "home", "artists", "playlists"), slots.map { it.id })
            assertEquals(width / 2f, slots.single { it.id == "home" }.center, .001f)
            slots.forEach { assertEquals(width / 5f, it.width, .001f) }
            assertEquals(0f, slots.first().left, 0f)
            assertEquals(width, slots.last().left + slots.last().width, .001f)
        }
        assertTrue(homeInMiddle.slots(0f).all { it.width == 0f })
        assertTrue(homeInMiddle.slots(Float.NaN).all { it.width == 0f })
    }

    @Test fun orderRoundTrips() {
        assertEquals("favourites;library;home;artists;playlists", homeInMiddle.encode())
        assertEquals(homeInMiddle, NavigationLayout.decode(homeInMiddle.encode()))
    }

    @Test fun olderSavedPositionsKeepTheirOrderAndLoseTheirGaps() {
        val old = NavigationLayout.decode("artists@0.0;home@0.0;favourites@0.8;library@1.0;playlists@1.0")
        assertEquals(listOf("artists", "home", "favourites", "library", "playlists"), old.ids)
        assertEquals("artists;home;favourites;library;playlists", old.encode())
    }

    @Test fun invalidAndFuturePreferencesFallBack() {
        for (value in listOf(null, "", "future", "home@NaN", "home@0;home@1", "future@0",
            "artists@0;home@0;favourites@Infinity;library@1;playlists@1", "artists@0;home@0;favourites@-1;library@1;playlists@1",
            "artists@0;home@0;favourites@2;library@1;playlists@1", "home@0;library;favourites@0.5;playlists@1;artists@1")) {
            assertEquals("invalid: $value", NavigationLayout.Default, NavigationLayout.decode(value))
        }
    }

    @Test fun damagedListsAreRepairedWithoutLosingHomeOrLibrary() {
        assertEquals(listOf("artists", "home", "library"), NavigationLayout(listOf("artists", "artists", "radio")).sanitized().ids)
        assertEquals(listOf("home", "library", "favourites"), NavigationLayout(listOf("home", "library")).sanitized().ids)
        val everything = NavigationLayout(NavigationLayout.Known.reversed()).sanitized().ids
        assertEquals(NavigationLayout.MaxShown, everything.size)
        assertTrue(everything.containsAll(NavigationLayout.Required))
        assertEquals(NavigationLayout.Default, NavigationLayout(emptyList()).sanitized())
    }

    @Test fun movingShiftsTheOnesBetweenAndClampsAtTheEnds() {
        assertEquals(listOf("artists", "home", "library", "favourites", "playlists"), NavigationLayout.Default.moved("artists", 0).ids)
        assertEquals(listOf("library", "favourites", "home", "playlists", "artists"), NavigationLayout.Default.moved("home", 2).ids)
        assertEquals("home", NavigationLayout.Default.moved("home", 99).ids.last())
        assertEquals("artists", NavigationLayout.Default.moved("artists", -4).ids.first())
        assertEquals(NavigationLayout.Default, NavigationLayout.Default.moved("radio", 0))
        var layout = NavigationLayout.Default
        for (step in 0 until 300) {
            layout = layout.moved(NavigationLayout.Default.ids[step % 5], (step * 7) % 9 - 2)
            assertEquals(layout, layout.sanitized())
            assertEquals(NavigationLayout.Default.ids.toSet(), layout.ids.toSet())
        }
    }

    @Test fun entriesCanBeAddedAndRemovedWithinLimits() {
        val six = NavigationLayout.Default.with("search")
        assertEquals("search", six.ids.last())
        assertFalse(six.canAdd("settings"))
        assertEquals(six, six.with("settings"))
        assertEquals(six, six.with("search"))
        for (required in NavigationLayout.Required) assertEquals(six, six.without(required))
        val three = six.without("search").without("artists").without("playlists")
        assertEquals(listOf("home", "library", "favourites"), three.ids)
        assertFalse(three.canRemove("favourites"))
        assertEquals(three, three.without("favourites"))
    }

    @Test fun everyPointOnTheBarBelongsToOneSlot() {
        assertEquals(0, NavigationLayout.indexAt(0f, 360f, 5))
        assertEquals(0, NavigationLayout.indexAt(71.9f, 360f, 5))
        assertEquals(1, NavigationLayout.indexAt(72f, 360f, 5))
        assertEquals(4, NavigationLayout.indexAt(360f, 360f, 5))
        assertEquals(0, NavigationLayout.indexAt(-50f, 360f, 5))
        assertEquals(4, NavigationLayout.indexAt(9000f, 360f, 5))
        assertEquals(0, NavigationLayout.indexAt(10f, 0f, 5))
        assertEquals(0, NavigationLayout.indexAt(Float.NaN, 360f, 5))
    }

    @Test fun pagesLeftOffTheBarAreListedInLibraryAndLightItUp() {
        val short = NavigationLayout(listOf("playlists", "home", "library"))
        assertEquals(listOf("favourites", "artists"), short.pagesInLibrary().map { it.id })
        assertEquals("library", short.entryFor("artists"))
        assertEquals("playlists", short.entryFor("playlists"))
        assertNull(short.entryFor("settings"))
        assertEquals("settings", short.with("settings").entryFor("settings"))
        assertTrue(NavigationLayout.Default.pagesInLibrary().isEmpty())
        assertEquals(NavigationLayout.Known.toSet(), NavigationEntries.keys)
    }
}
