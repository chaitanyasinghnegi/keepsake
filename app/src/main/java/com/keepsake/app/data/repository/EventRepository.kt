package com.keepsake.app.data.repository

import androidx.room.withTransaction
import com.keepsake.app.data.db.KeepsakeDatabase
import com.keepsake.app.data.db.dao.EventDao
import com.keepsake.app.data.db.entities.EventEntity
import com.keepsake.app.domain.Clock
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventRepository @Inject constructor(
    private val database: KeepsakeDatabase,
    private val eventDao: EventDao,
    private val searchIndexer: SearchIndexer,
    private val clock: Clock
) {
    fun observeActive(): Flow<List<EventEntity>> = eventDao.observeActive()

    fun observeTrash(): Flow<List<EventEntity>> = eventDao.observeTrash()

    suspend fun getById(id: String): EventEntity? = eventDao.getById(id)

    suspend fun upsert(event: EventEntity) {
        database.withTransaction {
            eventDao.upsert(event)
            searchIndexer.reindexEvent(event.id)
        }
    }

    suspend fun softDelete(id: String) {
        val now = clock.nowEpochMs()
        database.withTransaction {
            eventDao.softDelete(id = id, deletedAtUtc = now, updatedAtUtc = now)
            searchIndexer.removeRef(id)
        }
    }

    suspend fun restore(id: String) {
        val now = clock.nowEpochMs()
        database.withTransaction {
            eventDao.restore(id = id, updatedAtUtc = now)
            searchIndexer.reindexEvent(id)
        }
    }

    suspend fun hardDelete(id: String) {
        database.withTransaction {
            eventDao.hardDeleteById(id)
            searchIndexer.removeRef(id)
        }
    }
}
