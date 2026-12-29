package com.keepsake.app.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class RecurrenceFreq(val dbValue: String) {
    NONE("none"),
    DAILY("daily"),
    WEEKLY("weekly"),
    MONTHLY("monthly"),
    YEARLY("yearly");

    companion object {
        fun fromDb(value: String): RecurrenceFreq {
            return entries.firstOrNull { it.dbValue == value } ?: NONE
        }
    }
}

data class RecurrenceSpec(
    val startDate: LocalDate,
    val freq: RecurrenceFreq,
    val interval: Int = 1,
    val until: LocalDate? = null
) {
    init {
        require(interval >= 1) { "Recurrence interval must be >= 1" }
    }
}

/**
 * Pure Kotlin recurrence expansion engine implementing SPEC.md Section 6:
 * - Supports none, daily, weekly, monthly (clamped from original day), and yearly (leap-day safe).
 * - Jumps mathematically to the first occurrence on or after [fromDate] without naive loops.
 * - [until] is inclusive; caps output at [maxCount] (default 1000 occurrences).
 */
object RecurrenceEngine {

    const val DEFAULT_MAX_OCCURRENCES = 1000

    fun expand(
        spec: RecurrenceSpec,
        fromDate: LocalDate,
        toDate: LocalDate,
        maxCount: Int = DEFAULT_MAX_OCCURRENCES
    ): List<LocalDate> {
        if (maxCount <= 0 || toDate.isBefore(fromDate)) return emptyList()

        val effectiveEnd = if (spec.until != null && spec.until.isBefore(toDate)) {
            spec.until
        } else {
            toDate
        }

        if (effectiveEnd.isBefore(spec.startDate) || effectiveEnd.isBefore(fromDate)) {
            return emptyList()
        }

        return when (spec.freq) {
            RecurrenceFreq.NONE -> {
                if (!spec.startDate.isBefore(fromDate) && !spec.startDate.isAfter(effectiveEnd)) {
                    listOf(spec.startDate)
                } else {
                    emptyList()
                }
            }
            RecurrenceFreq.DAILY -> expandStepDays(spec.startDate, spec.interval.toLong(), fromDate, effectiveEnd, maxCount)
            RecurrenceFreq.WEEKLY -> expandStepDays(spec.startDate, spec.interval.toLong() * 7L, fromDate, effectiveEnd, maxCount)
            RecurrenceFreq.MONTHLY -> expandMonthly(spec.startDate, spec.interval.toLong(), fromDate, effectiveEnd, maxCount)
            RecurrenceFreq.YEARLY -> expandYearly(spec.startDate, spec.interval.toLong(), fromDate, effectiveEnd, maxCount)
        }
    }

    private fun expandStepDays(
        start: LocalDate,
        stepDays: Long,
        fromDate: LocalDate,
        effectiveEnd: LocalDate,
        maxCount: Int
    ): List<LocalDate> {
        val result = ArrayList<LocalDate>()
        var current = if (fromDate.isAfter(start)) {
            val diff = ChronoUnit.DAYS.between(start, fromDate)
            val steps = ceilDiv(diff, stepDays)
            start.plusDays(steps * stepDays)
        } else {
            start
        }

        while (!current.isAfter(effectiveEnd) && result.size < maxCount) {
            result.add(current)
            current = current.plusDays(stepDays)
        }
        return result
    }

    private fun expandMonthly(
        start: LocalDate,
        intervalMonths: Long,
        fromDate: LocalDate,
        effectiveEnd: LocalDate,
        maxCount: Int
    ): List<LocalDate> {
        val result = ArrayList<LocalDate>()
        val startYm = YearMonth.from(start)
        val anchorDay = start.dayOfMonth

        var k = if (fromDate.isAfter(start)) {
            val monthsDiff = (fromDate.year - start.year) * 12L + (fromDate.monthValue - start.monthValue)
            maxOf(0L, Math.floorDiv(monthsDiff, intervalMonths))
        } else {
            0L
        }

        var candidate = clampedDate(startYm.plusMonths(k * intervalMonths), anchorDay)
        while (candidate.isBefore(fromDate)) {
            k += 1
            candidate = clampedDate(startYm.plusMonths(k * intervalMonths), anchorDay)
        }

        while (!candidate.isAfter(effectiveEnd) && result.size < maxCount) {
            result.add(candidate)
            k += 1
            candidate = clampedDate(startYm.plusMonths(k * intervalMonths), anchorDay)
        }
        return result
    }

    private fun expandYearly(
        start: LocalDate,
        intervalYears: Long,
        fromDate: LocalDate,
        effectiveEnd: LocalDate,
        maxCount: Int
    ): List<LocalDate> {
        val result = ArrayList<LocalDate>()
        val anchorMonth = start.monthValue
        val anchorDay = start.dayOfMonth

        var k = if (fromDate.isAfter(start)) {
            val yearsDiff = (fromDate.year - start.year).toLong()
            maxOf(0L, Math.floorDiv(yearsDiff, intervalYears))
        } else {
            0L
        }

        var candidate = clampedDate(YearMonth.of(start.year + (k * intervalYears).toInt(), anchorMonth), anchorDay)
        while (candidate.isBefore(fromDate)) {
            k += 1
            candidate = clampedDate(YearMonth.of(start.year + (k * intervalYears).toInt(), anchorMonth), anchorDay)
        }

        while (!candidate.isAfter(effectiveEnd) && result.size < maxCount) {
            result.add(candidate)
            k += 1
            candidate = clampedDate(YearMonth.of(start.year + (k * intervalYears).toInt(), anchorMonth), anchorDay)
        }
        return result
    }

    private fun clampedDate(ym: YearMonth, desiredDay: Int): LocalDate {
        return ym.atDay(minOf(desiredDay, ym.lengthOfMonth()))
    }

    private fun ceilDiv(a: Long, b: Long): Long {
        return (a + b - 1) / b
    }
}
