package com.nebo.ourstory.UI.NoteListScreen

import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.Note
import java.time.LocalDate
import java.util.UUID

data class NoteGroup(val date: LocalDate, val notes: List<Note>)

sealed interface NoteSelection {
    val id: UUID
    data class Menu(override val id: UUID, val pickingFriends: Boolean = false) : NoteSelection
    data class Friends(override val id: UUID) : NoteSelection
}

class NoteListScreenState(
    val notes: List<Note>,
    val allFriends: List<Friend>,
    preservesOrder: Boolean
) {
    // Ranked results may revisit a day. Merge adjacent dates only.
    val groupedNotes = buildList {
        val ordered = if (preservesOrder) notes else notes.sortedBy { it.date }
        var start = 0
        while (start < ordered.size) {
            val day = ordered[start].baseDate
            var end = start + 1
            while (end < ordered.size && ordered[end].baseDate == day) end++
            add(NoteGroup(day.date, ordered.subList(start, end)))
            start = end
        }
    }

    fun nextSelection(current: NoteSelection?, action: NoteListScreenAction): NoteSelection? {
        return when (action) {
            is NoteListScreenAction.SelectMenuNote ->
                if (current == NoteSelection.Menu(action.id)) null else NoteSelection.Menu(action.id)
            is NoteListScreenAction.SelectFriendsNote ->
                if (notes.any { it.id == action.id && it.owner == null && it.friends.isNotEmpty() })
                    NoteSelection.Friends(action.id) else null
            NoteListScreenAction.ToggleFriendsList -> {
                val menu = current as? NoteSelection.Menu ?: return current
                if (notes.any { it.id == menu.id && it.owner == null })
                    menu.copy(pickingFriends = !menu.pickingFriends) else menu
            }
            NoteListScreenAction.Dismiss ->
                if (current is NoteSelection.Menu && current.pickingFriends) current.copy(pickingFriends = false)
                else null
            is NoteListScreenAction.UpdateFriendInNote -> current
            NoteListScreenAction.AddNewFriend, is NoteListScreenAction.EditNote,
            is NoteListScreenAction.UpdateFilter, is NoteListScreenAction.DeleteNote -> null
        }
    }
}
