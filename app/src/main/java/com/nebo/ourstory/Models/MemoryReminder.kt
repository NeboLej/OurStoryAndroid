package com.nebo.ourstory.Models

import com.nebo.ourstory.Services.MemoriesService
import com.nebo.ourstory.UI.MemoriesScreen.MemoryPeriod
import java.time.*

object MemoryReminder {
    fun eligible(dates: Set<LocalDate>, day: LocalDate): Int {
        val periods = MemoriesService.periods(dates, day)
        // A week is the only supported period that falls within the ten-day cutoff.
        return if (periods.singleOrNull()?.first == MemoryPeriod.Week) 0 else periods.size
    }

    enum class Kind { DAILY, MEMORY }

    fun delivery(
        reminder: DailyReminder, dates: Set<LocalDate>, now: ZonedDateTime, trigger: Long,
        scheduled: Long, lastDay: LocalDate?, pendingMemory: Instant?
    ): Kind? {
        val memory = pendingMemory?.toEpochMilli() == trigger && eligible(dates, now.toLocalDate()) > 0
        if (!reminder.copy(dailyEnabled = memory || reminder.dailyEnabled).due(now, trigger, scheduled, lastDay)) return null
        return if (memory) Kind.MEMORY else Kind.DAILY
    }

    fun next(
        dates: Set<LocalDate>, now: ZonedDateTime, time: LocalTime, last: Instant?,
        lastDay: LocalDate?, pending: Instant? = null
    ): ZonedDateTime? {
        val allowed = last?.atZone(now.zone)?.plusDays(5)
        var best: ZonedDateTime? = null
        var count = 0
        for (offset in 0L..6L) {
            val day = now.toLocalDate().plusDays(offset)
            val fire = day.atTime(time).atZone(now.zone)
            if (!fire.isAfter(now) || day == lastDay || (allowed != null && fire.isBefore(allowed))) continue
            val size = eligible(dates, day)
            if (size == 0) continue
            if (fire.toInstant() == pending) return fire
            if (size > count) {
                best = fire
                count = size
            }
        }
        return best
    }
}
