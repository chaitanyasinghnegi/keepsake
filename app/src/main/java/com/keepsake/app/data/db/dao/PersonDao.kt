package com.keepsake.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.keepsake.app.data.db.entities.PeopleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {

    @Query("SELECT * FROM people ORDER BY name_norm ASC")
    fun observeAll(): Flow<List<PeopleEntity>>

    @Query("SELECT * FROM people WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): PeopleEntity?

    @Query("SELECT * FROM people WHERE name_norm = :nameNorm LIMIT 1")
    suspend fun getByNorm(nameNorm: String): PeopleEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(person: PeopleEntity)

    @Query("UPDATE people SET name = :name, name_norm = :nameNorm, notes = :notes, updated_at_utc = :updatedAtUtc WHERE id = :id")
    suspend fun update(id: String, name: String, nameNorm: String, notes: String, updatedAtUtc: Long)

    @Query("DELETE FROM people WHERE id = :id")
    suspend fun deleteById(id: String)
}
