package com.keepsake.app.ui.screens.manage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.app.data.repository.EntryRepository
import com.keepsake.app.data.repository.EventRepository
import com.keepsake.app.data.repository.PersonRepository
import com.keepsake.app.data.repository.TagRepository
import com.keepsake.app.domain.Clock
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NamedCountItemUi(
    val id: String,
    val name: String,
    val count: Int
)

data class TrashItemUi(
    val id: String,
    val isEvent: Boolean,
    val title: String,
    val kindLabel: String,
    val daysRemaining: Int
)

@HiltViewModel
class ManageViewModel @Inject constructor(
    private val tagRepository: TagRepository,
    private val personRepository: PersonRepository,
    private val entryRepository: EntryRepository,
    private val eventRepository: EventRepository,
    private val clock: Clock
) : ViewModel() {

    val tags: StateFlow<List<NamedCountItemUi>> = tagRepository.observeAll()
        .map { list ->
            list.map { tag ->
                NamedCountItemUi(
                    id = tag.id,
                    name = tag.name,
                    count = tagRepository.usageCount(tag.id)
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val people: StateFlow<List<NamedCountItemUi>> = personRepository.observeAll()
        .map { list ->
            list.map { person ->
                NamedCountItemUi(
                    id = person.id,
                    name = person.name,
                    count = personRepository.usageCount(person.id)
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashItems: StateFlow<List<TrashItemUi>> = combine(
        entryRepository.observeTrash(),
        eventRepository.observeTrash()
    ) { entries, events ->
        val now = clock.nowEpochMs()
        val entryItems = entries.map { e ->
            TrashItemUi(
                id = e.id,
                isEvent = false,
                title = e.title.ifBlank { if (e.kind == "note") "Untitled note" else "Untitled story" },
                kindLabel = if (e.kind == "note") "Note" else "Story",
                daysRemaining = remainingDays(now, e.deletedAtUtc ?: now)
            )
        }
        val eventItems = events.map { ev ->
            TrashItemUi(
                id = ev.id,
                isEvent = true,
                title = ev.title,
                kindLabel = "Event",
                daysRemaining = remainingDays(now, ev.deletedAtUtc ?: now)
            )
        }
        (entryItems + eventItems).sortedBy { it.daysRemaining }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun renameTag(id: String, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { tagRepository.rename(id, newName) }
    }

    fun deleteTag(id: String) {
        viewModelScope.launch { tagRepository.delete(id) }
    }

    fun renamePerson(id: String, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { personRepository.update(id, newName, "") }
    }

    fun deletePerson(id: String) {
        viewModelScope.launch { personRepository.delete(id) }
    }

    fun restoreTrashItem(item: TrashItemUi) {
        viewModelScope.launch {
            if (item.isEvent) eventRepository.restore(item.id) else entryRepository.restore(item.id)
        }
    }

    fun deleteForever(item: TrashItemUi) {
        viewModelScope.launch {
            if (item.isEvent) eventRepository.hardDelete(item.id) else entryRepository.hardDelete(item.id)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            for (item in trashItems.value) {
                if (item.isEvent) eventRepository.hardDelete(item.id) else entryRepository.hardDelete(item.id)
            }
        }
    }

    private fun remainingDays(nowMs: Long, deletedAtMs: Long): Int {
        val elapsedDays = ((nowMs - deletedAtMs) / 86_400_000L).toInt().coerceAtLeast(0)
        return (30 - elapsedDays).coerceAtLeast(0)
    }
}
