package com.keepsake.app.domain

import java.time.LocalDate

data class HabitStreakResult(
    val currentStreak: Int,
    val last7Days: List<Boolean>
)

/**
 * Pure Kotlin habit streak & cadence calculator.
 * Supports daily, weekly, monthly (clamped to month length), and counter (targetCount >= 1) habits.
 * Legacy `'alternate'` rows gracefully behave as `'daily'` without losing data.
 */
object StreakCalculator {

    fun calculate(completedDates: Set<LocalDate>, today: LocalDate): HabitStreakResult {
        var streak = 0
        var cursor = if (today in completedDates) today else today.minusDays(1)
        while (cursor in completedDates) {
            streak += 1
            cursor = cursor.minusDays(1)
        }

        val last7Days = (6 downTo 0).map { daysAgo ->
            today.minusDays(daysAgo.toLong()) in completedDates
        }

        return HabitStreakResult(
            currentStreak = streak,
            last7Days = last7Days
        )
    }

    fun isDueOn(
        date: LocalDate,
        frequencyType: String,
        scheduleDay: Int?
    ): Boolean = when (frequencyType) {
        "weekly" -> {
            val targetDow = (scheduleDay ?: date.dayOfWeek.value).coerceIn(1, 7)
            date.dayOfWeek.value == targetDow
        }
        "monthly" -> {
            val requestedDay = (scheduleDay ?: date.dayOfMonth).coerceIn(1, 31)
            val clampedDay = requestedDay.coerceAtMost(date.lengthOfMonth())
            date.dayOfMonth == clampedDay
        }
        else -> true
    }

    /**
     * Filters [logCounts] to dates where `count >= targetCount`, then calculates streak
     * and the last-7-days boolean array (oldest -> today).
     */
    fun calculateForTarget(
        logCounts: Map<LocalDate, Int>,
        targetCount: Int,
        today: LocalDate
    ): HabitStreakResult {
        val threshold = targetCount.coerceAtLeast(1)
        val completedDates = logCounts.filterValues { it >= threshold }.keys
        return calculate(completedDates, today)
    }
}
