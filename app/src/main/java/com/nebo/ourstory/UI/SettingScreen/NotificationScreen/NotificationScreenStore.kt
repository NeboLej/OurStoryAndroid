package com.nebo.ourstory.UI.SettingScreen.NotificationScreen

import androidx.compose.runtime.*
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Models.DailyReminder
import com.nebo.ourstory.Services.NotificationService
import com.nebo.ourstory.UI.Base.BaseStore
import com.nebo.ourstory.UI.SettingScreen.NotificationScreen.NotificationScreenAction.*

class NotificationScreenStore(appStore: AppStoreProtocol, private val service: NotificationService) : BaseStore(appStore) {
    private val defaults = appStore.userDefaultsManager
    var state by mutableStateOf(NotificationScreenState(defaults.reminder, defaults.isMemoryReminderEnabled))
        private set
    private var fromPrompt = false
    val settingsIntent get() = service.settingsIntent()

    fun updateDates(dates: Set<java.time.LocalDate>) = service.updateDates(dates)

    fun send(action: NotificationScreenAction) {
        val reminder = state.reminder
        when (action) {
            CheckSystemPermission -> {
                if (state.requesting) return
                val allowed = service.allowed
                val denied = !allowed && !service.canRequest
                if (!allowed && reminder.notificationsEnabled) disable()
                state = state.copy(isSystemDenied = denied)
                service.refresh()
            }
            AcceptPrompt -> enable(true)
            is ToggleNotifications -> if (action.enabled) enable(false) else disable()
            PermissionResult -> {
                state = state.copy(requesting = false)
                if (service.allowed) enable(fromPrompt) else send(CheckSystemPermission)
            }
            is ToggleMemoryReminder -> if (reminder.notificationsEnabled) {
                defaults.isMemoryReminderEnabled = action.enabled
                state = state.copy(memoryEnabled = action.enabled)
                service.schedule()
            }
            is ToggleDailyReminder -> if (reminder.notificationsEnabled) save(reminder.copy(dailyEnabled = action.enabled))
            is ChangeReminderTime -> if (reminder.active) save(reminder.copy(time = action.time))
            Back -> appStore.appCoordinator.back()
        }
    }

    private fun enable(prompt: Boolean) {
        defaults.isNotificationPromptShown = true
        when {
            service.allowed -> {
                state = state.copy(isSystemDenied = false)
                save(if (prompt) DailyReminder(notificationsEnabled = true, dailyEnabled = true)
                    else state.reminder.copy(notificationsEnabled = true))
            }
            service.canRequest -> {
                fromPrompt = prompt
                defaults.notificationPermissionRequested = true
                state = state.copy(requesting = true)
            }
            else -> state = state.copy(isSystemDenied = true)
        }
    }

    private fun disable() = save(state.reminder.copy(notificationsEnabled = false, dailyEnabled = false))

    private fun save(reminder: DailyReminder) {
        defaults.reminder = reminder
        state = state.copy(reminder = reminder)
        service.schedule()
    }
}
