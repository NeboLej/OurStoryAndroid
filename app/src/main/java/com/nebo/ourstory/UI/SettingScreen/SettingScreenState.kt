package com.nebo.ourstory.UI.SettingScreen

import com.nebo.ourstory.Models.User

data class SettingScreenState(
    val user: User,
    val draft: User? = null,
    val saving: Boolean = false,
    val failed: Boolean = false
) {
    val canSave get() = !saving && !draft?.name.isNullOrBlank() && !draft?.color.isNullOrBlank()
}
