package com.keepsake.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RecurrenceEngineTest {

    @Test
    fun yearlyLeapDayClampsToFeb28InNonLeapYears() {
        val spec = RecurrenceSpec(
            startDate = LocalDate.of(2024, 2, 29),
            freq = RecurrenceFreq.YEARLY,
            interval = 1
        )
        val dates = RecurrenceEngine.expand(
            spec = spec,
            fromDate = LocalDate.of(2024, 1, 1),
            toDate = LocalDate.of(2028, 12, 31)
        )
        assertEquals(
            listOf(
                LocalDate.of(2024, 2, 29),
                LocalDate.of(2025, 2, 28),
                LocalDate.of(2026, 2, 28),
                LocalDate.of(2027, 2, 28),
                LocalDate.of(2028, 2, 29)
            ),
            dates
        )
    }

    @Test
    fun monthlyOn31stClampsFromOriginalAnchorDay() {
        val spec = RecurrenceSpec(
            startDate = LocalDate.of(2026, 1, 31),
            freq = RecurrenceFreq.MONTHLY,
            interval = 1
        )
        val dates = RecurrenceEngine.expand(
            spec = spec,
            fromDate = LocalDate.of(2026, 1, 1),
            toDate = LocalDate.of(2026, 5, 31)
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 31),
                LocalDate.of(2026, 2, 28),
                LocalDate.of(2026, 3, 31),
                LocalDate.of(2026, 4, 30),
                LocalDate.of(2026, 5, 31)
            ),
            dates
        )
    }

    @Test
    fun weeklyIntervalTwoJumpsDirectlyToWindow() {
        val spec = RecurrenceSpec(
            startDate = LocalDate.of(2026, 1, 5), // Monday
            freq = RecurrenceFreq.WEEKLY,
            interval = 2
        )
        val dates = RecurrenceEngine.expand(
            spec = spec,
            fromDate = LocalDate.of(2026, 2, 1),
            toDate = LocalDate.of(2026, 3, 5)
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 2, 2),
                LocalDate.of(2026, 2, 16),
                LocalDate.of(2026, 3, 2)
            ),
            dates
        )
    }

    @Test
    fun recUntilEqualToOccurrenceIsInclusive() {
        val spec = RecurrenceSpec(
            startDate = LocalDate.of(2026, 12, 1),
            freq = RecurrenceFreq.DAILY,
            interval = 1,
            until = LocalDate.of(2026, 12, 3)
        )
        val dates = RecurrenceEngine.expand(
            spec = spec,
            fromDate = LocalDate.of(2026, 12, 1),
            toDate = LocalDate.of(2026, 12, 10)
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 2),
                LocalDate.of(2026, 12, 3)
            ),
            dates
        )
    }

    @Test
    fun windowBeforeStartReturnsEmpty() {
        val spec = RecurrenceSpec(
            startDate = LocalDate.of(2026, 12, 29),
            freq = RecurrenceFreq.DAILY,
            interval = 1
        )
        val dates = RecurrenceEngine.expand(
            spec = spec,
            fromDate = LocalDate.of(2026, 12, 1),
            toDate = LocalDate.of(2026, 12, 20)
        )
        assertTrue(dates.isEmpty())
    }

    @Test
    fun expansionCapsAt1000Occurrences() {
        val spec = RecurrenceSpec(
            startDate = LocalDate.of(2020, 1, 1),
            freq = RecurrenceFreq.DAILY,
            interval = 1
        )
        val dates = RecurrenceEngine.expand(
            spec = spec,
            fromDate = LocalDate.of(2020, 1, 1),
            toDate = LocalDate.of(2030, 12, 31)
        )
        assertEquals(1000, dates.size)
    }

    @Test
    fun noneFrequencyReturnsSingleOccurrenceWhenInRange() {
        val spec = RecurrenceSpec(
            startDate = LocalDate.of(2026, 12, 29),
            freq = RecurrenceFreq.NONE
        )
        val inRange = RecurrenceEngine.expand(spec, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))
        val outOfRange = RecurrenceEngine.expand(spec, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31))
        assertEquals(listOf(LocalDate.of(2026, 12, 29)), inRange)
        assertTrue(outOfRange.isEmpty())
    }
}
