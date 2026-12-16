package io.github.roggzuay.ondalune
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.data.model.*
import io.github.roggzuay.ondalune.ui.viewmodel.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class ThemeControllerTest {
    @get:Rule val temp = TemporaryFolder()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val prefs = context.getSharedPreferences("theme_controller_test", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
    private lateinit var repo: LookRepository
    private lateinit var store: SettingsStore
    private val builtIns get() = BuiltInLooks.all(context.assets)
    private fun controller() = ThemeController(store, repo, builtIns, prefs, { "2026-12-16T00:00:00Z" }, scope)
    @Before fun setup() { prefs.edit().clear().putBoolean("cfg_initialized", true).commit(); repo = LookRepository(temp.newFolder()); store = SettingsStore(prefs) }
    @After fun close() { scope.cancel() }
    @Test fun applyActiveEditedAndUndoRestoreEveryPortableFieldAndPreviousActive() {
        val c = controller(); val paper = builtIns[4]; val atomic = builtIns[1]
        c.apply(paper); val before = store.customization.value
        c.apply(atomic)
        assertEquals(atomic.id, c.active.value!!.id); assertFalse(c.active.value!!.edited); assertTrue(c.canUndo.value)
        assertEquals(2, c.applyCount.value)
        store.update { it.copy(heroLayout = HeroLayout.DUO) }; assertTrue(c.active.value!!.edited)
        c.undo(); assertEquals(before, store.customization.value); assertEquals(paper.id, c.active.value!!.id)
        assertFalse(c.canUndo.value); assertEquals(3, c.applyCount.value)
        c.undo(); assertEquals(3, c.applyCount.value)
    }
    @Test fun tryKeepsActiveAndUndoSurvivesRecreationAndChipDismiss() {
        val c = controller(); val before = store.customization.value
        c.apply(builtIns[1], makeActive = false)
        assertNull(c.active.value); assertTrue(c.canUndo.value)
        c.clearUndoChip(); assertFalse(c.canUndo.value); assertNotNull(prefs.getString("cfg_previous_look", null))
        val recreated = controller(); assertTrue(recreated.canUndo.value)
        recreated.undo(); assertEquals(before, store.customization.value); assertNull(recreated.active.value)
    }
    @Test fun missingActiveAndInvalidUndoAreSafeAndBuiltInsCannotBeUpdated() {
        prefs.edit().putString("cfg_active_theme", "missing").putString("cfg_previous_look", "{").commit()
        val c = controller(); assertNull(c.active.value); assertFalse(c.canUndo.value)
        c.undo(); assertEquals(0, c.applyCount.value)
        assertThrows(IllegalArgumentException::class.java) { c.updateFromCurrent(builtIns[0].id) }
    }
    @Test fun savesImportsWithNewIdentityAndUpdatesOnlyOwnTheme() {
        val c = controller()
        assertEquals(SaveResult.Saved, c.saveCurrent("Mine"))
        val original = repo.list().first()
        c.apply(original); store.update { it.copy(heroLayout = HeroLayout.DUO) }
        c.updateFromCurrent(original.id); assertFalse(c.active.value!!.edited)
        assertEquals(HeroLayout.DUO, repo.get(original.id)!!.hero!!.layout)
        val (saved, imported) = c.saveImported(original)
        assertEquals(SaveResult.Saved, saved); assertNotEquals(original.id, imported.id)
        assertEquals("2026-12-16T00:00:00Z", imported.createdAt)
        repeat(48) { assertEquals(SaveResult.Saved, c.saveCurrent("Mine $it")) }
        assertEquals(SaveResult.Full, c.saveCurrent("Full"))
        assertEquals(56, c.themes.value.size)
    }    @Test fun renameDuplicateDeleteAndMissingUpdatesAreSafe() {
        val c = controller(); c.saveCurrent("Mine")
        val mine = repo.list().single()
        assertTrue(c.rename(mine.id, "Renamed") is LookResult.Ok)
        assertTrue(c.rename(mine.id, "www.invalid.test") is LookResult.Invalid)
        assertEquals("Renamed", repo.get(mine.id)!!.name)
        c.rename(mine.id, "Renamed", "For the evening")
        assertEquals("For the evening", repo.get(mine.id)!!.description)
        c.rename(mine.id, "Again"); assertEquals("For the evening", repo.get(mine.id)!!.description)
        c.rename(mine.id, "Renamed", null); assertNull(repo.get(mine.id)!!.description)
        assertEquals(SaveResult.Saved, c.duplicate(builtIns[1]))
        val copy = repo.list().first()
        assertEquals("Atomic copy", copy.name); assertFalse(copy.id.startsWith("builtin:"))
        c.apply(copy); c.delete(copy.id); assertNull(c.active.value)
        assertThrows(IllegalArgumentException::class.java) { c.delete(builtIns[0].id) }
        assertThrows(IllegalArgumentException::class.java) { c.updateFromCurrent("missing") }
        assertTrue(c.rename("missing", "Name") is LookResult.Invalid)
    }

}
