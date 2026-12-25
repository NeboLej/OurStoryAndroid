package com.nebo.ourstory.UI.HomeScreen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.UI.Base.BaseStore

class HomeScreenStore(appStore: AppStoreProtocol) : BaseStore(appStore) {
    private var settingsVisible by mutableStateOf(false)
    val state get() = HomeScreenState(
        selectedDate = appStore.selectedDate,
        showEmptyDay = appStore.isLoaded && appStore.currentNotes.isEmpty(),
        settingsVisible = settingsVisible
    )

    fun send(action: HomeScreenAction) {
        when (action) {
            is HomeScreenAction.SelectDate -> appStore.send(AppAction.SelectedDate(action.date))
            HomeScreenAction.ToSettings -> settingsVisible = true
            HomeScreenAction.DismissSettings -> settingsVisible = false
        }
    }
}
