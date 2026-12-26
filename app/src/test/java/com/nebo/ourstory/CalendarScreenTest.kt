package com.nebo.ourstory

import com.nebo.ourstory.Models.*
import com.nebo.ourstory.UI.CalendarScreen.*
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.*
import org.junit.Test

class CalendarScreenTest {
    private val today = LocalDate.of(2024, 2, 29)
    private val month = YearMonth.from(today)
    private fun note(vararg friends: Friend, owner: Friend? = null) =
        Note(date = Instant.EPOCH, text = "Story", friends = friends.toList(), owner = owner)

    @Test fun initialRangeAndEdgePulls() {
        val empty = CalendarScreenState.initial(emptySet(), today)
        assertEquals(CalendarScreenState(month, month), empty)
        val dates = setOf(BaseDate(today), BaseDate(today.minusMonths(3)))
        val range = CalendarScreenState.initial(dates, today.plusYears(1))
        assertEquals(4, range.count)
        assertEquals(0, range.indexOf(month.minusYears(1)))
        assertEquals(3, range.indexOf(month.plusYears(1)))
        val extended = range.copy(selectedDate = today).extend(false).extend(true)
        assertEquals(16, extended.count)
        assertEquals(6, extended.indexOf(range.first))
        assertEquals(today, extended.selectedDate)
        val limits = CalendarScreenState(YearMonth.of(1, 1), YearMonth.of(9999, 12))
        assertEquals(limits, limits.extend(false).extend(true))
    }

    @Test fun movingLastStoryBeyondLoadedMonthsPreservesSelectionAndLoadedRange() {
        val window = CalendarScreenState(month, month, today).extend(false)
        val moved = CalendarScreenState.initial(setOf(BaseDate(today.plusYears(1))), today)
        assertEquals(window.copy(last = month.plusYears(1)), window.including(moved))
    }

    @Test fun mondayFirstWithFourToSixFullWeeks() {
        val leap = buildMonth(month, emptyMap(), "000000").weeks
        assertEquals(listOf(null, null, null), leap.first().take(3))
        assertEquals(1, leap.first()[3]?.date?.dayOfMonth)
        assertEquals(today, leap.last()[3]?.date)
        assertTrue(leap.all { it.size == 7 })
        assertEquals(4, buildMonth(YearMonth.of(2021, 2), emptyMap(), "").weeks.size)
        val sunday = buildMonth(YearMonth.of(2024, 12), emptyMap(), "").weeks
        assertEquals(6, sunday.size)
        assertEquals(1, sunday.first().last()?.date?.dayOfMonth)
    }

    @Test fun countsDaysOnceAndSeparatesReceivedAuthorsFromTags() {
        val author = Friend(name = "A", color = "222222")
        val tag = Friend(name = "B", color = "111111")
        val other = Friend(name = "C", color = "999999")
        val data = buildMonth(month, mapOf(
            BaseDate(today) to listOf(note(tag), note(tag), note(other, owner = author)),
            BaseDate(today.minusDays(1)) to listOf(note(owner = author)),
            BaseDate(today.plusDays(1)) to listOf(note())
        ), "333333")
        assertEquals(2, data.activeDays)
        assertEquals(4, data.totalNotes)
        val cells = data.weeks.flatten().filterNotNull()
        assertEquals(listOf(author.color), cells[27].colors)
        assertEquals(listOf(tag.color, author.color, "333333"), cells.last().colors)
        assertEquals(listOf(Dot(author.color, true), Dot(tag.color, false), Dot("333333", false)), cells.last().dots)
    }

    @Test fun onlyDotsAreLimitedToFive() {
        val tags = (1..6).map { Friend(name = "$it", color = "00000$it") }
        val data = buildMonth(month, mapOf(BaseDate(today) to listOf(note(*tags.toTypedArray()))), "FFFFFF")
        val day = data.weeks.flatten().filterNotNull().last()
        assertEquals(5, day.dots.size)
        assertEquals(7, day.colors.size)
    }
}
