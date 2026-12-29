package com.keepsake.app.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.keepsake.app.data.repository.EntryRepository
import com.keepsake.app.data.repository.EventRepository
import com.keepsake.app.data.repository.PersonRepository
import com.keepsake.app.data.repository.SearchIndexer
import com.keepsake.app.data.repository.SettingRepository
import com.keepsake.app.data.repository.TagRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class ProfileUiState(
    val tagCount: Int = 0,
    val personCount: Int = 0,
    val trashCount: Int = 0,
    val themeMode: String = "dark",
    val textScale: String = "small",
    val weekStart: String = "mon",
    val defaultReminderTime: String = "09:00",
    val appLockEnabled: Boolean = false
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val settingRepository: SettingRepository,
    tagRepository: TagRepository,
    personRepository: PersonRepository,
    entryRepository: EntryRepository,
    eventRepository: EventRepository,
    private val searchIndexer: SearchIndexer
) : ViewModel() {

    private val countsFlow = combine(
        tagRepository.observeAll(),
        personRepository.observeAll(),
        entryRepository.observeTrash(),
        eventRepository.observeTrash()
    ) { tags, people, trashedEntries, trashedEvents ->
        Triple(tags.size, people.size, trashedEntries.size + trashedEvents.size)
    }

    private val prefsFlow = combine(
        settingRepository.observe(SettingRepository.KEY_THEME_MODE),
        settingRepository.observe(SettingRepository.KEY_TEXT_SCALE),
        settingRepository.observe(SettingRepository.KEY_WEEK_START),
        settingRepository.observe(SettingRepository.KEY_DEFAULT_REMINDER_TIME),
        settingRepository.observe(SettingRepository.KEY_APP_LOCK_ENABLED)
    ) { theme, textScale, weekStart, reminderTime, appLock ->
        listOf(theme ?: "dark", textScale ?: "small", weekStart ?: "mon", reminderTime ?: "09:00", appLock ?: "0")
    }

    val uiState: StateFlow<ProfileUiState> = combine(countsFlow, prefsFlow) { counts, prefs ->
        ProfileUiState(
            tagCount = counts.first,
            personCount = counts.second,
            trashCount = counts.third,
            themeMode = prefs[0],
            textScale = prefs[1],
            weekStart = prefs[2],
            defaultReminderTime = prefs[3],
            appLockEnabled = prefs[4] == "1"
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ProfileUiState()
    )

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            settingRepository.set(SettingRepository.KEY_THEME_MODE, mode)
        }
    }

    fun setTextScale(scale: String) {
        viewModelScope.launch {
            settingRepository.set(SettingRepository.KEY_TEXT_SCALE, scale)
        }
    }

    fun setWeekStart(weekStart: String) {
        viewModelScope.launch {
            settingRepository.set(SettingRepository.KEY_WEEK_START, weekStart)
        }
    }

    fun setDefaultReminderTime(time: String) {
        viewModelScope.launch {
            settingRepository.set(SettingRepository.KEY_DEFAULT_REMINDER_TIME, time)
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingRepository.set(SettingRepository.KEY_APP_LOCK_ENABLED, if (enabled) "1" else "0")
        }
    }

    fun rebuildSearchIndex(onComplete: () -> Unit) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                searchIndexer.rebuildAll()
            }
            onComplete()
        }
    }
}
