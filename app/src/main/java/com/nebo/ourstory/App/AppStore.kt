package com.nebo.ourstory.App

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import java.time.LocalDate

interface AppStoreProtocol {
    val appCoordinator: AppCoordinator
    val selectedDate: LocalDate
    fun send(action: AppAction)
}

class AppStore : ViewModel(), AppStoreProtocol {
    override val appCoordinator = AppCoordinator()
    override var selectedDate by mutableStateOf(LocalDate.now())
        private set

    override fun send(action: AppAction) {
        when (action) {
            is AppAction.SelectedDate -> selectedDate = action.date
        }
    }
}
