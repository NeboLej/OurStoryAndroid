package com.nebo.ourstory.UI.SettingScreen.NotificationScreen

import com.nebo.ourstory.Models.DailyReminder

data class NotificationScreenState(
    val reminder: DailyReminder,
    val isSystemDenied: Boolean = false,
    val requesting: Boolean = false
)
