package com.nebo.ourstory.UI.SettingScreen

import androidx.compose.runtime.*
import androidx.lifecycle.viewModelScope
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Extensions.limitName
import com.nebo.ourstory.Models.User
import com.nebo.ourstory.UI.Base.BaseStore
import com.nebo.ourstory.UI.SettingScreen.SettingScreenAction.*
import kotlinx.coroutines.launch

class SettingScreenStore(appStore: AppStoreProtocol) : BaseStore(appStore) {
    private var draft by mutableStateOf<User?>(null)
    private var saving by mutableStateOf(false)
    private var failed by mutableStateOf(false)
    val state get() = SettingScreenState(appStore.user, draft, saving, failed)

    fun send(action: SettingScreenAction) {
        if (saving) return
        when (action) {
            ToHelpListScreen -> appStore.appCoordinator.toHelpListScreen()
            ToCloudBackups -> appStore.appCoordinator.toCloudBackups()
            ToNotificationSettings -> appStore.appCoordinator.toNotificationSettings()
            ToEditProfile -> draft = appStore.user
            is SetName -> draft = draft?.copy(name = limitName(action.name))
            is PickColor -> draft = draft?.copy(color = action.color)
            Back -> {
                if (draft == null) appStore.appCoordinator.back() else draft = null
                failed = false
            }
            SaveUser -> {
                val changes = draft ?: return
                if (!state.canSave) return
                saving = true
                failed = false
                viewModelScope.launch {
                    appStore.send(AppAction.EditProfile(changes.name.trim(), changes.color)).join()
                    failed = appStore.storageError != null
                    if (!failed) draft = null
                    saving = false
                }
            }
        }
    }
}
