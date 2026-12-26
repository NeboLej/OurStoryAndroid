package com.nebo.ourstory.App

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nebo.ourstory.Models.User
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.UI.ScreenType

class AppCoordinator {
    val currentScreen: ScreenType = ScreenType.Home
    var fullScreenCover by mutableStateOf<ScreenType?>(null)
        private set

    fun toNote(note: Note? = null) {
        if (fullScreenCover == null && note?.owner == null) fullScreenCover = ScreenType.Editor(note)
    }

    fun dismissNote() {
        if (fullScreenCover is ScreenType.Editor) fullScreenCover = null
    }

    fun checkOnboardingNeeded(user: User) {
        fullScreenCover = if (user.name.isBlank() || user.color.isBlank()) ScreenType.Onboarding else null
    }
}
