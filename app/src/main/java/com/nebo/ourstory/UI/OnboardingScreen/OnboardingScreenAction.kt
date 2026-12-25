package com.nebo.ourstory.UI.OnboardingScreen

import androidx.compose.ui.graphics.Color

sealed interface OnboardingScreenAction {
    data class SetName(val name: String) : OnboardingScreenAction
    data class SelectColor(val color: Color) : OnboardingScreenAction
    data object SaveProfile : OnboardingScreenAction
}
