package com.nebo.ourstory.UI.FriendListScreen

import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.UI.Base.BaseStore
import java.util.UUID

data class FriendListScreenState(val allFriends: List<Friend>)

sealed interface FriendListScreenAction {
    data object ToNewFriend : FriendListScreenAction
    data class ToFriend(val id: UUID) : FriendListScreenAction
    data object Back : FriendListScreenAction
}

class FriendListScreenStore(appStore: AppStoreProtocol) : BaseStore(appStore) {
    val state get() = FriendListScreenState(appStore.allFriends)

    fun send(action: FriendListScreenAction) {
        when (action) {
            FriendListScreenAction.ToNewFriend -> appStore.appCoordinator.toNewFriend()
            is FriendListScreenAction.ToFriend -> appStore.appCoordinator.toFriend(action.id)
            FriendListScreenAction.Back -> appStore.appCoordinator.back()
        }
    }
}
