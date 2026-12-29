package com.keepsake.app.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pomodoro_sessions",
    indices = [Index(value = ["started_at_utc"])]
)
data class PomodoroSessionEntity(
    @PrimaryKey val id: String,
    val label: String,
    @ColumnInfo(name = "focus_minutes") val focusMinutes: Int,
    @ColumnInfo(name = "break_minutes") val breakMinutes: Int,
    @ColumnInfo(name = "started_at_utc") val startedAtUtc: Long,
    @ColumnInfo(name = "completed_at_utc") val completedAtUtc: Long? = null,
    @ColumnInfo(name = "was_completed") val wasCompleted: Int = 0
)
