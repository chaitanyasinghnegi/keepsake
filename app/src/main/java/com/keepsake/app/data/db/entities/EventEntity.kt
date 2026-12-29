package com.keepsake.app.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = PeopleEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["start_date"]),
        Index(value = ["person_id"])
    ]
)
data class EventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String = "",
    val category: String = "general",
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "start_time") val startTime: String? = null,
    @ColumnInfo(name = "end_time") val endTime: String? = null,
    @ColumnInfo(name = "all_day") val allDay: Int = 1,
    @ColumnInfo(name = "rec_freq") val recFreq: String = "none",
    @ColumnInfo(name = "rec_interval") val recInterval: Int = 1,
    @ColumnInfo(name = "rec_until") val recUntil: String? = null,
    val location: String? = null,
    @ColumnInfo(name = "person_id") val personId: String? = null,
    @ColumnInfo(name = "created_at_utc") val createdAtUtc: Long,
    @ColumnInfo(name = "updated_at_utc") val updatedAtUtc: Long,
    @ColumnInfo(name = "deleted_at_utc") val deletedAtUtc: Long? = null
)
