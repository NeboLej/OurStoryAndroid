package com.nebo.ourstory.UI.NoteListScreen

import com.nebo.ourstory.Models.NoteFilter
import java.util.UUID

sealed interface NoteListScreenAction {
    data class UpdateFilter(val filter: NoteFilter) : NoteListScreenAction
    data class SelectMenuNote(val id: UUID) : NoteListScreenAction
    data class SelectFriendsNote(val id: UUID) : NoteListScreenAction
    data object ToggleFriendsList : NoteListScreenAction
    data object Dismiss : NoteListScreenAction
    data class UpdateFriendInNote(val friendID: UUID) : NoteListScreenAction
    data object AddNewFriend : NoteListScreenAction
    data class EditNote(val id: UUID) : NoteListScreenAction
    data class DeleteNote(val id: UUID) : NoteListScreenAction
}
