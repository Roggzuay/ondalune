package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.data.look.PageOptionFields
import io.github.roggzuay.ondalune.data.model.LibraryOptions
import io.github.roggzuay.ondalune.data.model.PageOptions
import io.github.roggzuay.ondalune.data.model.SidePanel
import io.github.roggzuay.ondalune.data.model.TabletDesk
import io.github.roggzuay.ondalune.data.model.TabletOptions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TabletDeskTest {
    private val queue = TabletOptions(panel = SidePanel.QUEUE, panelWidth = 340)

    @Test fun thePanelLeavesThePageItsRoom() {
        assertTrue(queue.panelFits(1280f, 232f))
        assertTrue("exactly enough", queue.panelFits(232f + 340f + 480f, 232f))
        assertFalse("one short", queue.panelFits(232f + 340f + 479f, 232f))
        assertTrue("folding the sidebar makes room", queue.panelFits(960f, 88f))
        assertFalse("narrower than a tablet's layout", queue.panelFits(839f, 0f))
        assertFalse("none chosen", TabletOptions().panelFits(2000f, 0f))
    }

    @Test fun aDeskIsKnownUntilItIsChanged() {
        for (desk in TabletDesk.entries) {
            assertEquals(desk, TabletDesk.of(desk.options))
            assertEquals("folding is not a change", desk, TabletDesk.of(desk.options.copy(sidebarOpen = !desk.options.sidebarOpen)))
            assertNull(TabletDesk.of(desk.options.copy(splitWidth = 33)))
        }
        assertEquals("Classic is what a tablet always looked like", TabletOptions(), TabletDesk.CLASSIC.options)
        assertEquals(TabletDesk.entries.size, TabletDesk.entries.map { it.options }.distinct().size)
    }

    @Test fun everyDeskCanBeSavedAsItIs() {
        for (desk in TabletDesk.entries) {
            val pages = PageOptions(tablet = desk.options)
            assertEquals(desk.name, pages, PageOptionFields.decode(PageOptionFields.encode(pages)))
        }
    }

    @Test fun aWidthOutOfReachFallsBackAlone() {
        val read = PageOptionFields.decode("""{"tablet":{"panelWidth":9000,"sidebarWidth":20,"panel":"queue"}}""").tablet
        assertEquals(TabletOptions(panel = SidePanel.QUEUE), read)
    }

    @Test fun aTabletsTilesStandApartFromThePhones() {
        val phone = LibraryOptions(columnsPortrait = 5, columnsLandscape = 0)
        assertEquals("until it has its own", 5, TabletOptions().tiles(landscape = false, library = phone))
        assertEquals(0, TabletOptions().tiles(landscape = true, library = phone))
        assertEquals(8, TabletOptions(columnsPortrait = 8).tiles(landscape = false, library = phone))
        assertEquals("as many as fit", 0, TabletOptions(columnsPortrait = TabletOptions.AutomaticTiles).tiles(landscape = false, library = phone))
        val kept = PageOptions(tablet = TabletOptions(columnsPortrait = TabletOptions.AutomaticTiles))
        assertEquals(kept, PageOptionFields.decode(PageOptionFields.encode(kept)))
    }
}
