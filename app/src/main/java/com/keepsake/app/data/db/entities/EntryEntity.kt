package com.keepsake.app.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["event_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["local_date", "local_time"]),
        Index(value = ["kind", "updated_at_utc"]),
        Index(value = ["deleted_at_utc"]),
        Index(value = ["event_id"])
    ]
)
data class EntryEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val title: String = "",
    @ColumnInfo(name = "body_delta") val bodyDelta: String = "",
    @ColumnInfo(name = "body_plain") val bodyPlain: String = "",
    val preview: String = "",
    @ColumnInfo(name = "local_date") val localDate: String? = null,
    @ColumnInfo(name = "local_time") val localTime: String? = null,
    @ColumnInfo(name = "tz_name") val tzName: String? = null,
    val location: String? = null,
    @ColumnInfo(name = "is_pinned") val isPinned: Int = 0,
    @ColumnInfo(name = "is_favorite") val isFavorite: Int = 0,
    @ColumnInfo(name = "event_id") val eventId: String? = null,
    @ColumnInfo(name = "created_at_utc") val createdAtUtc: Long,
    @ColumnInfo(name = "updated_at_utc") val updatedAtUtc: Long,
    @ColumnInfo(name = "deleted_at_utc") val deletedAtUtc: Long? = null
)
