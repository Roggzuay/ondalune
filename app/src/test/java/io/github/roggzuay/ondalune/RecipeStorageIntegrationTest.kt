package io.github.roggzuay.ondalune

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.roggzuay.ondalune.data.local.OndaluneDatabase
import io.github.roggzuay.ondalune.data.recipe.RecipeCodec
import io.github.roggzuay.ondalune.data.recipe.RecipeResult
import io.github.roggzuay.ondalune.data.recipe.SavedPreset
import io.github.roggzuay.ondalune.data.recipe.SoundRecipe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RecipeStorageIntegrationTest {
    @Test fun recipesPersistUpdateSortAndDeleteThroughRoom() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = Room.inMemoryDatabaseBuilder(app, OndaluneDatabase::class.java).allowMainThreadQueries().build()
        try {
            val dao = db.savedPresetDao()
            assertTrue(dao.getAllOnce().isEmpty())
            fun preset(id: String, updatedAt: Long) = SavedPreset(id, RecipeCodec.encode(SoundRecipe(id)), "MINE", updatedAt = updatedAt)
            dao.upsert(preset("older", 1))
            dao.upsert(preset("newer", 2))
            assertEquals(listOf("newer", "older"), dao.all().first().map { it.id })
            dao.upsert(preset("older", 3).copy(recipe = RecipeCodec.encode(SoundRecipe("older", name = "Changed"))))
            val rows = dao.getAllOnce()
            assertEquals(2, rows.size)
            assertEquals("older", rows.first().id)
            assertEquals("Changed", (RecipeCodec.decode(rows.first().recipe) as RecipeResult.Ok).recipe.name)
            dao.delete("older")
            dao.delete("missing")
            assertEquals(listOf("newer"), dao.getAllOnce().map { it.id })
        } finally { db.close() }
    }
}
