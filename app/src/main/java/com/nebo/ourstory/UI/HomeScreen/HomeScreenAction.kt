package com.nebo.ourstory.UI.HomeScreen

import java.time.LocalDate

sealed interface HomeScreenAction {
    data class SelectDate(val date: LocalDate) : HomeScreenAction
    data class SwipeDate(val days: Int) : HomeScreenAction
    data object CreateNewNote : HomeScreenAction
    data object ToMemories : HomeScreenAction
    data object ToSearch : HomeScreenAction
    data object ToCalendar : HomeScreenAction
    data object ToFriendsList : HomeScreenAction
    data object ToSettings : HomeScreenAction
}
