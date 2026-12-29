package com.keepsake.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.keepsake.app.data.db.entities.HabitEntity
import com.keepsake.app.data.db.entities.HabitLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits WHERE archived_at_utc IS NULL ORDER BY sort_order ASC, created_at_utc ASC")
    fun observeActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): HabitEntity?

    @Query("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM habits WHERE archived_at_utc IS NULL")
    suspend fun nextSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(habit: HabitEntity)

    @Query("UPDATE habits SET title = :title WHERE id = :id")
    suspend fun rename(id: String, title: String)

    @Query("UPDATE habits SET archived_at_utc = :archivedAtUtc WHERE id = :id")
    suspend fun archive(id: String, archivedAtUtc: Long)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM habit_logs WHERE local_date BETWEEN :fromDate AND :toDate")
    fun observeLogsInRange(fromDate: String, toDate: String): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId AND local_date = :localDate LIMIT 1")
    suspend fun getLog(habitId: String, localDate: String): HabitLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: HabitLogEntity)

    @Query("DELETE FROM habit_logs WHERE habit_id = :habitId AND local_date = :localDate")
    suspend fun deleteLog(habitId: String, localDate: String)
}
