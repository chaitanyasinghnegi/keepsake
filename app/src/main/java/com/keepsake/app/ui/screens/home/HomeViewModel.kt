package com.keepsake.app.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.app.data.db.entities.EntryEntity
import com.keepsake.app.data.repository.EntryRepository
import com.keepsake.app.data.repository.PersonRepository
import com.keepsake.app.data.repository.TagRepository
import com.keepsake.app.domain.Clock
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class StoryItemUi(
    val id: String,
    val monthKey: String,
    val monthHeader: String,
    val dayOfWeek: String,
    val dayNumber: String,
    val isToday: Boolean,
    val title: String,
    val preview: String,
    val bodyDelta: String,
    val updatedAtUtc: Long,
    val isFavorite: Boolean,
    val tags: List<String>,
    val people: List<String>
)

data class HomeUiState(
    val selectedMonth: String = "All",
    val availableMonths: List<String> = listOf("All"),
    val stories: List<StoryItemUi> = emptyList(),
    val greeting: String = "Good morning",
    val isLoading: Boolean = true
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val entryRepository: EntryRepository,
    @Suppress("unused") private val tagRepository: TagRepository,
    @Suppress("unused") private val personRepository: PersonRepository,
    private val clock: Clock
) : ViewModel() {

    private val selectedMonth = MutableStateFlow("All")
    private val monthKeyFormatter = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)
    private val monthHeaderFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val dowFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)

    val uiState: StateFlow<HomeUiState> = combine(
        entryRepository.observeStories(),
        selectedMonth
    ) { entries, activeMonth ->
        val today = clock.today()
        val mapped = entries.map { entity ->
            val tags = entryRepository.getTagNamesForEntry(entity.id).map { "#$it" }
            val people = entryRepository.getPersonNamesForEntry(entity.id)
            entity.toStoryUi(today, tags, people)
        }
        val months = listOf("All") + mapped.map { it.monthKey }.distinct()
        val effectiveMonth = if (activeMonth in months) activeMonth else "All"
        val filtered = if (effectiveMonth == "All") {
            mapped
        } else {
            mapped.filter { it.monthKey == effectiveMonth }
        }

        val hour = clock.nowTime().hour
        val greeting = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }

        HomeUiState(
            selectedMonth = effectiveMonth,
            availableMonths = months,
            stories = filtered,
            greeting = greeting,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun selectMonth(month: String) {
        selectedMonth.value = month
    }

    fun toggleFavorite(storyId: String) {
        viewModelScope.launch {
            val existing = entryRepository.getById(storyId) ?: return@launch
            val updated = existing.copy(
                isFavorite = if (existing.isFavorite == 1) 0 else 1,
                updatedAtUtc = clock.nowEpochMs()
            )
            entryRepository.upsert(updated)
        }
    }

    fun deleteMany(storyIds: Set<String>) {
        viewModelScope.launch {
            for (id in storyIds) {
                entryRepository.softDelete(id)
            }
        }
    }

    private fun EntryEntity.toStoryUi(
        today: LocalDate,
        tags: List<String>,
        people: List<String>
    ): StoryItemUi {
        val parsedDate = localDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
        val ym = YearMonth.from(parsedDate)
        return StoryItemUi(
            id = id,
            monthKey = ym.format(monthKeyFormatter),
            monthHeader = ym.format(monthHeaderFormatter).uppercase(Locale.ENGLISH),
            dayOfWeek = parsedDate.format(dowFormatter).uppercase(Locale.ENGLISH),
            dayNumber = "%02d".format(parsedDate.dayOfMonth),
            isToday = parsedDate == today,
            title = title.ifBlank { "Untitled story" },
            preview = preview,
            bodyDelta = bodyDelta,
            updatedAtUtc = updatedAtUtc,
            isFavorite = isFavorite == 1,
            tags = tags,
            people = people
        )
    }
}
