package com.nebo.ourstory

import com.nebo.ourstory.App.AppCoordinator
import com.nebo.ourstory.Models.User
import com.nebo.ourstory.UI.ScreenType
import com.nebo.ourstory.UI.SettingScreen.SettingScreenState
import org.junit.Assert.*
import org.junit.Test

class SettingScreenTest {
    @Test fun settingsOpenOnceAndReturnHome() {
        val coordinator = AppCoordinator()
        coordinator.toSettings()
        coordinator.toSettings()
        assertEquals(ScreenType.Setting, coordinator.currentScreen)
        coordinator.back()
        assertEquals(ScreenType.Home, coordinator.currentScreen)
    }

    @Test fun onlyCompleteDraftCanBeSavedOnce() {
        val profile = User(name = "Анна", color = "3563FF")
        val state = SettingScreenState(profile)
        assertFalse(state.canSave)
        assertFalse(state.copy(draft = profile.copy(name = "   ")).canSave)
        assertFalse(state.copy(draft = profile.copy(color = "")).canSave)
        val edited = state.copy(draft = profile.copy(name = "Лена"))
        assertTrue(edited.canSave)
        assertFalse(edited.copy(saving = true).canSave)
        assertEquals("Анна", edited.user.name)
    }
}
