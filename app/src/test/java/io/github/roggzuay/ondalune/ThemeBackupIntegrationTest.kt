package io.github.roggzuay.ondalune
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.backup.BackupData
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.look.*
import io.github.roggzuay.ondalune.ui.viewmodel.BackupController
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.UUID
@RunWith(RobolectricTestRunner::class)
class ThemeBackupIntegrationTest {
    @get:Rule val temp = TemporaryFolder()
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: OndaluneDatabase
    @Before fun open() { db = Room.inMemoryDatabaseBuilder(context, OndaluneDatabase::class.java).allowMainThreadQueries().build() }
    @After fun close() = db.close()
    @Test fun saveBackupClearRestoreList() = runBlocking {
        val dir = temp.newFolder(); val repo = LookRepository(dir)
        val controller = BackupController(context.getSharedPreferences("theme_backup", Context.MODE_PRIVATE), db.dao(), "test", db.savedPresetDao(), themes = repo)
        val looks = (1..2).map { Look(UUID.randomUUID().toString(), "Mine $it") }
        looks.forEach { repo.save(it) }
        val data = controller.decode(controller.encode(controller.build()))!!
        assertEquals(2, data.themes.size)
        dir.deleteRecursively()
        val result = controller.apply(data)
        assertEquals(looks.toSet(), repo.list().toSet())
        assertEquals(2, result.themes); assertTrue(result.message().contains("2 themes"))
    }
    @Test fun restoringBeyondCapCountsSkippedAndNeverOverwritesUnrelatedTheme() = runBlocking {
        val repo = LookRepository(temp.newFolder())
        repeat(49) { repo.save(Look(UUID.randomUUID().toString(), "Existing $it")) }
        val controller = BackupController(context.getSharedPreferences("theme_cap_backup", Context.MODE_PRIVATE), db.dao(), "test", db.savedPresetDao(), themes = repo)
        val looks = (1..3).map { LookCodec.encode(Look(UUID.randomUUID().toString(), "Imported $it")) }
        val result = controller.apply(BackupData(createdAt = 1L, appVersion = "test", themes = looks))
        assertEquals(1, result.themes); assertEquals(2, result.themesSkipped)
        assertEquals(50, repo.list().size); assertTrue(result.message().contains("2 themes skipped"))
    }
}
