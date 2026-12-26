package com.nebo.ourstory.UI.SettingScreen.NotificationScreen

import java.time.LocalTime

sealed interface NotificationScreenAction {
    data class ToggleNotifications(val enabled: Boolean) : NotificationScreenAction
    data class ToggleMemoryReminder(val enabled: Boolean) : NotificationScreenAction
    data class ToggleDailyReminder(val enabled: Boolean) : NotificationScreenAction
    data class ChangeReminderTime(val time: LocalTime) : NotificationScreenAction
    data object AcceptPrompt : NotificationScreenAction
    data object CheckSystemPermission : NotificationScreenAction
    data object PermissionResult : NotificationScreenAction
    data object Back : NotificationScreenAction
}
