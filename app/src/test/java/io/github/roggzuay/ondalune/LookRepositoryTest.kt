package io.github.roggzuay.ondalune
import io.github.roggzuay.ondalune.data.look.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.UUID
@RunWith(RobolectricTestRunner::class)
class LookRepositoryTest {
    @get:Rule val temp = TemporaryFolder()
    private fun look(name: String = "Mine") = Look(UUID.randomUUID().toString(), name)
    @Test fun saveListGetDeleteNewestFirstAndNoTempFiles() {
        val dir = temp.newFolder()
        val repo = LookRepository(dir)
        val first = look("First"); val second = look("Second")
        assertEquals(SaveResult.Saved, repo.save(first))
        assertEquals(SaveResult.Saved, repo.save(second))
        assertEquals(listOf(second, first), repo.list())
        assertEquals(first, repo.get(first.id))
        assertEquals(2, dir.listFiles()!!.size)
        assertTrue(dir.listFiles()!!.all { it.name.endsWith(".ondalune-theme.json") })
        repo.delete(first.id); assertNull(repo.get(first.id)); assertEquals(listOf(second), repo.list())
    }
    @Test fun capAllowsOverwriteButNotFiftyFirst() {
        val repo = LookRepository(temp.newFolder())
        val looks = (1..50).map { look("$it") }
        looks.forEach { assertEquals(SaveResult.Saved, repo.save(it)) }
        assertEquals(SaveResult.Full, repo.save(look()))
        assertEquals(SaveResult.Saved, repo.save(looks.first().copy(name = "Updated")))
        assertEquals("Updated", repo.list().first().name)
    }
    @Test fun renameValidatesAndDuplicateUsesFreshIdentity() {
        val repo = LookRepository(temp.newFolder()); val look = look("A".repeat(60)); repo.save(look)
        assertTrue(repo.rename(look.id, "www.example.com") is LookResult.Invalid)
        assertTrue(repo.rename(look.id, "Renamed") is LookResult.Ok)
        assertEquals("Renamed", repo.get(look.id)!!.name)
        val id = UUID.randomUUID().toString()
        val copied = repo.duplicate(look, id, "2026-12-16T00:00:00Z")
        assertEquals(id, copied.id); assertTrue(copied.name.endsWith(" copy")); assertTrue(copied.name.length <= 60)
    }
    @Test fun corruptFilesAndUnsafePathsNeverEscapeDirectory() {
        val dir = temp.newFolder(); val repo = LookRepository(dir)
        File(dir, "bad.ondalune-theme.json").writeText("{")
        assertTrue(repo.list().isEmpty())
        assertNull(repo.get("../outside"))
        repo.delete("../outside")
        assertThrows(IllegalArgumentException::class.java) { repo.save(look().copy(id = "../outside")) }
        assertThrows(IllegalArgumentException::class.java) { repo.save(look("<bad>")) }
    }    @Test fun duplicatePreservesUnicodeAndCountsSixtyCharacters() {
        val repo = LookRepository(temp.newFolder())
        val copy = repo.duplicate(look("🌙".repeat(60)), UUID.randomUUID().toString(), "2026-12-16T00:00:00Z")
        assertEquals("🌙".repeat(55) + " copy", copy.name)
        assertEquals(SaveResult.Saved, repo.save(copy))
    }

}
