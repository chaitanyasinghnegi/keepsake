package com.keepsake.app.data.repository

import com.keepsake.app.data.db.KeepsakeDatabase
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Maintains the FTS5 `search_index` virtual table inside Room transactions.
 * Callers should invoke these methods inside `database.withTransaction { ... }`
 * alongside the corresponding data write.
 */
@Singleton
class SearchIndexer @Inject constructor(
    private val database: KeepsakeDatabase
) {
    private val entryDao = database.entryDao()
    private val eventDao = database.eventDao()
    private val personDao = database.personDao()

    suspend fun reindexEntry(id: String) {
        removeRef(id)
        val entry = entryDao.getById(id) ?: return
        if (entry.deletedAtUtc != null) return

        val tags = entryDao.getTagNamesForEntry(id).joinToString(" ")
        val people = entryDao.getPersonNamesForEntry(id).joinToString(" ")

        insertRow(
            refId = entry.id,
            refType = REF_TYPE_ENTRY,
            title = entry.title,
            body = entry.bodyPlain,
            tags = tags,
            people = people,
            location = entry.location.orEmpty()
        )
    }

    suspend fun reindexEvent(id: String) {
        removeRef(id)
        val event = eventDao.getById(id) ?: return
        if (event.deletedAtUtc != null) return

        val linkedPersonName = event.personId?.let { personDao.getById(it)?.name }.orEmpty()

        insertRow(
            refId = event.id,
            refType = REF_TYPE_EVENT,
            title = event.title,
            body = event.notes,
            tags = event.category,
            people = linkedPersonName,
            location = event.location.orEmpty()
        )
    }

    fun removeRef(id: String) {
        database.openHelper.writableDatabase.execSQL(
            "DELETE FROM search_index WHERE ref_id = ?",
            arrayOf<Any>(id)
        )
    }

    suspend fun rebuildAll() {
        database.openHelper.writableDatabase.execSQL("DELETE FROM search_index")
        for (entryId in entryDao.getAllActiveIds()) {
            reindexEntry(entryId)
        }
        for (eventId in eventDao.getAllActiveIds()) {
            reindexEvent(eventId)
        }
    }

    private fun insertRow(
        refId: String,
        refType: String,
        title: String,
        body: String,
        tags: String,
        people: String,
        location: String
    ) {
        database.openHelper.writableDatabase.execSQL(
            """
            INSERT INTO search_index (ref_id, ref_type, title, body, tags, people, location)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """.trimIndent(),
            arrayOf<Any>(refId, refType, title, body, tags, people, location)
        )
    }

    companion object {
        const val REF_TYPE_ENTRY = "entry"
        const val REF_TYPE_EVENT = "event"
    }
}
