package com.nebo.ourstory.UI.HomeScreen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import java.time.LocalDate
import androidx.compose.runtime.setValue
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.UI.Base.BaseStore
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenStore

class HomeScreenStore(appStore: AppStoreProtocol) : BaseStore(appStore) {
    private var settingsVisible by mutableStateOf(false)
    private var swipeTarget by mutableStateOf<LocalDate?>(null)
    private var swipeDays by mutableIntStateOf(0)
    val state get() = HomeScreenState(
        selectedDate = appStore.selectedDate,
        swipeDays = if (swipeTarget == appStore.selectedDate) swipeDays else 0,
        showEmptyDay = appStore.isLoaded && appStore.currentNotes.isEmpty(),
        settingsVisible = settingsVisible
    )

    fun createNoteListStore(filter: NoteFilter) = NoteListScreenStore(appStore, filter)

    fun send(action: HomeScreenAction) {
        when (action) {
            is HomeScreenAction.SelectDate -> {
                swipeTarget = null
                appStore.send(AppAction.SelectedDate(action.date))
            }
            is HomeScreenAction.SwipeDate -> {
                val date = appStore.selectedDate.plusDays(action.days.toLong())
                if (date.year !in 1..9999) return
                swipeTarget = date
                swipeDays = action.days
                appStore.send(AppAction.SelectedDate(date))
            }
            HomeScreenAction.CreateNewNote -> appStore.appCoordinator.toNote()
            HomeScreenAction.ToCalendar -> appStore.appCoordinator.toCalendar()
            HomeScreenAction.ToFriendsList -> appStore.appCoordinator.toFriends()
            HomeScreenAction.ToSettings -> settingsVisible = true
            HomeScreenAction.DismissSettings -> settingsVisible = false
        }
    }
}
