package com.nebo.ourstory.UI.NoteScreen

import com.nebo.ourstory.Models.Friend
import java.time.Instant

sealed interface NoteScreenAction {
    data class SelectFriend(val friend: Friend) : NoteScreenAction
    data class SelectDate(val date: Instant) : NoteScreenAction
    data class UpdateTitle(val title: String) : NoteScreenAction
    data class UpdateStoryText(val text: String) : NoteScreenAction
    data object AcceptSuggestion : NoteScreenAction
    data object ClearDraft : NoteScreenAction
    data object SaveNote : NoteScreenAction
    data object AddNewFriend : NoteScreenAction
    data object Close : NoteScreenAction
}
