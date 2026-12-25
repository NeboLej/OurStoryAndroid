package com.nebo.ourstory

import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStore
import com.nebo.ourstory.UI.ScreenType
import org.junit.Assert.assertEquals
import org.junit.Test

class AppStoreTest {
    @Test
    fun startsOnHome() {
        assertEquals(ScreenType.Home, AppStore().appCoordinator.currentScreen)
    }

    @Test
    fun selectingDateUpdatesStore() {
        val store = AppStore()
        val date = store.selectedDate.minusDays(1)
        store.send(AppAction.SelectedDate(date))
        assertEquals(date, store.selectedDate)
    }
}
