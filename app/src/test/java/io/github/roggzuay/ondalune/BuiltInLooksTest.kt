package io.github.roggzuay.ondalune
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.PlayerCustomizationSettings
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
@RunWith(RobolectricTestRunner::class)
class BuiltInLooksTest {
    @Test fun allSixDecodeWithUniqueOriginalNames() {
        val looks = BuiltInLooks.all(ApplicationProvider.getApplicationContext<Context>().assets)
        assertEquals(listOf("Ondalune", "Atomic", "Rubber Hose", "Chrome Y2K", "Paper", "Midnight"), looks.map { it.name })
        assertEquals(6, looks.map { it.id }.toSet().size)
        assertTrue(looks.all { it.id.startsWith("builtin:") })
        assertTrue(looks.all { it.sections == LookSection.entries.toSet() })
    }
    @Test fun ondaluneEqualsDefaults() {
        val look = BuiltInLooks.all(ApplicationProvider.getApplicationContext<Context>().assets).first()
        assertEquals(PlayerCustomizationSettings(), LookApplier.apply(PlayerCustomizationSettings(), look))
    }
}
