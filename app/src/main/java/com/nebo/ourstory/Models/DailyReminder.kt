package com.nebo.ourstory.Models

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

data class DailyReminder(
    val notificationsEnabled: Boolean = false,
    val dailyEnabled: Boolean = false,
    val time: LocalTime = LocalTime.of(21, 0)
) {
    val active get() = notificationsEnabled && dailyEnabled

    fun next(now: ZonedDateTime, lastDay: LocalDate?): ZonedDateTime? {
        if (!active) return null
        val today = now.toLocalDate()
        val candidate = today.atTime(time).atZone(now.zone)
        return if (lastDay != today && candidate.isAfter(now)) candidate
            else today.plusDays(1).atTime(time).atZone(now.zone)
    }

    fun due(now: ZonedDateTime, trigger: Long, scheduled: Long, lastDay: LocalDate?): Boolean =
        active && trigger > 0 && trigger == scheduled && lastDay != now.toLocalDate() &&
            trigger <= now.toInstant().toEpochMilli() &&
            trigger == now.toLocalDate().atTime(time).atZone(now.zone).toInstant().toEpochMilli()
}
