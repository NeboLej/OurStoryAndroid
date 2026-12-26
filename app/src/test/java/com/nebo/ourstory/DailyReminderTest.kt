package com.nebo.ourstory

import com.nebo.ourstory.Models.DailyReminder
import java.time.LocalTime
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class DailyReminderTest {
    private val now = ZonedDateTime.parse("2026-12-31T20:59:00+03:00")
    private val reminder = DailyReminder(true, true)
    private val fire = now.plusMinutes(1)
    private val stamp = fire.toInstant().toEpochMilli()

    @Test fun eitherSwitchCancelsSchedulingAndDelivery() {
        for (off in listOf(DailyReminder(), reminder.copy(dailyEnabled = false), reminder.copy(notificationsEnabled = false))) {
            assertNull(off.next(now, null))
            assertFalse(off.due(fire, stamp, stamp, null))
        }
    }

    @Test fun defaultsToNinePmAndHandlesMidnightAndNewYear() {
        assertEquals(fire, reminder.next(now, null))
        assertEquals(fire.plusDays(1), reminder.next(fire, null))
        assertEquals(ZonedDateTime.parse("2027-01-01T00:00:00+03:00"),
            reminder.copy(time = LocalTime.MIDNIGHT).next(now, null))
    }

    @Test fun delayedDeliveryOnlyOnceOnScheduledDay() {
        assertTrue(reminder.due(fire.plusMinutes(30), stamp, stamp, null))
        assertFalse(reminder.due(fire, stamp, stamp, fire.toLocalDate()))
        assertFalse(reminder.due(fire.plusHours(3), stamp, stamp, null))
        assertFalse(reminder.due(now, stamp, stamp, null))
        assertEquals(fire.plusDays(1), reminder.next(now, now.toLocalDate()))
    }

    @Test fun changingTimeRejectsTheOldAlarm() {
        val changed = reminder.copy(time = LocalTime.of(22, 0))
        val next = changed.next(now, null)!!
        assertEquals(fire.plusHours(1), next)
        assertFalse(changed.due(fire, stamp, next.toInstant().toEpochMilli(), null))
        assertFalse(changed.due(fire, stamp, stamp, null))
    }

    @Test fun daylightSavingGapAndOverlapKeepTheLocalSchedule() {
        val daily = reminder.copy(time = LocalTime.of(2, 30))
        val spring = ZonedDateTime.parse("2026-03-29T01:00+01:00[Europe/Berlin]")
        val shifted = daily.next(spring, null)!!
        assertEquals(LocalTime.of(3, 30), shifted.toLocalTime())
        assertEquals(daily.time, daily.next(shifted, shifted.toLocalDate())!!.toLocalTime())
        val autumn = ZonedDateTime.parse("2026-10-25T02:15+01:00[Europe/Berlin]")
        assertEquals(autumn.toLocalDate().plusDays(1), daily.next(autumn, null)!!.toLocalDate())
    }
}
