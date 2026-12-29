package com.keepsake.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Injectable time abstraction so pure domain logic and repositories
 * remain deterministic and JVM unit-testable.
 */
interface Clock {
    fun today(): LocalDate
    fun nowTime(): LocalTime
    fun nowEpochMs(): Long
    fun zoneId(): ZoneId
}

class SystemClock : Clock {
    override fun today(): LocalDate = LocalDate.now()
    override fun nowTime(): LocalTime = LocalTime.now()
    override fun nowEpochMs(): Long = Instant.now().toEpochMilli()
    override fun zoneId(): ZoneId = ZoneId.systemDefault()
}
