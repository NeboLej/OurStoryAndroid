package com.nebo.ourstory.UI.OnboardingScreen

import androidx.compose.ui.graphics.Color

data class OnboardingScreenState(
    val name: String,
    val selectedColor: Color,
    val saving: Boolean = false,
    val saveFailed: Boolean = false
) {
    val canSave: Boolean get() = name.isNotBlank() && !saving
}
