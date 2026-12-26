package com.nebo.ourstory.UI.CalendarScreen

import java.time.LocalDate

sealed interface CalendarScreenAction {
    data class SelectDate(val date: LocalDate) : CalendarScreenAction
    data object CloseNotePanel : CalendarScreenAction
    data object LoadPreviousMonths : CalendarScreenAction
    data object LoadNextMonths : CalendarScreenAction
    data object Back : CalendarScreenAction
}
