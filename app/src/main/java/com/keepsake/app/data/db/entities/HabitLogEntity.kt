package com.keepsake.app.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "habit_logs",
    primaryKeys = ["habit_id", "local_date"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["local_date"])]
)
data class HabitLogEntity(
    @ColumnInfo(name = "habit_id") val habitId: String,
    @ColumnInfo(name = "local_date") val localDate: String,
    @ColumnInfo(name = "completed_at_utc") val completedAtUtc: Long,
    @ColumnInfo(name = "completed_count", defaultValue = "1") val completedCount: Int = 1
)
