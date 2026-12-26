package com.nebo.ourstory.UI.FriendScreen

import androidx.compose.runtime.*
import androidx.lifecycle.viewModelScope
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Extensions.limitName
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.UI.Base.BaseStore
import com.nebo.ourstory.UI.FriendScreen.FriendScreenAction.*
import java.util.UUID
import kotlinx.coroutines.launch

data class FriendScreenState(
    val friend: Friend,
    val allStoriesCount: Int,
    val notSeenStoriesCount: Int,
    val editing: Friend? = null,
    val saving: Boolean = false,
    val failed: Boolean = false
)

sealed interface FriendScreenAction {
    data object Back : FriendScreenAction
    data object StartEditing : FriendScreenAction
    data class Name(val value: String) : FriendScreenAction
    data class PickColor(val value: String) : FriendScreenAction
    data object EditFriend : FriendScreenAction
    data object ApplyUserProfile : FriendScreenAction
    data object UnlinkFriend : FriendScreenAction
    data object HideFriend : FriendScreenAction
    data object DeleteFriendWithNotes : FriendScreenAction
    data object ToAllNotes : FriendScreenAction
    data object ToUnsentNotes : FriendScreenAction
}

class FriendScreenStore(appStore: AppStoreProtocol, private val id: UUID) : BaseStore(appStore) {
    private var editing by mutableStateOf<Friend?>(null)
    private var saving by mutableStateOf(false)
    private var failed by mutableStateOf(false)
    private val profile by derivedStateOf {
        appStore.allFriends.find { it.id == id }?.let {
            FriendScreenState(it, appStore.notes(NoteFilter.ByFriend(id)).size,
                appStore.notes(NoteFilter.Unsent(id)).size)
        }
    }
    val state get() = profile?.copy(editing = editing, saving = saving, failed = failed)

    fun send(action: FriendScreenAction) {
        if (saving) return
        val coordinator = appStore.appCoordinator
        if (action == Back) {
            if (editing == null) coordinator.back() else editing = null
            failed = false
            return
        }
        val current = state ?: return
        val draft = editing
        when (action) {
            Back -> Unit
            StartEditing -> editing = current.friend
            is Name -> editing = draft?.copy(name = limitName(action.value))
            is PickColor -> editing = draft?.copy(color = action.value)
            ApplyUserProfile -> draft?.user?.let { editing = draft.copy(name = it.name, color = it.color) }
            UnlinkFriend -> editing = draft?.copy(user = null)
            ToAllNotes -> if (current.allStoriesCount > 0) coordinator.toFriendNotes(id, false)
            ToUnsentNotes -> if (current.notSeenStoriesCount > 0) coordinator.toFriendNotes(id, true)
            EditFriend -> if (draft != null && draft.name.isNotBlank()) {
                persist(AppAction.EditFriend(draft.copy(name = draft.name.trim())))
            }
            HideFriend -> persist(AppAction.HideFriend(current.friend))
            DeleteFriendWithNotes -> persist(AppAction.DeleteFriendWithNotes(current.friend))
        }
    }

    private fun persist(action: AppAction) {
        saving = true
        failed = false
        viewModelScope.launch {
            appStore.send(action).join()
            failed = appStore.storageError != null
            if (!failed) {
                editing = null
                if (action !is AppAction.EditFriend) appStore.appCoordinator.back()
            }
            saving = false
        }
    }
}
