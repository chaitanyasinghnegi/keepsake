package com.keepsake.app.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "attachments",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entry_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["entry_id", "position"])]
)
data class AttachmentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "entry_id") val entryId: String,
    val kind: String = "image",
    @ColumnInfo(name = "rel_path") val relPath: String,
    val width: Int? = null,
    val height: Int? = null,
    val bytes: Long? = null,
    val position: Int = 0,
    @ColumnInfo(name = "created_at_utc") val createdAtUtc: Long
)
