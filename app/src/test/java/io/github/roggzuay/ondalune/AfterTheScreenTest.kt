package io.github.roggzuay.ondalune

import io.github.roggzuay.ondalune.ui.viewmodel.afterTheScreen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** The widget and the notification follow a setting after the app's own screen has. */
@OptIn(ExperimentalCoroutinesApi::class)
class AfterTheScreenTest {
    @Test fun theFirstValueComesAtOnceAndAChangeWaits() = runTest {
        val settings = MutableStateFlow(0); val seen = mutableListOf<Int>()
        backgroundScope.launch { afterTheScreen(settings).collect(seen::add) }
        runCurrent(); assertEquals(listOf(0), seen)
        settings.value = 1
        runCurrent(); advanceTimeBy(200); assertEquals(listOf(0), seen)
        advanceTimeBy(150); assertEquals(listOf(0, 1), seen)
    }

    @Test fun aDraggedSliderArrivesOnceWithItsLastValue() = runTest {
        val settings = MutableStateFlow(0); val seen = mutableListOf<Int>()
        backgroundScope.launch { afterTheScreen(settings).collect(seen::add) }
        runCurrent()
        for (n in 1..20) { settings.value = n; advanceTimeBy(16) }
        assertEquals(listOf(0), seen)
        advanceTimeBy(400); assertEquals(listOf(0, 20), seen)
    }
}
