package io.github.roggzuay.ondalune
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.screens.themes.*
import io.github.roggzuay.ondalune.ui.viewmodel.*
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlinx.coroutines.*
import kotlinx.coroutines.test.UnconfinedTestDispatcher
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class ThemeImportIntegrationTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val temp = TemporaryFolder()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("theme_import", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
    private lateinit var repo: LookRepository; private lateinit var store: SettingsStore; private lateinit var c: ThemeController
    private val full get() = (LookCodec.decode(File("../themes/schema/fixtures/valid/full.json").readText()) as LookResult.Ok).look
    @Before fun setup() { prefs.edit().clear().putBoolean("cfg_initialized", true).commit(); repo = LookRepository(temp.newFolder()); store = SettingsStore(prefs); c = ThemeController(store, repo, emptyList(), prefs, { "2026-12-16T00:00:00Z" }, scope) }
    @After fun close() { scope.cancel() }
    private fun show(result: LookResult) { compose.setContent {
        val settings by store.customization.collectAsState()
        MaterialTheme { ThemeImportSheet(result, settings, onTry = { look, parts -> c.apply(look, parts, makeActive = false) },
            onSave = { c.saveImported(it) }, onSaveAndApply = { look, parts -> val (saved, copy) = c.saveImported(look); if (saved == SaveResult.Saved) c.apply(copy, parts) }, onDismiss = {}) }
    } }
    @Test fun filePreviewSaveApplyPersistsNavigationAndThemeWithoutPrivateChanges() {
        val look = full; val before = store.customization.value; show(LookResult.Ok(look))
        compose.onNodeWithText("Save and apply").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(LookApplier.apply(before, look), SettingsStore(prefs).customization.value)
            assertEquals(look.navigation!!.buttons, SettingsStore(prefs).customization.value.navigationLayout)
            assertEquals(1, repo.list().size); assertNotEquals(look.id, repo.list().single().id)
            assertEquals(repo.list().single().id, c.active.value!!.id)
        }
    }
    @Test fun tryDoesNotSaveOrSetActiveAndWarnsWhenHeroHidden() {
        show(LookResult.Ok(full.copy(home = LookHome(HomeChoice.Sections(listOf(HomeSection.RECENTLY_ADDED))))))
        compose.onNodeWithText("This theme hides the Your Mix hero").assertExists()
        compose.onNodeWithText("Try", useUnmergedTree = true).performScrollTo().performClick()
        compose.runOnIdle { assertTrue(repo.list().isEmpty()); assertNull(c.active.value); assertEquals(HeroLayout.ORBIT, store.customization.value.heroLayout) }
    }
    @Test fun invalidShowsNamedPathsAndChangesNothing() {
        val before = store.customization.value
        show(LookCodec.decode(File("../themes/schema/fixtures/invalid/seed-short.json").readText()))
        compose.onNodeWithText("colors.seed:", substring = true).assertExists()
        compose.onNodeWithText("Save and apply").assertDoesNotExist()
        compose.runOnIdle { assertEquals(before, store.customization.value); assertTrue(repo.list().isEmpty()) }
    }
    @Test fun newerVersionAsksForUpdate() {
        show(LookResult.TooNew)
        compose.onNodeWithText("Update Ondalune to use this theme.").assertExists()
        compose.onNodeWithText("Try").assertDoesNotExist()
    }
}
