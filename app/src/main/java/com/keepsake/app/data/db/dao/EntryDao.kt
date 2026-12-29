package com.keepsake.app.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.keepsake.app.data.db.entities.EntryEntity
import com.keepsake.app.data.db.entities.EntryPersonCrossRef
import com.keepsake.app.data.db.entities.EntryTagCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    @Query("SELECT * FROM entries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): EntryEntity?

    @Query("SELECT * FROM entries WHERE kind = :kind AND deleted_at_utc IS NULL ORDER BY local_date DESC, local_time DESC, updated_at_utc DESC")
    fun observeActiveByKind(kind: String): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE deleted_at_utc IS NOT NULL ORDER BY deleted_at_utc DESC")
    fun observeTrash(): Flow<List<EntryEntity>>

    @Query("SELECT id FROM entries WHERE deleted_at_utc IS NULL")
    suspend fun getAllActiveIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: EntryEntity)

    @Update
    suspend fun update(entry: EntryEntity)

    @Query("UPDATE entries SET deleted_at_utc = :deletedAtUtc, updated_at_utc = :updatedAtUtc WHERE id = :id")
    suspend fun softDelete(id: String, deletedAtUtc: Long, updatedAtUtc: Long)

    @Query("UPDATE entries SET deleted_at_utc = NULL, updated_at_utc = :updatedAtUtc WHERE id = :id")
    suspend fun restore(id: String, updatedAtUtc: Long)

    @Query("DELETE FROM entries WHERE id = :id")
    suspend fun hardDeleteById(id: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkTag(ref: EntryTagCrossRef)

    @Query("DELETE FROM entry_tags WHERE entry_id = :entryId AND tag_id = :tagId")
    suspend fun unlinkTag(entryId: String, tagId: String)

    @Query("SELECT entry_id FROM entry_tags WHERE tag_id = :tagId")
    suspend fun getEntryIdsForTag(tagId: String): List<String>

    @Query("SELECT COUNT(*) FROM entry_tags WHERE tag_id = :tagId")
    suspend fun countEntriesForTag(tagId: String): Int

    @Query(
        """
        SELECT t.name FROM tags t
        INNER JOIN entry_tags et ON et.tag_id = t.id
        WHERE et.entry_id = :entryId
        ORDER BY t.name_norm ASC
        """
    )
    suspend fun getTagNamesForEntry(entryId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun linkPerson(ref: EntryPersonCrossRef)

    @Query("DELETE FROM entry_people WHERE entry_id = :entryId AND person_id = :personId")
    suspend fun unlinkPerson(entryId: String, personId: String)

    @Query("SELECT entry_id FROM entry_people WHERE person_id = :personId")
    suspend fun getEntryIdsForPerson(personId: String): List<String>

    @Query("SELECT COUNT(*) FROM entry_people WHERE person_id = :personId")
    suspend fun countEntriesForPerson(personId: String): Int

    @Query(
        """
        SELECT p.name FROM people p
        INNER JOIN entry_people ep ON ep.person_id = p.id
        WHERE ep.entry_id = :entryId
        ORDER BY p.name_norm ASC
        """
    )
    suspend fun getPersonNamesForEntry(entryId: String): List<String>

    @Query(
        """
        SELECT t.* FROM tags t
        INNER JOIN entry_tags et ON et.tag_id = t.id
        WHERE et.entry_id = :entryId
        ORDER BY t.name_norm ASC
        """
    )
    suspend fun getTagsForEntry(entryId: String): List<com.keepsake.app.data.db.entities.TagEntity>

    @Query(
        """
        SELECT p.* FROM people p
        INNER JOIN entry_people ep ON ep.person_id = p.id
        WHERE ep.entry_id = :entryId
        ORDER BY p.name_norm ASC
        """
    )
    suspend fun getPeopleForEntry(entryId: String): List<com.keepsake.app.data.db.entities.PeopleEntity>
}
