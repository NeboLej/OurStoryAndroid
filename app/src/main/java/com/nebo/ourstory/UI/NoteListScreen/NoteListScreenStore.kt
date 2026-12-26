package com.nebo.ourstory.UI.NoteListScreen

import androidx.compose.runtime.*
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.UI.Base.BaseStore

class NoteListScreenStore(appStore: AppStoreProtocol, initialFilter: NoteFilter) : BaseStore(appStore) {
    var filter by mutableStateOf(initialFilter)
        private set
    val state by derivedStateOf { stateFor(filter) }

    fun stateFor(filter: NoteFilter) =
        NoteListScreenState(appStore.notes(filter), appStore.allFriends, filter.preservesOrder)

    private var selected by mutableStateOf<NoteSelection?>(null)
    val selection get() = selected?.takeIf { item -> state.notes.any { it.id == item.id } }
    val friendsNote get() = (selection as? NoteSelection.Menu)?.takeIf { it.pickingFriends }
        ?.let { menu -> state.notes.firstOrNull { it.id == menu.id } }

    fun send(action: NoteListScreenAction) {
        val current = selection
        when (action) {
            is NoteListScreenAction.UpdateFilter -> {
                if (filter == action.filter) return
                filter = action.filter
            }
            is NoteListScreenAction.UpdateFriendInNote -> {
                val note = friendsNote ?: return
                appStore.send(AppAction.ToggleNoteFriend(note.id, action.friendID))
            }
            NoteListScreenAction.AddNewFriend -> appStore.appCoordinator.toNewFriend()
            is NoteListScreenAction.EditNote -> {
                if (current != NoteSelection.Menu(action.id)) return
                val note = state.notes.firstOrNull { it.id == action.id && it.owner == null } ?: return
                appStore.appCoordinator.toNote(note)
            }
            is NoteListScreenAction.DeleteNote -> {
                if (current != NoteSelection.Menu(action.id)) return
                val note = state.notes.firstOrNull { it.id == action.id } ?: return
                appStore.send(AppAction.DeleteNote(note))
            }
            else -> Unit
        }
        selected = state.nextSelection(current, action)
    }
}
