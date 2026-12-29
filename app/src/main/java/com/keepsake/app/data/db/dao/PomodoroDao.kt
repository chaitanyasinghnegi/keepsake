package com.keepsake.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.keepsake.app.data.db.entities.PomodoroSessionEntity
import kotlinx.coroutines.flow.Flow

data class PomodoroTodaySummary(
    val sessionCount: Int,
    val totalFocusMinutes: Int
)

@Dao
interface PomodoroDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: PomodoroSessionEntity)

    @Query(
        """
        SELECT COUNT(*) AS sessionCount,
               COALESCE(SUM(focus_minutes), 0) AS totalFocusMinutes
        FROM pomodoro_sessions
        WHERE was_completed = 1 AND completed_at_utc >= :startOfDayUtc
        """
    )
    fun observeTodaySummary(startOfDayUtc: Long): Flow<PomodoroTodaySummary>
}
