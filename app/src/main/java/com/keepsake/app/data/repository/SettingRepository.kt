package com.keepsake.app.data.repository

import com.keepsake.app.data.db.dao.SettingDao
import com.keepsake.app.data.db.entities.SettingEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingRepository @Inject constructor(
    private val settingDao: SettingDao
) {
    suspend fun get(key: String): String? = settingDao.get(key)

    fun observe(key: String): Flow<String?> = settingDao.observe(key)

    suspend fun getAll(): List<SettingEntity> = settingDao.getAll()

    suspend fun set(key: String, value: String) {
        settingDao.set(SettingEntity(key = key, value = value))
    }

    companion object {
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_TEXT_SCALE = "text_scale"
        const val KEY_DEFAULT_REMINDER_TIME = "default_reminder_time"
        const val KEY_WEEK_START = "week_start"
        const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
        const val KEY_POMODORO_FOCUS_MIN = "pomodoro_focus_min"
        const val KEY_POMODORO_BREAK_MIN = "pomodoro_break_min"
        const val KEY_TIMER_PRESETS = "timer_presets"
        const val KEY_LAST_TZ_NAME = "last_tz_name"
        const val KEY_LAST_TRASH_PURGE_UTC = "last_trash_purge_utc"
    }
}
