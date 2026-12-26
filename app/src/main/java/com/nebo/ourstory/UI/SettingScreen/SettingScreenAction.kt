package com.nebo.ourstory.UI.SettingScreen

sealed interface SettingScreenAction {
    data object ToHelpListScreen : SettingScreenAction
    data object ToCloudBackups : SettingScreenAction
    data object ToNotificationSettings : SettingScreenAction
    data object ToEditProfile : SettingScreenAction
    data class SetName(val name: String) : SettingScreenAction
    data class PickColor(val color: String) : SettingScreenAction
    data object SaveUser : SettingScreenAction
    data object Back : SettingScreenAction
}
