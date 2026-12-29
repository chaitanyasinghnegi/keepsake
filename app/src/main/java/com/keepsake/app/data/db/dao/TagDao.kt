package com.keepsake.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.keepsake.app.data.db.entities.TagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Query("SELECT * FROM tags ORDER BY name_norm ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TagEntity?

    @Query("SELECT * FROM tags WHERE name_norm = :nameNorm LIMIT 1")
    suspend fun getByNorm(nameNorm: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(tag: TagEntity)

    @Query("UPDATE tags SET name = :name, name_norm = :nameNorm WHERE id = :id")
    suspend fun rename(id: String, name: String, nameNorm: String)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteById(id: String)
}
