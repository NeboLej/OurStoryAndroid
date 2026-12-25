package com.nebo.ourstory

import com.nebo.ourstory.UI.Components.WeekCalendar.WeekCalendar
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class WeekCalendarTest {
    private val ru = WeekCalendar(Locale.forLanguageTag("ru"))
    private val en = WeekCalendar(Locale.ENGLISH)
    private val es = WeekCalendar(Locale.forLanguageTag("es"))

    @Test
    fun firstDayAndSymbolsMatchSwift() {
        val sunday = LocalDate.of(2026, 12, 27)
        val monday = sunday.minusDays(6)
        assertEquals(monday, ru.startOfWeek(ru.pageFor(sunday)))
        assertEquals(monday, es.startOfWeek(es.pageFor(sunday)))
        assertEquals(sunday, en.startOfWeek(en.pageFor(sunday)))
        assertEquals("Пн", ru.weekday(monday))
        assertEquals("Sun", en.weekday(sunday))
        assertEquals("mié", es.weekday(monday.plusDays(2)))
    }

    @Test
    fun weekTitleUsesFirstDayAcrossNewYear() {
        val newYear = ru.pageFor(LocalDate.of(2027, 1, 1))
        assertEquals("Декабрь 2026", ru.monthTitle(newYear))
        assertEquals("Январь 2027", ru.monthTitle(newYear + 1))
    }

    @Test
    fun adjacentPagesHaveNoGapsAcrossLeapDay() {
        val leapDay = LocalDate.of(2024, 2, 29)
        val page = ru.pageFor(leapDay)
        assertEquals(LocalDate.of(2024, 2, 26), ru.startOfWeek(page))
        for (index in (page - 52)..(page + 52)) {
            val first = ru.startOfWeek(index)
            assertEquals(first.plusDays(7), ru.startOfWeek(index + 1))
            assertEquals(index, ru.pageFor(first.plusDays(6)))
        }
    }
}
