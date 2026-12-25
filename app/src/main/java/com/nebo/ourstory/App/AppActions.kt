package com.nebo.ourstory.App

import java.time.LocalDate

sealed interface AppAction {
    data class SelectedDate(val date: LocalDate) : AppAction
}
