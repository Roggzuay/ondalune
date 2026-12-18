package io.github.roggzuay.ondalune

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.roggzuay.ondalune.ui.screens.appearance.sheetBodyLimit
import org.junit.Assert.assertEquals
import org.junit.Test

/** How tall a customize sheet's body may grow before it would reach the status bar. */
class SheetBodyLimitTest {
    private val phone = Density(3f)

    @Test fun aPhoneLeavesTheBarsAndTheHandleOut() {
        // 2400 px tall, 72 px status bar, 63 px gesture bar: 2265 px = 755 dp, less 48 dp handle and 8 dp gap.
        assertEquals(699.dp, sheetBodyLimit(windowPx = 2400, topPx = 72, bottomPx = 63, density = phone))
    }

    @Test fun withNoBarsOnlyTheHandleAndGapAreTakenOff() {
        assertEquals(744.dp, sheetBodyLimit(windowPx = 2400, topPx = 0, bottomPx = 0, density = phone))
    }

    @Test fun densityChangesThePixelsNotTheRoomForTheHandle() {
        assertEquals(1144.dp, sheetBodyLimit(windowPx = 2400, topPx = 0, bottomPx = 0, density = Density(2f)))
    }

    @Test fun aWindowWithNoHeightYetSetsNoLimit() {
        assertEquals(Dp.Infinity, sheetBodyLimit(windowPx = 0, topPx = 72, bottomPx = 63, density = phone))
    }

    @Test fun aWindowSmallerThanTheBarsGivesNoRoomRatherThanLessThanNone() {
        assertEquals(0.dp, sheetBodyLimit(windowPx = 120, topPx = 72, bottomPx = 63, density = phone))
    }
}
