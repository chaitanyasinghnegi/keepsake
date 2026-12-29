package com.keepsake.app.domain

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Formats relative countdown strings matching SPEC.md Section 6:
 * - 0: "Today" | 1: "Tomorrow" | 2..99: "in N days" | 100+: "in N months" (d / 30).
 * - Past one-offs: "N days ago" (or "1 day ago").
 * - Yearly birthdays add "turns N" when N > 0.
 * - Yearly anniversaries add "N years" (or "1 year") when N > 0.
 */
object CountdownFormatter {

    fun formatRelative(today: LocalDate, targetDate: LocalDate): String {
        val days = ChronoUnit.DAYS.between(today, targetDate)
        return when {
            days == 0L -> "Today"
            days == 1L -> "Tomorrow"
            days in 2L..99L -> "in $days days"
            days >= 100L -> "in ${days / 30L} months"
            days == -1L -> "1 day ago"
            else -> "${-days} days ago"
        }
    }

    fun format(
        today: LocalDate,
        occurrenceDate: LocalDate,
        startDate: LocalDate,
        category: String,
        recFreq: RecurrenceFreq
    ): String {
        val relative = formatRelative(today, occurrenceDate)
        if (recFreq != RecurrenceFreq.YEARLY) return relative

        val years = occurrenceDate.year - startDate.year
        if (years <= 0) return relative

        return when (category) {
            "birthday" -> "$relative · turns $years"
            "anniversary" -> "$relative · $years ${if (years == 1) "year" else "years"}"
            else -> relative
        }
    }

    fun formatMilestoneLabel(
        occurrenceDate: LocalDate,
        startDate: LocalDate,
        category: String,
        recFreq: RecurrenceFreq
    ): String? {
        if (recFreq != RecurrenceFreq.YEARLY) return null
        val years = occurrenceDate.year - startDate.year
        if (years <= 0) return null

        return when (category) {
            "birthday" -> "turns $years"
            "anniversary" -> "$years ${if (years == 1) "year" else "years"}"
            else -> null
        }
    }
}
