package com.keepsake.app.data.repository

import androidx.room.withTransaction
import com.keepsake.app.data.db.KeepsakeDatabase
import com.keepsake.app.data.db.dao.EntryDao
import com.keepsake.app.data.db.dao.EventDao
import com.keepsake.app.data.db.dao.PersonDao
import com.keepsake.app.data.db.entities.PeopleEntity
import com.keepsake.app.domain.Clock
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PersonRepository @Inject constructor(
    private val database: KeepsakeDatabase,
    private val personDao: PersonDao,
    private val entryDao: EntryDao,
    private val eventDao: EventDao,
    private val searchIndexer: SearchIndexer,
    private val clock: Clock
) {
    fun observeAll(): Flow<List<PeopleEntity>> = personDao.observeAll()

    suspend fun usageCount(personId: String): Int =
        entryDao.countEntriesForPerson(personId) + eventDao.getEventIdsForPerson(personId).size

    suspend fun getOrCreate(rawName: String, notes: String = ""): PeopleEntity {
        val display = rawName.trim().replace(Regex("\\s+"), " ")
        val norm = display.lowercase()
        val now = clock.nowEpochMs()
        return database.withTransaction {
            personDao.getByNorm(norm) ?: PeopleEntity(
                id = UUID.randomUUID().toString(),
                name = display,
                nameNorm = norm,
                notes = notes,
                createdAtUtc = now,
                updatedAtUtc = now
            ).also { personDao.insert(it) }
        }
    }

    suspend fun update(id: String, rawName: String, notes: String) {
        val display = rawName.trim().replace(Regex("\\s+"), " ")
        val norm = display.lowercase()
        val now = clock.nowEpochMs()
        database.withTransaction {
            val affectedEntryIds = entryDao.getEntryIdsForPerson(id)
            val affectedEventIds = eventDao.getEventIdsForPerson(id)
            personDao.update(id = id, name = display, nameNorm = norm, notes = notes, updatedAtUtc = now)
            for (entryId in affectedEntryIds) {
                searchIndexer.reindexEntry(entryId)
            }
            for (eventId in affectedEventIds) {
                searchIndexer.reindexEvent(eventId)
            }
        }
    }

    suspend fun delete(id: String) {
        database.withTransaction {
            val affectedEntryIds = entryDao.getEntryIdsForPerson(id)
            val affectedEventIds = eventDao.getEventIdsForPerson(id)
            personDao.deleteById(id)
            for (entryId in affectedEntryIds) {
                searchIndexer.reindexEntry(entryId)
            }
            for (eventId in affectedEventIds) {
                searchIndexer.reindexEvent(eventId)
            }
        }
    }
}
