package com.keepsake.app.data.repository

import androidx.room.withTransaction
import com.keepsake.app.data.db.KeepsakeDatabase
import com.keepsake.app.data.db.dao.EntryDao
import com.keepsake.app.data.db.entities.EntryEntity
import com.keepsake.app.data.db.entities.EntryPersonCrossRef
import com.keepsake.app.data.db.entities.EntryTagCrossRef
import com.keepsake.app.domain.Clock
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EntryRepository @Inject constructor(
    private val database: KeepsakeDatabase,
    private val entryDao: EntryDao,
    private val searchIndexer: SearchIndexer,
    private val clock: Clock
) {
    fun observeStories(): Flow<List<EntryEntity>> = entryDao.observeActiveByKind("story")

    fun observeNotes(): Flow<List<EntryEntity>> = entryDao.observeActiveByKind("note")

    fun observeTrash(): Flow<List<EntryEntity>> = entryDao.observeTrash()

    suspend fun getById(id: String): EntryEntity? = entryDao.getById(id)

    suspend fun upsert(entry: EntryEntity) {
        database.withTransaction {
            entryDao.upsert(entry)
            searchIndexer.reindexEntry(entry.id)
        }
    }

    suspend fun softDelete(id: String) {
        val now = clock.nowEpochMs()
        database.withTransaction {
            entryDao.softDelete(id = id, deletedAtUtc = now, updatedAtUtc = now)
            searchIndexer.removeRef(id)
        }
    }

    suspend fun restore(id: String) {
        val now = clock.nowEpochMs()
        database.withTransaction {
            entryDao.restore(id = id, updatedAtUtc = now)
            searchIndexer.reindexEntry(id)
        }
    }

    suspend fun hardDelete(id: String) {
        database.withTransaction {
            entryDao.hardDeleteById(id)
            searchIndexer.removeRef(id)
        }
    }

    suspend fun linkTag(entryId: String, tagId: String) {
        database.withTransaction {
            entryDao.linkTag(EntryTagCrossRef(entryId = entryId, tagId = tagId))
            searchIndexer.reindexEntry(entryId)
        }
    }

    suspend fun unlinkTag(entryId: String, tagId: String) {
        database.withTransaction {
            entryDao.unlinkTag(entryId = entryId, tagId = tagId)
            searchIndexer.reindexEntry(entryId)
        }
    }

    suspend fun linkPerson(entryId: String, personId: String) {
        database.withTransaction {
            entryDao.linkPerson(EntryPersonCrossRef(entryId = entryId, personId = personId))
            searchIndexer.reindexEntry(entryId)
        }
    }

    suspend fun unlinkPerson(entryId: String, personId: String) {
        database.withTransaction {
            entryDao.unlinkPerson(entryId = entryId, personId = personId)
            searchIndexer.reindexEntry(entryId)
        }
    }

    suspend fun getTagNamesForEntry(entryId: String): List<String> =
        entryDao.getTagNamesForEntry(entryId)

    suspend fun getPersonNamesForEntry(entryId: String): List<String> =
        entryDao.getPersonNamesForEntry(entryId)

    suspend fun getTagsForEntry(entryId: String) = entryDao.getTagsForEntry(entryId)

    suspend fun getPeopleForEntry(entryId: String) = entryDao.getPeopleForEntry(entryId)
}
