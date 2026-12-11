package io.github.roggzuay.ondalune.data.recipe

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "presets")
data class SavedPreset(
    @PrimaryKey val id: String,
    val recipe: String,
    val source: String,
    val galleryPath: String? = null,
    val galleryUser: String? = null,
    val updatedAt: Long
)

@Dao
interface SavedPresetDao {
    @Query("SELECT * FROM presets ORDER BY updatedAt DESC, id")
    fun all(): Flow<List<SavedPreset>>

    @Query("SELECT * FROM presets ORDER BY updatedAt DESC, id")
    suspend fun getAllOnce(): List<SavedPreset>

    @Upsert suspend fun upsert(preset: SavedPreset)

    @Query("DELETE FROM presets WHERE id = :id")
    suspend fun delete(id: String)
}
