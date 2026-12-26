package com.nebo.ourstory.UI.HomeScreen

import java.time.LocalDate

data class HomeScreenState(
    val selectedDate: LocalDate,
    val swipeDays: Int,
    val showEmptyDay: Boolean,
    val settingsVisible: Boolean
)
