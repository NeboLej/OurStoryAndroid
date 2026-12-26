package com.nebo.ourstory.UI.HomeScreen

import java.time.LocalDate

sealed interface HomeScreenAction {
    data class SelectDate(val date: LocalDate) : HomeScreenAction
    data class SwipeDate(val days: Int) : HomeScreenAction
    data object ToSettings : HomeScreenAction
    data object DismissSettings : HomeScreenAction
}
