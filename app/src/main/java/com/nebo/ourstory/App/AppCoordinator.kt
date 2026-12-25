package com.nebo.ourstory.App

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nebo.ourstory.Models.User
import com.nebo.ourstory.UI.ScreenType

class AppCoordinator {
    val currentScreen: ScreenType = ScreenType.Home
    var fullScreenCover by mutableStateOf<ScreenType?>(null)
        private set

    fun checkOnboardingNeeded(user: User) {
        fullScreenCover = if (user.name.isBlank() || user.color.isBlank()) ScreenType.Onboarding else null
    }
}
