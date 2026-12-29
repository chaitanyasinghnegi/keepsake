package com.keepsake.app.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "habits",
    indices = [
        Index(value = ["sort_order"]),
        Index(value = ["archived_at_utc"])
    ]
)
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int = 0,
    @ColumnInfo(name = "created_at_utc") val createdAtUtc: Long,
    @ColumnInfo(name = "archived_at_utc") val archivedAtUtc: Long? = null,
    @ColumnInfo(name = "frequency_type", defaultValue = "daily") val frequencyType: String = "daily",
    @ColumnInfo(name = "target_count", defaultValue = "1") val targetCount: Int = 1,
    @ColumnInfo(name = "schedule_day") val scheduleDay: Int? = null
)
