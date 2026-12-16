package io.github.roggzuay.ondalune

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.look.BuiltInLooks
import io.github.roggzuay.ondalune.data.look.LookRepository
import io.github.roggzuay.ondalune.ui.screens.themes.RemixSheet
import io.github.roggzuay.ondalune.ui.theme.LocalReducedMotion
import io.github.roggzuay.ondalune.ui.viewmodel.SettingsStore
import io.github.roggzuay.ondalune.ui.viewmodel.ThemeController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The real sheet over the real settings, from a spin to Undo. */
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class RemixIntegrationTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val temp = TemporaryFolder()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("remix", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
    private lateinit var store: SettingsStore
    private lateinit var controller: ThemeController
    private var seed = 10L
    private var still by mutableStateOf(false)

    @Before fun setup() {
        prefs.edit().clear().putBoolean("cfg_initialized", true).commit()
        store = SettingsStore(prefs)
        controller = ThemeController(store, LookRepository(temp.newFolder()), BuiltInLooks.all(context.assets), prefs, { "2026-12-16T00:00:00Z" }, scope)
        compose.setContent {
            val settings by store.customization.collectAsState()
            MaterialTheme { CompositionLocalProvider(LocalReducedMotion provides still) { RemixSheet(settings, null, onDismiss = {}, nextSeed = { seed++ }) { look, parts -> controller.apply(look, parts, false) } } }
        }
    }

    @After fun close() = scope.cancel()

    private fun tap(tag: String) {
        compose.onNodeWithTag(tag).performScrollTo().performClick()
        compose.waitForIdle()
    }

    @Test fun nothingChangesUntilUsedThenItIsSavedAndUndone() {
        val before = store.customization.value
        compose.onNodeWithTag("remix_use").assertIsNotEnabled()
        tap("remix_spin")
        tap("remix_spin")
        compose.runOnIdle { assertEquals(before, store.customization.value) }
        tap("remix_use")
        compose.runOnIdle {
            val after = store.customization.value
            assertNotEquals(before.headerFont, after.headerFont)
            assertNotEquals(before.colorSeedHex, after.colorSeedHex)
            assertEquals("what a restart reads", after, SettingsStore(prefs).customization.value)
            controller.undo()
            assertEquals(before, store.customization.value)
        }
    }

    @Test fun aLockedReelKeepsWhatItShowsThroughMoreSpins() {
        val before = store.customization.value
        tap("remix_lock_colors")
        repeat(3) { tap("remix_spin") }
        tap("remix_use")
        compose.runOnIdle {
            val after = store.customization.value
            assertEquals(before.appColorSource, after.appColorSource)
            assertEquals(before.colorSeedHex, after.colorSeedHex)
            assertEquals(before.paletteStyle, after.paletteStyle)
            assertNotEquals(before.headerFont, after.headerFont)
        }
    }

    /** Everything the last reel's window has shown, every 20 ms for a second after a spin. */
    private fun seenOnTheReel(): List<String> {
        compose.onNodeWithTag("remix_spin").performScrollTo()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("remix_spin").performClick()
        val seen = (1..50).flatMap {
            compose.mainClock.advanceTimeBy(20)
            compose.onAllNodes(hasAnyAncestor(hasTestTag("remix_reel_player")), useUnmergedTree = true).fetchSemanticsNodes()
                .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.map { it.text }
        }.distinct()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        return seen
    }

    @Test fun reelsRunOnlyWhenMotionIsWanted() {
        assertTrue("${seenOnTheReel()}", seenOnTheReel().size > 4)
        compose.runOnIdle { still = true }
        val calm = seenOnTheReel()
        // Its name, what it showed before, and what it shows now.
        assertTrue("$calm", calm.size <= 3)
    }

    @Test fun withEveryReelLockedThereIsNothingToSpin() {
        val reels = io.github.roggzuay.ondalune.data.look.LookRemix.Reels.map { it.name.lowercase() }
        reels.forEach { tap("remix_lock_$it") }
        compose.onNodeWithTag("remix_spin").performScrollTo().assertIsNotEnabled()
        tap("remix_lock_${reels.first()}")
        compose.onNodeWithTag("remix_spin").performScrollTo().assertIsEnabled()
    }
}
