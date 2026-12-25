package com.nebo.ourstory.UI.Components.WeekCalendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale

internal class WeekCalendar(private val locale: Locale) {
    // Match Calendar.current with the three application locales on iOS.
    private val firstDay = if (locale.language == "en") DayOfWeek.SUNDAY else DayOfWeek.MONDAY
    private val firstWeek = LocalDate.of(1, 1, 1).with(TemporalAdjusters.previousOrSame(firstDay))
    private val titleFormat = DateTimeFormatter.ofPattern("LLLL yyyy", locale)
    private val fullDate = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
    val pageCount = pageFor(LocalDate.of(9999, 12, 31)) + 1

    fun pageFor(date: LocalDate): Int = ChronoUnit.WEEKS.between(firstWeek, date).toInt()

    fun startOfWeek(page: Int): LocalDate = firstWeek.plusWeeks(page.toLong())

    fun monthTitle(page: Int): String =
        startOfWeek(page).format(titleFormat).replaceFirstChar { it.titlecase(locale) }

    fun weekday(date: LocalDate): String {
        val short = date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).trimEnd('.')
        return if (locale.language == "ru") short.replaceFirstChar { it.titlecase(locale) } else short
    }

    fun description(date: LocalDate): String = date.format(fullDate)
}
