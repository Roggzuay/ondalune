package io.github.roggzuay.ondalune
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.screens.themes.*
import io.github.roggzuay.ondalune.ui.viewmodel.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class ThemesRowTest {
    @get:Rule val compose = createComposeRule()
    @get:Rule val temp = TemporaryFolder()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("theme_row", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
    private lateinit var repo: LookRepository
    private lateinit var store: SettingsStore
    private lateinit var controller: ThemeController
    @Before fun setup() {
        prefs.edit().clear().putBoolean("cfg_initialized", true).commit()
        repo = LookRepository(temp.newFolder()); store = SettingsStore(prefs)
        controller = ThemeController(store, repo, BuiltInLooks.all(context.assets), prefs, { "2026-12-16T00:00:00Z" }, scope)
    }
    @After fun close() { scope.cancel() }
    private fun show() { compose.setContent {
        val settings by store.customization.collectAsState()
        val host = remember { SnackbarHostState() }
        MaterialTheme { Column { ThemesRow(controller, settings, snackbar = host); SnackbarHost(host, Modifier.testTag("theme_snackbar")) } }
    } }
    @Test fun tapCardAppliesEditedAndChipUndoRestores() {
        show(); val before = store.customization.value
        compose.onNodeWithTag("theme_card_builtin:atomic").performClick()
        compose.runOnIdle { assertEquals(HeroLayout.ORBIT, store.customization.value.heroLayout); store.setHeroLayout(HeroLayout.DUO) }
        compose.onNodeWithText("Edited").assertExists()
        compose.onNodeWithTag("theme_undo").performClick()
        compose.runOnIdle { assertEquals(before, store.customization.value) }
    }
    // Phone-sized, so the snackbar under the panel is on screen to be tapped.
    @Config(qualifiers = "w411dp-h891dp")
    @Test fun snackbarUndoRestoresAndBuiltInMenuCannotMutateBuiltIn() {
        show(); val before = store.customization.value
        compose.onNodeWithTag("theme_card_builtin:atomic").performClick()
        compose.onNodeWithTag("theme_snackbar").onChild().onChildren() // host exists while the apply message is visible
        compose.onAllNodesWithText("Undo").onLast().performClick()
        compose.runOnIdle { assertEquals(before, store.customization.value) }
        compose.onNodeWithTag("theme_menu_builtin:atomic").performClick()
        compose.onNodeWithText("Delete").assertDoesNotExist()
        compose.onNodeWithText("Update from current look").assertDoesNotExist()
        compose.onNodeWithText("Apply some parts…").assertExists()
    }
    @Test fun saveRejectsLinksAndFullReportsLimit() {
        repeat(50) { controller.saveCurrent("Theme $it") }
        show()
        compose.onNodeWithTag("theme_cards").performScrollToNode(hasTestTag("theme_save"))
        compose.onNodeWithTag("theme_save").performClick()
        compose.onNodeWithTag("look_name").performTextInput("www.example.com")
        compose.onNodeWithTag("look_save_confirm").assertIsNotEnabled()
        compose.onNodeWithTag("look_name").performTextReplacement("Mine")
        compose.onNodeWithTag("look_save_confirm").assertIsNotEnabled()
        compose.onNode(hasText("You have 50 themes. Delete one to save another.") and hasAnyAncestor(isDialog())).assertIsDisplayed()
        compose.onNodeWithTag("look_save_confirm").performClick()
        compose.onNodeWithText("You have 50 themes. Delete one to save another.").assertExists()
    }
    @Test fun applyPartsChangesOnlyHero() {
        show(); val before = store.customization.value
        compose.onNodeWithTag("theme_menu_builtin:atomic").performClick()
        compose.onNodeWithText("Apply some parts…").performClick()
        for (section in LookSection.entries.filter { it != LookSection.HERO }) {
            compose.onNodeWithTag("part_${section.name}").performScrollTo().performClick()
        }
        compose.onNodeWithTag("theme_parts_apply").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(before.copy(heroLayout = HeroLayout.ORBIT, heroShapes = HeroShapeSet.GEOMETRIC), store.customization.value) }
    }
    @Test fun summariesUsePlainLabels() {
        val look = Look("id", "Mine", text = LookText(header = AppFont.SYNE, body = AppFont.FIGTREE), hero = LookHero(HeroLayout.ORBIT, HeroShapeSet.PETALS), colors = LookColors(source = AppColorSource.CUSTOM, seed = "#2BB3A3", palette = ThemePalette.EXPRESSIVE))
        assertEquals("Fonts: Syne and Figtree", sectionSummary(look, LookSection.TEXT))
        assertEquals("Hero: Orbit, Petals", sectionSummary(look, LookSection.HERO))
        assertEquals("Colours: My colour #2BB3A3, Expressive", sectionSummary(look, LookSection.COLORS))
    }    @Test fun fullLibraryKeepsImportTryAvailableAndShowsLimitInsideSheet() {
        repeat(50) { controller.saveCurrent("Theme $it") }
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("theme", java.io.File("../themes/schema/fixtures/valid/full.json").readText()))
        show()
        compose.onNodeWithText("Import ▾").performClick()
        compose.onNodeWithText("Paste text").performClick()
        compose.onNode(hasText("You have 50 themes. Delete one to save another.") and hasAnyAncestor(isDialog())).assertIsDisplayed()
        compose.onNodeWithText("Save and apply").assertIsNotEnabled()
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onNodeWithText("Try").assertIsEnabled()
        compose.onNodeWithText("Try").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(50, repo.list().size); assertEquals(HeroLayout.ORBIT, store.customization.value.heroLayout) }
    }

}
