package com.keepsake.app.ui.screens.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.app.data.db.entities.EventEntity
import com.keepsake.app.data.repository.EntryRepository
import com.keepsake.app.data.repository.EventRepository
import com.keepsake.app.data.repository.SettingRepository
import com.keepsake.app.domain.Clock
import com.keepsake.app.domain.CountdownFormatter
import com.keepsake.app.domain.RecurrenceEngine
import com.keepsake.app.domain.RecurrenceFreq
import com.keepsake.app.domain.RecurrenceSpec
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class EventOccurrenceUi(
    val eventId: String,
    val title: String,
    val category: String,
    val occurrenceDate: LocalDate,
    val countdownPrimary: String,
    val countdownSecondary: String,
    val isToday: Boolean,
    val subtitle: String,
    val repeats: Boolean,
    val entity: EventEntity
)

data class CalendarDayCellUi(
    val date: LocalDate,
    val label: String,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val hasEvent: Boolean,
    val hasStory: Boolean
)

data class EventsUiState(
    val greeting: String = "Good morning",
    val monthHeader: String = "",
    val weekStartMon: Boolean = true,
    val weekdayLabels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
    val compactWeek: List<CalendarDayCellUi> = emptyList(),
    val fullMonthWeeks: List<List<CalendarDayCellUi>> = emptyList(),
    val upcomingEvents: List<EventOccurrenceUi> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class EventsViewModel @Inject constructor(
    private val eventRepository: EventRepository,
    private val entryRepository: EntryRepository,
    private val settingRepository: SettingRepository,
    private val clock: Clock
) : ViewModel() {

    private val weekOffset = MutableStateFlow(0)
    private val monthOffset = MutableStateFlow(0)
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH)

    fun shiftWeek(delta: Int) {
        weekOffset.value += delta
    }

    fun shiftMonth(delta: Int) {
        monthOffset.value += delta
    }

    val uiState: StateFlow<EventsUiState> = combine(
        eventRepository.observeActive(),
        entryRepository.observeStories(),
        settingRepository.observe(SettingRepository.KEY_WEEK_START),
        weekOffset,
        monthOffset
    ) { events, stories, weekStartRaw, wOffset, mOffset ->
        val today = clock.today()
        val month = YearMonth.from(today).plusMonths(mOffset.toLong())
        val weekStartMon = weekStartRaw != "sun"
        val firstDayOfWeek = if (weekStartMon) DayOfWeek.MONDAY else DayOfWeek.SUNDAY
        val weekdayLabels = if (weekStartMon) {
            listOf("M", "T", "W", "T", "F", "S", "S")
        } else {
            listOf("S", "M", "T", "W", "T", "F", "S")
        }

        // Collect active story dates
        val storyDates = stories.mapNotNull { entry ->
            entry.localDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        }.toSet()

        // Displayed week strip containing today shifted by wOffset weeks
        val todayShift = (today.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val weekStartDate = today.minusDays(todayShift.toLong()).plusWeeks(wOffset.toLong())
        val weekEndDate = weekStartDate.plusDays(6)

        // Expand events across the union of displayed month grid and displayed week strip
        val gridStart = month.atDay(1).let { d ->
            val shift = (d.dayOfWeek.value - firstDayOfWeek.value + 7) % 7
            d.minusDays(shift.toLong())
        }
        val gridEnd = gridStart.plusDays(41)
        val dotRangeStart = minOf(gridStart, weekStartDate)
        val dotRangeEnd = maxOf(gridEnd, weekEndDate)

        val eventDatesInGrid = mutableSetOf<LocalDate>()
        val upcoming = mutableListOf<EventOccurrenceUi>()

        val horizonEnd = today.plusDays(366)

        for (event in events) {
            val startDate = runCatching { LocalDate.parse(event.startDate) }.getOrNull() ?: continue
            val freq = RecurrenceFreq.fromDb(event.recFreq)
            val until = event.recUntil?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val spec = RecurrenceSpec(
                startDate = startDate,
                freq = freq,
                interval = event.recInterval.coerceAtLeast(1),
                until = until
            )

            // Dots for both displayed week strip & month grid
            eventDatesInGrid.addAll(RecurrenceEngine.expand(spec, dotRangeStart, dotRangeEnd))

            // Next upcoming occurrence for list
            val nextDate = RecurrenceEngine.expand(spec, today, horizonEnd, maxCount = 1).firstOrNull()
                ?: if (freq == RecurrenceFreq.NONE) startDate else continue

            val relative = CountdownFormatter.formatRelative(today, nextDate)
            val milestone = CountdownFormatter.formatMilestoneLabel(nextDate, startDate, event.category, freq)
            val primary = milestone ?: relative
            val secondary = when {
                milestone != null -> relative
                event.allDay == 0 && !event.startTime.isNullOrBlank() -> event.startTime
                else -> "All day"
            }

            val subtitleParts = buildList {
                add(nextDate.format(shortDateFormatter))
                if (!event.location.isNullOrBlank()) add(event.location)
                if (freq != RecurrenceFreq.NONE) add(freq.dbValue.replaceFirstChar { it.uppercase() })
            }

            upcoming.add(
                EventOccurrenceUi(
                    eventId = event.id,
                    title = event.title,
                    category = event.category.replaceFirstChar { it.uppercase() },
                    occurrenceDate = nextDate,
                    countdownPrimary = primary,
                    countdownSecondary = secondary,
                    isToday = nextDate == today,
                    subtitle = subtitleParts.joinToString(" · "),
                    repeats = freq != RecurrenceFreq.NONE,
                    entity = event
                )
            )
        }

        val sortedUpcoming = upcoming.sortedWith(compareBy({ it.occurrenceDate }, { it.entity.startTime ?: "" }))

        val compactWeek = (0..6).map { offset ->
            val d = weekStartDate.plusDays(offset.toLong())
            CalendarDayCellUi(
                date = d,
                label = d.dayOfMonth.toString(),
                isCurrentMonth = YearMonth.from(d) == YearMonth.from(weekStartDate),
                isToday = d == today,
                hasEvent = d in eventDatesInGrid,
                hasStory = d in storyDates
            )
        }

        // Build full month grid (5 or 6 rows)
        val totalDaysInMonth = month.lengthOfMonth()
        val leadingOffset = (month.atDay(1).dayOfWeek.value - firstDayOfWeek.value + 7) % 7
        val rowCount = if (leadingOffset + totalDaysInMonth > 35) 6 else 5
        val fullMonthWeeks = (0 until rowCount).map { row ->
            (0..6).map { col ->
                val d = gridStart.plusDays((row * 7 + col).toLong())
                CalendarDayCellUi(
                    date = d,
                    label = d.dayOfMonth.toString(),
                    isCurrentMonth = YearMonth.from(d) == month,
                    isToday = d == today,
                    hasEvent = d in eventDatesInGrid,
                    hasStory = d in storyDates
                )
            }
        }

        val hour = clock.nowTime().hour
        val greeting = when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }

        EventsUiState(
            greeting = greeting,
            monthHeader = month.format(monthFormatter).uppercase(Locale.ENGLISH),
            weekStartMon = weekStartMon,
            weekdayLabels = weekdayLabels,
            compactWeek = compactWeek,
            fullMonthWeeks = fullMonthWeeks,
            upcomingEvents = sortedUpcoming,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EventsUiState()
    )

    fun saveEvent(
        existingId: String?,
        title: String,
        startDate: String,
        allDay: Boolean,
        startTime: String?,
        category: String,
        recFreq: String,
        recInterval: Int,
        recUntil: String?,
        location: String?,
        notes: String
    ) {
        if (title.isBlank()) return
        val normalizedDate = runCatching { LocalDate.parse(startDate.trim()) }.getOrNull()?.toString()
            ?: clock.today().toString()
        val normalizedTime = if (allDay) null else startTime?.trim()?.ifBlank { "09:00" } ?: "09:00"
        val normalizedUntil = recUntil?.trim()?.takeIf { it.isNotEmpty() }?.let {
            runCatching { LocalDate.parse(it).toString() }.getOrNull()
        }

        viewModelScope.launch {
            val now = clock.nowEpochMs()
            val existing = existingId?.let { eventRepository.getById(it) }
            val entity = EventEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                title = title.trim(),
                notes = notes.trim(),
                category = category.lowercase(Locale.ENGLISH),
                startDate = normalizedDate,
                startTime = normalizedTime,
                endTime = existing?.endTime,
                allDay = if (allDay) 1 else 0,
                recFreq = recFreq.lowercase(Locale.ENGLISH),
                recInterval = recInterval.coerceAtLeast(1),
                recUntil = normalizedUntil,
                location = location?.trim()?.ifBlank { null },
                personId = existing?.personId,
                createdAtUtc = existing?.createdAtUtc ?: now,
                updatedAtUtc = now,
                deletedAtUtc = null
            )
            eventRepository.upsert(entity)
        }
    }

    fun deleteEvent(eventId: String) {
        viewModelScope.launch {
            eventRepository.softDelete(eventId)
        }
    }

    fun deleteMany(eventIds: Set<String>) {
        viewModelScope.launch {
            for (id in eventIds) {
                eventRepository.softDelete(id)
            }
        }
    }

    suspend fun getEventById(eventId: String): EventEntity? = eventRepository.getById(eventId)
}
