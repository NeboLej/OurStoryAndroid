package com.nebo.ourstory.UI.CalendarScreen

import androidx.compose.runtime.*
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Models.BaseDate
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.UI.Base.BaseStore
import com.nebo.ourstory.UI.CalendarScreen.CalendarScreenAction.*
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenStore
import java.time.LocalDate

class CalendarScreenStore(appStore: AppStoreProtocol) : BaseStore(appStore) {
    val notesByDate get() = appStore.notesByDate
    val profileColor get() = appStore.user.color
    private val initial by derivedStateOf { CalendarScreenState.initial(notesByDate.keys, LocalDate.now()) }
    private var window by mutableStateOf<CalendarScreenState?>(null)
    val state by derivedStateOf {
        // Editing a story can move it beyond the months already loaded.
        window?.including(initial) ?: initial
    }
    val selectedNotes get() = state.selectedDate?.let { notesByDate[BaseDate(it)] }.orEmpty()

    fun createNoteListStore(filter: NoteFilter) = NoteListScreenStore(appStore, filter)

    fun send(action: CalendarScreenAction) {
        window = when (action) {
            is SelectDate -> state.copy(selectedDate = action.date)
            CloseNotePanel -> state.copy(selectedDate = null)
            LoadPreviousMonths -> state.extend(forward = false)
            LoadNextMonths -> state.extend(forward = true)
            Back -> {
                appStore.appCoordinator.back()
                null
            }
        }
    }
}
