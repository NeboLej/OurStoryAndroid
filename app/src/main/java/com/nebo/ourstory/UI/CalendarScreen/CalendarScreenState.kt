package com.nebo.ourstory.UI.CalendarScreen

import com.nebo.ourstory.Models.BaseDate
import com.nebo.ourstory.Models.Note
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

data class Dot(val color: String, val outlined: Boolean)

data class CalendarViewCellData(
    val date: LocalDate,
    val colors: List<String>,
    val dots: List<Dot>,
    val noteCount: Int
)

data class CalendarViewMonthData(
    val month: YearMonth,
    val weeks: List<List<CalendarViewCellData?>>,
    val totalNotes: Int,
    val activeDays: Int
)

data class CalendarScreenState(
    val first: YearMonth,
    val last: YearMonth,
    val selectedDate: LocalDate? = null
) {
    val count get() = ChronoUnit.MONTHS.between(first, last).toInt() + 1
    fun indexOf(month: YearMonth) =
        ChronoUnit.MONTHS.between(first, month).toInt().coerceIn(0, count - 1)

    fun including(range: CalendarScreenState) =
        copy(first = minOf(first, range.first), last = maxOf(last, range.last))

    fun extend(forward: Boolean) = if (forward) {
        copy(last = minOf(last.plusMonths(6), YearMonth.of(9999, 12)))
    } else {
        copy(first = maxOf(first.minusMonths(6), YearMonth.of(1, 1)))
    }

    companion object {
        fun initial(dates: Set<BaseDate>, today: LocalDate): CalendarScreenState {
            val first = dates.minOfOrNull { it.date } ?: today
            val last = dates.maxOfOrNull { it.date } ?: today
            return CalendarScreenState(YearMonth.from(first), YearMonth.from(last))
        }
    }
}

// Build only visible months. Monday is column zero in every language on this screen.
internal fun buildMonth(
    month: YearMonth,
    notesByDate: Map<BaseDate, List<Note>>,
    profileColor: String
): CalendarViewMonthData {
    val cells = mutableListOf<CalendarViewCellData?>()
    repeat(month.atDay(1).dayOfWeek.value - 1) { cells.add(null) }
    var activeDays = 0
    var total = 0
    for (number in 1..month.lengthOfMonth()) {
        val date = month.atDay(number)
        val notes = notesByDate[BaseDate(date)].orEmpty()
        if (notes.isEmpty()) {
            cells.add(CalendarViewCellData(date, emptyList(), emptyList(), 0))
            continue
        }
        activeDays++
        total += notes.size
        val owners = sortedSetOf<String>()
        val friends = sortedSetOf<String>()
        var mine = false
        for (note in notes) {
            if (note.owner != null) owners.add(note.owner.color)
            else {
                mine = true
                note.friends.mapTo(friends) { it.color }
            }
        }
        val dots = buildList {
            owners.forEach { add(Dot(it, outlined = true)) }
            friends.forEach { add(Dot(it, outlined = false)) }
            if (mine) add(Dot(profileColor, outlined = false))
        }
        val colors = dots.mapTo(sortedSetOf()) { it.color }.toList()
        cells.add(CalendarViewCellData(date, colors, dots.take(5), notes.size))
    }
    while (cells.size % 7 != 0) cells.add(null)
    return CalendarViewMonthData(month, cells.chunked(7), total, activeDays)
}
