package com.nebo.ourstory.UI.NewFriendScreen

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewModelScope
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Extensions.limitName
import com.nebo.ourstory.Extensions.pickerColors
import com.nebo.ourstory.Extensions.toHex
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.UI.Base.BaseStore
import kotlinx.coroutines.launch

data class NewFriendScreenState(
    val name: String = "",
    val color: String = Color.pickerColors.random().toHex(),
    val saving: Boolean = false,
    val failed: Boolean = false
) {
    val canSave get() = name.isNotBlank() && !saving
}

sealed interface NewFriendScreenAction {
    data class Name(val value: String) : NewFriendScreenAction
    data class PickColor(val value: String) : NewFriendScreenAction
    data object SaveNewFriend : NewFriendScreenAction
    data object Cancel : NewFriendScreenAction
}

class NewFriendScreenStore(appStore: AppStoreProtocol) : BaseStore(appStore) {
    var state by mutableStateOf(NewFriendScreenState())
        private set

    fun send(action: NewFriendScreenAction) {
        if (state.saving) return
        when (action) {
            is NewFriendScreenAction.Name -> state = state.copy(name = limitName(action.value))
            is NewFriendScreenAction.PickColor -> state = state.copy(color = action.value)
            NewFriendScreenAction.Cancel -> appStore.appCoordinator.dismissNewFriend()
            NewFriendScreenAction.SaveNewFriend -> {
                if (!state.canSave) return
                val friend = Friend(name = state.name.trim(), color = state.color)
                state = state.copy(saving = true, failed = false)
                viewModelScope.launch {
                    appStore.send(AppAction.AddNewFriend(friend)).join()
                    if (appStore.storageError == null) appStore.appCoordinator.dismissNewFriend()
                    else state = state.copy(saving = false, failed = true)
                }
            }
        }
    }
}
