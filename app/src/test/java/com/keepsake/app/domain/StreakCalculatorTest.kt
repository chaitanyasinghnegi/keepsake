package com.keepsake.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    private val today = LocalDate.of(2026, 12, 29)

    @Test
    fun emptyLogsGiveZeroStreakAndAllFalseDots() {
        val result = StreakCalculator.calculate(emptySet(), today)
        assertEquals(0, result.currentStreak)
        assertEquals(List(7) { false }, result.last7Days)
    }

    @Test
    fun activeStreakIncludingTodayCountsAllConsecutiveDays() {
        val dates = setOf(
            today,
            today.minusDays(1),
            today.minusDays(2),
            today.minusDays(3)
        )
        val result = StreakCalculator.calculate(dates, today)
        assertEquals(4, result.currentStreak)
        assertEquals(listOf(false, false, false, true, true, true, true), result.last7Days)
    }

    @Test
    fun activeStreakEndingYesterdayIsPreservedUntilEndOfToday() {
        val dates = setOf(
            today.minusDays(1),
            today.minusDays(2),
            today.minusDays(3)
        )
        val result = StreakCalculator.calculate(dates, today)
        assertEquals(3, result.currentStreak)
        assertEquals(listOf(false, false, false, true, true, true, false), result.last7Days)
    }

    @Test
    fun brokenStreakStopsAtGap() {
        val dates = setOf(
            today,
            today.minusDays(2),
            today.minusDays(3)
        )
        val result = StreakCalculator.calculate(dates, today)
        assertEquals(1, result.currentStreak)
        assertEquals(listOf(false, false, false, true, true, false, true), result.last7Days)
    }

    @Test
    fun sevenDayDotsAreOrderedOldestToNewest() {
        val dates = setOf(today.minusDays(6), today)
        val result = StreakCalculator.calculate(dates, today)
        assertEquals(1, result.currentStreak)
        assertEquals(listOf(true, false, false, false, false, false, true), result.last7Days)
    }

    @Test
    fun counterHabitOnlyCountsDayCompletedWhenTargetReached() {
        val logCounts = mapOf(
            today to 3,                 // incomplete (target 8)
            today.minusDays(1) to 8,    // complete
            today.minusDays(2) to 10    // complete (exceeds target)
        )
        val result = StreakCalculator.calculateForTarget(logCounts, targetCount = 8, today = today)
        assertEquals(2, result.currentStreak)
        assertEquals(listOf(false, false, false, false, true, true, false), result.last7Days)
    }

    @Test
    fun counterHabitIncludesTodayOnceTargetIsMet() {
        val logCounts = mapOf(
            today to 8,
            today.minusDays(1) to 8
        )
        val result = StreakCalculator.calculateForTarget(logCounts, targetCount = 8, today = today)
        assertEquals(2, result.currentStreak)
        assertEquals(listOf(false, false, false, false, false, true, true), result.last7Days)
    }

    @Test
    fun isDueOnRespectsDailyWeeklyMonthlyAndLegacyAlternate() {
        assertTrue(StreakCalculator.isDueOn(today, "daily", null))
        assertTrue(StreakCalculator.isDueOn(today.plusDays(1), "daily", null))

        // Legacy 'alternate' gracefully falls back to daily
        assertTrue(StreakCalculator.isDueOn(today, "alternate", today.dayOfYear))
        assertTrue(StreakCalculator.isDueOn(today.plusDays(1), "alternate", today.dayOfYear))

        // Weekly checks day-of-week value (1=Mon..7=Sun)
        val dow = today.dayOfWeek.value
        assertTrue(StreakCalculator.isDueOn(today, "weekly", dow))
        assertFalse(StreakCalculator.isDueOn(today.plusDays(1), "weekly", dow))
        assertTrue(StreakCalculator.isDueOn(today.plusDays(7), "weekly", dow))

        // Monthly checks day-of-month clamped to the month's last day
        assertTrue(StreakCalculator.isDueOn(LocalDate.of(2026, 12, 31), "monthly", 31))
        assertFalse(StreakCalculator.isDueOn(LocalDate.of(2026, 12, 30), "monthly", 31))
        // Clamps 31st -> 30th in November and 28th in non-leap Feb
        assertTrue(StreakCalculator.isDueOn(LocalDate.of(2026, 11, 30), "monthly", 31))
        assertTrue(StreakCalculator.isDueOn(LocalDate.of(2026, 2, 28), "monthly", 31))
        assertFalse(StreakCalculator.isDueOn(LocalDate.of(2026, 2, 27), "monthly", 31))
    }
}
