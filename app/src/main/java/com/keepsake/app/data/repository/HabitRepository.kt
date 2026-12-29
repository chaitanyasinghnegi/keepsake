package com.keepsake.app.data.repository

import com.keepsake.app.data.db.dao.HabitDao
import com.keepsake.app.data.db.entities.HabitEntity
import com.keepsake.app.data.db.entities.HabitLogEntity
import com.keepsake.app.domain.Clock
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepository @Inject constructor(
    private val habitDao: HabitDao,
    private val clock: Clock
) {
    fun observeActive(): Flow<List<HabitEntity>> = habitDao.observeActive()

    fun observeLogsInRange(fromDate: LocalDate, toDate: LocalDate): Flow<List<HabitLogEntity>> =
        habitDao.observeLogsInRange(fromDate.toString(), toDate.toString())

    suspend fun save(
        existingId: String?,
        title: String,
        frequencyType: String = "daily",
        targetCount: Int = 1,
        scheduleDay: Int? = null
    ) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val existing = existingId?.let { habitDao.getById(it) }
        val normalizedTarget = targetCount.coerceIn(1, 20)
        val normalizedDay = when (frequencyType) {
            "weekly" -> (scheduleDay ?: clock.today().dayOfWeek.value).coerceIn(1, 7)
            "monthly" -> (scheduleDay ?: clock.today().dayOfMonth).coerceIn(1, 31)
            else -> null
        }

        val entity = HabitEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            title = trimmed,
            sortOrder = existing?.sortOrder ?: habitDao.nextSortOrder(),
            createdAtUtc = existing?.createdAtUtc ?: clock.nowEpochMs(),
            archivedAtUtc = null,
            frequencyType = frequencyType,
            targetCount = normalizedTarget,
            scheduleDay = normalizedDay
        )
        habitDao.upsert(entity)
    }

    suspend fun rename(id: String, title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        habitDao.rename(id, trimmed)
    }

    suspend fun delete(id: String) {
        habitDao.deleteById(id)
    }

    suspend fun toggleOrIncrement(habitId: String, date: LocalDate, targetCount: Int) {
        val dateStr = date.toString()
        val existing = habitDao.getLog(habitId, dateStr)
        if (targetCount <= 1) {
            if (existing != null && existing.completedCount >= 1) {
                habitDao.deleteLog(habitId, dateStr)
            } else {
                habitDao.insertLog(
                    HabitLogEntity(
                        habitId = habitId,
                        localDate = dateStr,
                        completedAtUtc = clock.nowEpochMs(),
                        completedCount = 1
                    )
                )
            }
        } else {
            val nextCount = (existing?.completedCount ?: 0) + 1
            if (nextCount > targetCount) {
                // Wrap back to 0 when tapping past target
                habitDao.deleteLog(habitId, dateStr)
            } else {
                habitDao.insertLog(
                    HabitLogEntity(
                        habitId = habitId,
                        localDate = dateStr,
                        completedAtUtc = clock.nowEpochMs(),
                        completedCount = nextCount
                    )
                )
            }
        }
    }

    suspend fun decrement(habitId: String, date: LocalDate) {
        val dateStr = date.toString()
        val existing = habitDao.getLog(habitId, dateStr) ?: return
        val nextCount = existing.completedCount - 1
        if (nextCount <= 0) {
            habitDao.deleteLog(habitId, dateStr)
        } else {
            habitDao.insertLog(existing.copy(completedCount = nextCount))
        }
    }
}
