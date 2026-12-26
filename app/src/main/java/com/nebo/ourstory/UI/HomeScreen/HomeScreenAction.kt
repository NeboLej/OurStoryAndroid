package com.nebo.ourstory.UI.HomeScreen

import java.time.LocalDate
import com.nebo.ourstory.Models.Note

sealed interface HomeScreenAction {
    data class SelectDate(val date: LocalDate) : HomeScreenAction
    data class SwipeDate(val days: Int) : HomeScreenAction
    data class ToNote(val note: Note? = null) : HomeScreenAction
    data object ToSettings : HomeScreenAction
    data object DismissSettings : HomeScreenAction
}
