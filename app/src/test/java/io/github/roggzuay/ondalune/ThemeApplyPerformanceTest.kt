package io.github.roggzuay.ondalune
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.theme.buildOndaluneColorScheme
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.system.measureNanoTime
@RunWith(RobolectricTestRunner::class)
class ThemeApplyPerformanceTest {
    @Test fun applyAndBuildSchemeWithinBudget() {
        val defaults = PlayerCustomizationSettings()
        val look = LookApplier.capture(defaults.copy(paletteStyle = ThemePalette.EXPRESSIVE, contrast = .5f), "11111111-1111-4111-8111-111111111111", "Theme")
        val times = (0 until 40).map { measureNanoTime {
            val settings = LookApplier.apply(defaults, look)
            assertEquals(.5f, settings.contrast)
            buildOndaluneColorScheme(ApplicationProvider.getApplicationContext<Context>(), "#2BB3A3", false, false, settings.paletteStyle, settings.contrast.toDouble())
        } / 1_000_000.0 }.drop(20).sorted()
        val median = (times[9] + times[10]) / 2
        println("theme apply medianMs=$median budgetMs=16.0")
        assertTrue("theme apply medianMs=$median exceeds 16 ms", median <= 16.0)
    }
}
