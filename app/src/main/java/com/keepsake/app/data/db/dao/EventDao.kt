package com.keepsake.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.keepsake.app.data.db.entities.EventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("SELECT * FROM events WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EventEntity?

    @Query("SELECT * FROM events WHERE deleted_at_utc IS NULL ORDER BY start_date ASC, start_time ASC")
    fun observeActive(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE deleted_at_utc IS NOT NULL ORDER BY deleted_at_utc DESC")
    fun observeTrash(): Flow<List<EventEntity>>

    @Query("SELECT id FROM events WHERE deleted_at_utc IS NULL")
    suspend fun getAllActiveIds(): List<String>

    @Query("SELECT id FROM events WHERE person_id = :personId AND deleted_at_utc IS NULL")
    suspend fun getEventIdsForPerson(personId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: EventEntity)

    @Query("UPDATE events SET deleted_at_utc = :deletedAtUtc, updated_at_utc = :updatedAtUtc WHERE id = :id")
    suspend fun softDelete(id: String, deletedAtUtc: Long, updatedAtUtc: Long)

    @Query("UPDATE events SET deleted_at_utc = NULL, updated_at_utc = :updatedAtUtc WHERE id = :id")
    suspend fun restore(id: String, updatedAtUtc: Long)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun hardDeleteById(id: String)
}
