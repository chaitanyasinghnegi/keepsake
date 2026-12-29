package com.keepsake.app.ui.screens.notes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.app.data.db.entities.EntryEntity
import com.keepsake.app.data.repository.EntryRepository
import com.keepsake.app.domain.Clock
import com.keepsake.app.domain.editor.RichTextCodec
import com.keepsake.app.domain.editor.RichTextDocument
import com.keepsake.app.domain.editor.RichTextEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class NoteItemUi(
    val id: String,
    val title: String,
    val preview: String,
    val bodyDelta: String,
    val updatedAtUtc: Long,
    val timeLabel: String,
    val isPinned: Boolean
)

data class NotesUiState(
    val pinnedNotes: List<NoteItemUi> = emptyList(),
    val recentNotes: List<NoteItemUi> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class NotesViewModel @Inject constructor(
    private val entryRepository: EntryRepository,
    private val clock: Clock
) : ViewModel() {

    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    val uiState: StateFlow<NotesUiState> = entryRepository.observeNotes()
        .map { entries ->
            val mapped = entries.map { it.toNoteUi() }
            NotesUiState(
                pinnedNotes = mapped.filter { it.isPinned },
                recentNotes = mapped.filterNot { it.isPinned },
                isLoading = false
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NotesUiState()
        )

    suspend fun getNoteEntity(id: String): EntryEntity? = entryRepository.getById(id)

    fun saveNote(
        existingId: String?,
        title: String,
        document: RichTextDocument,
        isPinned: Boolean
    ) {
        if (title.isBlank() && document.text.isBlank()) {
            if (existingId != null) {
                viewModelScope.launch { entryRepository.hardDelete(existingId) }
            }
            return
        }

        viewModelScope.launch {
            val now = clock.nowEpochMs()
            val existing = existingId?.let { entryRepository.getById(it) }
            val plain = document.text
            val preview = plain.trim().replace(Regex("\\s+"), " ").take(200)
            val entity = EntryEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                kind = "note",
                title = title.trim(),
                bodyDelta = RichTextCodec.encode(document),
                bodyPlain = plain,
                preview = preview,
                localDate = existing?.localDate ?: clock.today().toString(),
                localTime = existing?.localTime ?: clock.nowTime().format(timeFormatter),
                tzName = existing?.tzName ?: clock.zoneId().id,
                location = existing?.location,
                isPinned = if (isPinned) 1 else 0,
                isFavorite = existing?.isFavorite ?: 0,
                eventId = existing?.eventId,
                createdAtUtc = existing?.createdAtUtc ?: now,
                updatedAtUtc = now,
                deletedAtUtc = null
            )
            entryRepository.upsert(entity)
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch { entryRepository.softDelete(noteId) }
    }

    fun togglePin(noteId: String) {
        viewModelScope.launch {
            val existing = entryRepository.getById(noteId) ?: return@launch
            val updated = existing.copy(
                isPinned = if (existing.isPinned == 1) 0 else 1,
                updatedAtUtc = clock.nowEpochMs()
            )
            entryRepository.upsert(updated)
        }
    }

    fun deleteMany(noteIds: Set<String>) {
        viewModelScope.launch {
            for (id in noteIds) {
                entryRepository.softDelete(id)
            }
        }
    }

    fun toggleChecklistLine(noteId: String, lineIndex: Int) {
        viewModelScope.launch {
            val existing = entryRepository.getById(noteId) ?: return@launch
            val doc = RichTextCodec.decode(existing.bodyDelta, existing.bodyPlain)
            val updatedDoc = RichTextEngine.toggleChecklistLine(doc, lineIndex)
            val updated = existing.copy(
                bodyDelta = RichTextCodec.encode(updatedDoc),
                bodyPlain = updatedDoc.text,
                updatedAtUtc = clock.nowEpochMs()
            )
            entryRepository.upsert(updated)
        }
    }

    private fun EntryEntity.toNoteUi(): NoteItemUi {
        val zone = clock.zoneId()
        val zdt = Instant.ofEpochMilli(createdAtUtc).atZone(zone)
        val today = clock.today()
        val datePart = localDate?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        } ?: zdt.toLocalDate()
        val timePart = localTime?.takeIf { it.isNotBlank() } ?: zdt.toLocalTime().format(timeFormatter)
        val formattedTime = if (datePart == today) {
            timePart
        } else {
            "${datePart.format(dateFormatter)} · $timePart"
        }

        return NoteItemUi(
            id = id,
            title = title.ifBlank { "Untitled note" },
            preview = preview,
            bodyDelta = bodyDelta,
            updatedAtUtc = updatedAtUtc,
            timeLabel = formattedTime,
            isPinned = isPinned == 1
        )
    }
}
