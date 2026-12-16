package io.github.roggzuay.ondalune

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.model.NavigationLayout
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NavigationSettingsTest {
    private val prefs = ApplicationProvider.getApplicationContext<Context>()
        .getSharedPreferences("navigation_settings_test", Context.MODE_PRIVATE)
    @Before fun clear() { prefs.edit().clear().putBoolean("cfg_initialized", true).commit() }

    @Test fun orderPersistsAndResetOnlyChangesNavigation() {
        val store = SettingsStore(prefs)
        store.setColorSeed("#335577")
        val layout = NavigationLayout.Default.moved("artists", 0)
        store.setNavigationLayout(layout)
        assertEquals(layout, store.customization.value.navigationLayout)
        assertEquals(layout, SettingsStore(prefs).customization.value.navigationLayout)
        assertEquals(layout.encode(), prefs.getString("cfg_navigation_layout", null))
        store.setNavigationLayout(NavigationLayout.Default)
        assertEquals(NavigationLayout.Default, SettingsStore(prefs).customization.value.navigationLayout)
        assertEquals("#335577", SettingsStore(prefs).customization.value.colorSeedHex)
    }

    @Test fun corruptWrongTypeAndMissingLayoutsKeepEveryDestination() {
        for (bad in listOf("future", "home@NaN")) {
            prefs.edit().putString("cfg_navigation_layout", bad).commit()
            assertEquals(NavigationLayout.Default, SettingsStore(prefs).customization.value.navigationLayout)
        }
        prefs.edit().putInt("cfg_navigation_layout", 7).commit()
        assertEquals(NavigationLayout.Default, SettingsStore(prefs).customization.value.navigationLayout)
    }

    @Test fun factoryResetRestoresPlacementAndInvalidWritesAreSanitized() {
        val store = SettingsStore(prefs)
        store.setNavigationLayout(NavigationLayout(emptyList()))
        assertEquals(NavigationLayout.Default, store.customization.value.navigationLayout)
        store.setNavigationLayout(NavigationLayout.Default.moved("artists", 0))
        store.restoreDefaults()
        assertEquals(NavigationLayout.Default, SettingsStore(prefs).customization.value.navigationLayout)
    }
}
