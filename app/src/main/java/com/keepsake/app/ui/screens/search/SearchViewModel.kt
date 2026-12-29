package com.keepsake.app.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.app.data.db.dao.SearchDao
import com.keepsake.app.data.repository.EntryRepository
import com.keepsake.app.data.repository.EventRepository
import com.keepsake.app.domain.SearchQueryBuilder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

enum class SearchHitKind(val label: String) {
    Story("Story"),
    Note("Note"),
    Event("Event")
}

data class SearchHitUi(
    val id: String,
    val kind: SearchHitKind,
    val rawTitle: String,
    val rawSnippet: String,
    val dateLabel: String,
    val sortDateKey: String,
    val isFavorite: Boolean,
    val rank: Double
)

data class SearchUiState(
    val query: String = "",
    val selectedFilter: String = "All",
    val sortIndex: Int = 0, // 0=Relevance, 1=Newest, 2=Oldest
    val hits: List<SearchHitUi> = emptyList(),
    val isSearching: Boolean = false
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchDao: SearchDao,
    private val entryRepository: EntryRepository,
    private val eventRepository: EventRepository
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow("All")
    private val sortFlow = MutableStateFlow(0)
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)

    private val rawHitsFlow = queryFlow
        .debounce(250L)
        .mapLatest { rawQuery -> executeSearch(rawQuery) }

    val uiState: StateFlow<SearchUiState> = combine(
        queryFlow,
        filterFlow,
        sortFlow,
        rawHitsFlow
    ) { query, filter, sortIndex, rawHits ->
        val filtered = rawHits.filter { hit ->
            when (filter) {
                "Stories" -> hit.kind == SearchHitKind.Story
                "Notes" -> hit.kind == SearchHitKind.Note
                "Events" -> hit.kind == SearchHitKind.Event
                "Favorites" -> hit.isFavorite
                else -> true
            }
        }

        val sorted = when (sortIndex) {
            1 -> filtered.sortedByDescending { it.sortDateKey }
            2 -> filtered.sortedBy { it.sortDateKey }
            else -> filtered.sortedBy { it.rank }
        }

        SearchUiState(
            query = query,
            selectedFilter = filter,
            sortIndex = sortIndex,
            hits = sorted,
            isSearching = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState()
    )

    fun onQueryChange(value: String) {
        queryFlow.value = value
    }

    fun selectFilter(filter: String) {
        filterFlow.value = filter
    }

    fun cycleSort() {
        sortFlow.value = (sortFlow.value + 1) % 3
    }

    private suspend fun executeSearch(rawQuery: String): List<SearchHitUi> {
        val queries = SearchQueryBuilder.build(rawQuery)
        if (queries.isBrowseMode || queries.strictQuery == null) {
            return emptyList()
        }

        var rows = runCatching { searchDao.searchFts(queries.strictQuery) }.getOrDefault(emptyList())
        if (rows.isEmpty() && queries.relaxedQuery != null) {
            rows = runCatching { searchDao.searchFts(queries.relaxedQuery) }.getOrDefault(emptyList())
        }

        return rows.mapNotNull { row ->
            when (row.refType) {
                "entry" -> {
                    val entry = entryRepository.getById(row.refId) ?: return@mapNotNull null
                    if (entry.deletedAtUtc != null) return@mapNotNull null
                    val formattedDate = entry.localDate?.let {
                        runCatching { LocalDate.parse(it).format(dateFormatter) }.getOrNull()
                    } ?: ""
                    SearchHitUi(
                        id = entry.id,
                        kind = if (entry.kind == "note") SearchHitKind.Note else SearchHitKind.Story,
                        rawTitle = row.titleHighlight.ifBlank { entry.title.ifBlank { "Untitled" } },
                        rawSnippet = row.bodySnippet.ifBlank { entry.preview },
                        dateLabel = formattedDate,
                        sortDateKey = entry.localDate.orEmpty(),
                        isFavorite = entry.isFavorite == 1,
                        rank = row.rank
                    )
                }
                "event" -> {
                    val event = eventRepository.getById(row.refId) ?: return@mapNotNull null
                    if (event.deletedAtUtc != null) return@mapNotNull null
                    val formattedDate = runCatching {
                        LocalDate.parse(event.startDate).format(dateFormatter)
                    }.getOrDefault(event.startDate)
                    SearchHitUi(
                        id = event.id,
                        kind = SearchHitKind.Event,
                        rawTitle = row.titleHighlight.ifBlank { event.title },
                        rawSnippet = row.bodySnippet.ifBlank { event.notes },
                        dateLabel = formattedDate,
                        sortDateKey = event.startDate,
                        isFavorite = false,
                        rank = row.rank
                    )
                }
                else -> null
            }
        }
    }
}
