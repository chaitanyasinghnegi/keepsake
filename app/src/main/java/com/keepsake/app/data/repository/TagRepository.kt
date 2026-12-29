package com.keepsake.app.data.repository

import androidx.room.withTransaction
import com.keepsake.app.data.db.KeepsakeDatabase
import com.keepsake.app.data.db.dao.EntryDao
import com.keepsake.app.data.db.dao.TagDao
import com.keepsake.app.data.db.entities.TagEntity
import com.keepsake.app.domain.Clock
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TagRepository @Inject constructor(
    private val database: KeepsakeDatabase,
    private val tagDao: TagDao,
    private val entryDao: EntryDao,
    private val searchIndexer: SearchIndexer,
    private val clock: Clock
) {
    fun observeAll(): Flow<List<TagEntity>> = tagDao.observeAll()

    suspend fun usageCount(tagId: String): Int = entryDao.countEntriesForTag(tagId)

    suspend fun getOrCreate(rawName: String): TagEntity {
        val display = rawName.trim().replace(Regex("\\s+"), " ")
        val norm = display.lowercase()
        return database.withTransaction {
            tagDao.getByNorm(norm) ?: TagEntity(
                id = UUID.randomUUID().toString(),
                name = display,
                nameNorm = norm,
                createdAtUtc = clock.nowEpochMs()
            ).also { tagDao.insert(it) }
        }
    }

    suspend fun rename(id: String, rawName: String) {
        val display = rawName.trim().replace(Regex("\\s+"), " ")
        val norm = display.lowercase()
        database.withTransaction {
            val affectedEntryIds = entryDao.getEntryIdsForTag(id)
            tagDao.rename(id = id, name = display, nameNorm = norm)
            for (entryId in affectedEntryIds) {
                searchIndexer.reindexEntry(entryId)
            }
        }
    }

    suspend fun delete(id: String) {
        database.withTransaction {
            val affectedEntryIds = entryDao.getEntryIdsForTag(id)
            tagDao.deleteById(id)
            for (entryId in affectedEntryIds) {
                searchIndexer.reindexEntry(entryId)
            }
        }
    }
}
