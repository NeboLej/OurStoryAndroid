package com.nebo.ourstory.App

import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.Note
import java.time.LocalDate
import java.util.UUID

sealed interface AppAction {
    data class SelectedDate(val date: LocalDate) : AppAction
    data class EditProfile(val name: String, val color: String) : AppAction
    data class AddNewNote(val note: Note) : AppAction
    data class EditNote(val note: Note) : AppAction
    data class ToggleNoteFriend(val noteID: UUID, val friendID: UUID) : AppAction
    data class DeleteNote(val note: Note) : AppAction
    data class MarkNotesSynced(val noteIDs: List<UUID>, val friendID: UUID) : AppAction
    data class AddNewFriend(val friend: Friend) : AppAction
    data class EditFriend(val friend: Friend) : AppAction
    data class DeleteFriend(val friend: Friend) : AppAction
    data class DeleteFriendWithNotes(val friend: Friend) : AppAction
    data class HideFriend(val friend: Friend) : AppAction
    data object LoadData : AppAction
}
