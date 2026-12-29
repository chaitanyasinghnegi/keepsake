package com.keepsake.app.ui.screens.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.app.data.db.dao.PomodoroDao
import com.keepsake.app.data.db.entities.HabitEntity
import com.keepsake.app.data.repository.HabitRepository
import com.keepsake.app.data.repository.SettingRepository
import com.keepsake.app.domain.Clock
import com.keepsake.app.domain.StreakCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class HabitItemUi(
    val id: String,
    val title: String,
    val frequencyType: String,
    val cadenceLabel: String,
    val targetCount: Int,
    val todayCount: Int,
    val isDueToday: Boolean,
    val streakDays: Int,
    val last7Days: List<Boolean>,
    val completedToday: Boolean,
    val entity: HabitEntity
)

data class FocusUiState(
    val habits: List<HabitItemUi> = emptyList(),
    val todayCompletedCount: Int = 0,
    val dueHabitsCount: Int = 0,
    val timerPresetMinutes: List<Int> = listOf(25, 45, 60),
    val isLoading: Boolean = true
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    @Suppress("unused") private val pomodoroDao: PomodoroDao,
    private val settingRepository: SettingRepository,
    private val clock: Clock
) : ViewModel() {

    private val today: LocalDate = clock.today()
    private val logsFrom: LocalDate = today.minusDays(365)

    val uiState: StateFlow<FocusUiState> = combine(
        habitRepository.observeActive(),
        habitRepository.observeLogsInRange(logsFrom, today),
        settingRepository.observe(SettingRepository.KEY_TIMER_PRESETS)
    ) { habits, logs, rawPresets ->
        val logsByHabit = logs.groupBy { it.habitId }.mapValues { (_, list) ->
            list.mapNotNull { log ->
                val date = runCatching { LocalDate.parse(log.localDate) }.getOrNull() ?: return@mapNotNull null
                date to log.completedCount
            }.toMap()
        }

        val items = habits.map { habit ->
            val countsMap = logsByHabit[habit.id].orEmpty()
            val streak = StreakCalculator.calculateForTarget(countsMap, habit.targetCount, today)
            val todayCount = countsMap[today] ?: 0
            val isDue = StreakCalculator.isDueOn(today, habit.frequencyType, habit.scheduleDay)
            val cadenceLabel = when (habit.frequencyType) {
                "monthly" -> "Monthly"
                "weekly" -> "Weekly"
                else -> "Daily"
            }
            HabitItemUi(
                id = habit.id,
                title = habit.title,
                frequencyType = habit.frequencyType,
                cadenceLabel = cadenceLabel,
                targetCount = habit.targetCount.coerceAtLeast(1),
                todayCount = todayCount,
                isDueToday = isDue,
                streakDays = streak.currentStreak,
                last7Days = streak.last7Days,
                completedToday = todayCount >= habit.targetCount.coerceAtLeast(1),
                entity = habit
            )
        }

        val dueItems = items.filter { it.isDueToday }
        val presets = rawPresets
            ?.split(",")
            ?.mapNotNull { it.trim().toIntOrNull() }
            ?.filter { it in 1..599 }
            ?.distinct()
            ?.takeIf { it.isNotEmpty() }
            ?: listOf(25, 45, 60)

        FocusUiState(
            habits = items,
            todayCompletedCount = dueItems.count { it.completedToday },
            dueHabitsCount = dueItems.size,
            timerPresetMinutes = presets,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FocusUiState()
    )

    fun saveHabit(
        existingId: String?,
        title: String,
        frequencyType: String,
        targetCount: Int,
        scheduleDay: Int?
    ) {
        viewModelScope.launch {
            habitRepository.save(existingId, title, frequencyType, targetCount, scheduleDay)
        }
    }

    fun deleteHabit(id: String) {
        viewModelScope.launch { habitRepository.delete(id) }
    }

    fun deleteHabits(ids: Set<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { habitRepository.delete(it) }
        }
    }

    fun toggleOrIncrementHabit(habit: HabitItemUi) {
        viewModelScope.launch {
            habitRepository.toggleOrIncrement(habit.id, clock.today(), habit.targetCount)
        }
    }

    fun decrementHabit(habit: HabitItemUi) {
        viewModelScope.launch {
            habitRepository.decrement(habit.id, clock.today())
        }
    }

    fun addTimerPreset(minutes: Int) {
        val clamped = minutes.coerceIn(1, 599)
        viewModelScope.launch {
            val current = uiState.value.timerPresetMinutes
            val updated = (current + clamped).distinct()
            settingRepository.set(SettingRepository.KEY_TIMER_PRESETS, updated.joinToString(","))
        }
    }

    fun deleteTimerPresets(minutesToDelete: Set<Int>) {
        if (minutesToDelete.isEmpty()) return
        viewModelScope.launch {
            val remaining = uiState.value.timerPresetMinutes.filterNot { it in minutesToDelete }
            val safe = remaining.ifEmpty { listOf(25) }
            settingRepository.set(SettingRepository.KEY_TIMER_PRESETS, safe.joinToString(","))
        }
    }
}
