package com.nebo.ourstory

import com.nebo.ourstory.UI.Components.WeekCalendar.WeekCalendar
import com.nebo.ourstory.UI.Components.StringSwipe.StringSwipe
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class WeekCalendarTest {
    private val ru = WeekCalendar(Locale.forLanguageTag("ru"))
    private val en = WeekCalendar(Locale.ENGLISH)
    private val es = WeekCalendar(Locale.forLanguageTag("es"))

    @Test
    fun swipesRespectBothSystemEdgesAndThreeButtonNavigation() {
        assertEquals(false, StringSwipe.canStart(23f, 400, 24, 32))
        assertEquals(true, StringSwipe.canStart(24f, 400, 24, 32))
        assertEquals(true, StringSwipe.canStart(367f, 400, 24, 32))
        assertEquals(false, StringSwipe.canStart(368f, 400, 24, 32))
        assertEquals(true, StringSwipe.canStart(0f, 400, 0, 0))
    }

    @Test
    fun swipeDistanceAndFlickThresholdsMatchSwift() {
        assertEquals(1, StringSwipe.dayOffset(-80f, 0f))
        assertEquals(-1, StringSwipe.dayOffset(80f, 0f))
        assertEquals(0, StringSwipe.dayOffset(-79f, -499f))
        assertEquals(0, StringSwipe.dayOffset(19f, 900f))
        assertEquals(0, StringSwipe.dayOffset(20f, -700f))
        assertEquals(-1, StringSwipe.dayOffset(20f, 500f))
        assertEquals(1, StringSwipe.dayOffset(-20f, -500f))
    }

    @Test
    fun stringBendIsSymmetricAndLimited() {
        assertEquals(0f, StringSwipe.bend(0f), 0.001f)
        assertEquals(37.927f, StringSwipe.bend(120f), 0.001f)
        assertEquals(StringSwipe.bend(120f), StringSwipe.bend(-120f), 0.001f)
        assertEquals(60f, StringSwipe.bend(2000f), 0.001f)
    }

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
