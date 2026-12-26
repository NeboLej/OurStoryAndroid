package com.nebo.ourstory.UI.MemoriesScreen

import java.time.LocalDate

sealed interface MemoriesScreenAction {
    data object ScreenAppeared : MemoriesScreenAction
    data class OpenNotesByDate(val day: LocalDate) : MemoriesScreenAction
    data object Back : MemoriesScreenAction
}
