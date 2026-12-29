package com.keepsake.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class CountdownFormatterTest {

    private val today = LocalDate.of(2026, 12, 29)

    @Test
    fun formatsTodayAndTomorrow() {
        assertEquals("Today", CountdownFormatter.formatRelative(today, today))
        assertEquals("Tomorrow", CountdownFormatter.formatRelative(today, today.plusDays(1)))
    }

    @Test
    fun formatsDaysBetween2And99() {
        assertEquals("in 3 days", CountdownFormatter.formatRelative(today, today.plusDays(3)))
        assertEquals("in 99 days", CountdownFormatter.formatRelative(today, today.plusDays(99)))
    }

    @Test
    fun formatsMonthsFor100DaysOrMore() {
        assertEquals("in 3 months", CountdownFormatter.formatRelative(today, today.plusDays(100)))
        assertEquals("in 4 months", CountdownFormatter.formatRelative(today, today.plusDays(120)))
    }

    @Test
    fun formatsPastDates() {
        assertEquals("1 day ago", CountdownFormatter.formatRelative(today, today.minusDays(1)))
        assertEquals("5 days ago", CountdownFormatter.formatRelative(today, today.minusDays(5)))
    }

    @Test
    fun formatsBirthdayTurnsN() {
        val label = CountdownFormatter.format(
            today = today,
            occurrenceDate = LocalDate.of(2027, 1, 1),
            startDate = LocalDate.of(2005, 1, 1),
            category = "birthday",
            recFreq = RecurrenceFreq.YEARLY
        )
        assertEquals("in 3 days · turns 22", label)
    }

    @Test
    fun formatsAnniversaryNYears() {
        val label = CountdownFormatter.format(
            today = today,
            occurrenceDate = LocalDate.of(2026, 12, 30),
            startDate = LocalDate.of(2022, 12, 30),
            category = "anniversary",
            recFreq = RecurrenceFreq.YEARLY
        )
        assertEquals("Tomorrow · 4 years", label)
    }
}
