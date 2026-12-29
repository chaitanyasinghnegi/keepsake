package com.keepsake.app.ui.screens.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.app.data.db.entities.EntryEntity
import com.keepsake.app.data.db.entities.PeopleEntity
import com.keepsake.app.data.db.entities.TagEntity
import com.keepsake.app.data.repository.EntryRepository
import com.keepsake.app.data.repository.PersonRepository
import com.keepsake.app.data.repository.TagRepository
import com.keepsake.app.domain.Clock
import com.keepsake.app.domain.editor.RichTextCodec
import com.keepsake.app.domain.editor.RichTextDocument
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class EntryEditorUiState(
    val entryId: String = "",
    val kind: String = "story",
    val isNew: Boolean = true,
    val title: String = "",
    val document: RichTextDocument = RichTextDocument(),
    val localDate: String? = null,
    val localTime: String? = null,
    val location: String = "",
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val tags: List<TagEntity> = emptyList(),
    val people: List<PeopleEntity> = emptyList(),
    val isDirty: Boolean = false,
    val isInitialized: Boolean = false,
    val isSoftDeleted: Boolean = false
)

@HiltViewModel
class EntryEditorViewModel @Inject constructor(
    private val entryRepository: EntryRepository,
    private val tagRepository: TagRepository,
    private val personRepository: PersonRepository,
    private val clock: Clock
) : ViewModel() {

    private val _uiState = MutableStateFlow(EntryEditorUiState())
    val uiState: StateFlow<EntryEditorUiState> = _uiState.asStateFlow()

    private var initializedKey: String? = null
    private var createdAtUtc: Long = 0L
    private var hasPersistedRow: Boolean = false

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)

    fun load(entryId: String?, initialKind: String) {
        val key = "${entryId.orEmpty()}:$initialKind"
        if (initializedKey == key) return
        initializedKey = key

        viewModelScope.launch {
            val nowEpoch = clock.nowEpochMs()
            if (entryId != null) {
                val existing = entryRepository.getById(entryId)
                if (existing != null) {
                    createdAtUtc = existing.createdAtUtc
                    hasPersistedRow = true
                    val tags = entryRepository.getTagsForEntry(existing.id)
                    val people = entryRepository.getPeopleForEntry(existing.id)
                    val doc = RichTextCodec.decode(
                        rawBodyDelta = existing.bodyDelta,
                        fallbackPlainText = existing.bodyPlain
                    )
                    _uiState.value = EntryEditorUiState(
                        entryId = existing.id,
                        kind = existing.kind,
                        isNew = false,
                        title = existing.title,
                        document = doc,
                        localDate = existing.localDate,
                        localTime = existing.localTime,
                        location = existing.location.orEmpty(),
                        isFavorite = existing.isFavorite == 1,
                        isPinned = existing.isPinned == 1,
                        tags = tags,
                        people = people,
                        isDirty = false,
                        isInitialized = true
                    )
                    return@launch
                }
            }

            // Initialize blank draft
            val newId = UUID.randomUUID().toString()
            createdAtUtc = nowEpoch
            hasPersistedRow = false
            val defaultDate = if (initialKind == "story") clock.today().toString() else null
            val defaultTime = clock.nowTime().format(timeFormatter)
            _uiState.value = EntryEditorUiState(
                entryId = newId,
                kind = initialKind,
                isNew = true,
                title = "",
                document = RichTextDocument(),
                localDate = defaultDate,
                localTime = defaultTime,
                location = "",
                isFavorite = false,
                isPinned = false,
                tags = emptyList(),
                people = emptyList(),
                isDirty = false,
                isInitialized = true
            )
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, isDirty = true) }
    }

    fun onDocumentChange(document: RichTextDocument) {
        _uiState.update { it.copy(document = document, isDirty = true) }
    }

    fun toggleFavorite() {
        _uiState.update { it.copy(isFavorite = !it.isFavorite, isDirty = true) }
    }

    fun togglePinned() {
        _uiState.update { it.copy(isPinned = !it.isPinned, isDirty = true) }
    }

    fun addTag(rawName: String) {
        if (rawName.isBlank()) return
        viewModelScope.launch {
            ensurePersistedForCrossRef()
            val tag = tagRepository.getOrCreate(rawName)
            val entryId = _uiState.value.entryId
            entryRepository.linkTag(entryId, tag.id)
            val refreshed = entryRepository.getTagsForEntry(entryId)
            _uiState.update { it.copy(tags = refreshed) }
        }
    }

    fun removeTag(tagId: String) {
        viewModelScope.launch {
            val entryId = _uiState.value.entryId
            entryRepository.unlinkTag(entryId, tagId)
            val refreshed = entryRepository.getTagsForEntry(entryId)
            _uiState.update { it.copy(tags = refreshed) }
        }
    }

    fun addPerson(rawName: String) {
        if (rawName.isBlank()) return
        viewModelScope.launch {
            ensurePersistedForCrossRef()
            val person = personRepository.getOrCreate(rawName)
            val entryId = _uiState.value.entryId
            entryRepository.linkPerson(entryId, person.id)
            val refreshed = entryRepository.getPeopleForEntry(entryId)
            _uiState.update { it.copy(people = refreshed) }
        }
    }

    fun removePerson(personId: String) {
        viewModelScope.launch {
            val entryId = _uiState.value.entryId
            entryRepository.unlinkPerson(entryId, personId)
            val refreshed = entryRepository.getPeopleForEntry(entryId)
            _uiState.update { it.copy(people = refreshed) }
        }
    }

    fun updateLocation(rawLocation: String) {
        _uiState.update { it.copy(location = rawLocation.trim(), isDirty = true) }
    }

    fun save(onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            val state = _uiState.value
            if (!state.isInitialized || state.isSoftDeleted || state.entryId.isEmpty()) {
                onSaved()
                return@launch
            }
            if (state.title.isBlank() && state.document.text.isBlank()) {
                if (hasPersistedRow) {
                    entryRepository.hardDelete(state.entryId)
                    hasPersistedRow = false
                }
                _uiState.update { it.copy(isDirty = false) }
                onSaved()
                return@launch
            }
            persistState(state)
            _uiState.update { it.copy(isDirty = false, isNew = false) }
            onSaved()
        }
    }

    fun discardAndClose(onDone: () -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            if (state.title.isBlank() && state.document.text.isBlank() && hasPersistedRow) {
                entryRepository.hardDelete(state.entryId)
                hasPersistedRow = false
            }
            onDone()
        }
    }

    fun deleteToTrash(onDone: () -> Unit) {
        viewModelScope.launch {
            val state = _uiState.value
            if (hasPersistedRow && state.entryId.isNotEmpty()) {
                entryRepository.softDelete(state.entryId)
            }
            _uiState.update { it.copy(isSoftDeleted = true, isDirty = false) }
            onDone()
        }
    }

    private suspend fun ensurePersistedForCrossRef() {
        if (!hasPersistedRow) {
            persistState(_uiState.value)
        }
    }

    private suspend fun persistState(state: EntryEditorUiState) {
        val now = clock.nowEpochMs()
        val encodedDelta = RichTextCodec.encode(state.document)
        val plainText = state.document.text
        val preview = plainText.trim().replace(Regex("\\s+"), " ").take(200)
        val entity = EntryEntity(
            id = state.entryId,
            kind = state.kind,
            title = state.title.trim(),
            bodyDelta = encodedDelta,
            bodyPlain = plainText,
            preview = preview,
            localDate = state.localDate ?: if (state.kind == "story") clock.today().toString() else null,
            localTime = state.localTime ?: clock.nowTime().format(timeFormatter),
            tzName = clock.zoneId().id,
            location = state.location.ifBlank { null },
            isPinned = if (state.isPinned) 1 else 0,
            isFavorite = if (state.isFavorite) 1 else 0,
            eventId = null,
            createdAtUtc = if (createdAtUtc == 0L) now else createdAtUtc,
            updatedAtUtc = now,
            deletedAtUtc = null
        )
        entryRepository.upsert(entity)
        hasPersistedRow = true
    }
}
