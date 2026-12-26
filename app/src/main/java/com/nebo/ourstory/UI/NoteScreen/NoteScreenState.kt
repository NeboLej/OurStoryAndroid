package com.nebo.ourstory.UI.NoteScreen

import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Repositories.UserDefaultsManager.NoteDraft
import java.time.Instant
import java.util.UUID

data class NoteScreenState(
    val date: Instant,
    val allFriends: List<Friend>,
    val isEditing: Boolean = false,
    val title: String = "",
    val text: String = "",
    val count: Int = 0,
    val selectedFriends: List<Friend> = emptyList(),
    val suggestedFriend: Friend? = null,
    val isShowDraftHint: Boolean = false,
    val saving: Boolean = false,
    val saveFailed: Boolean = false
) {
    val canSave get() = !saving && text.isNotBlank()

    fun draft() = NoteDraft(title.ifEmpty { null }, text, date, selectedFriends.map { it.id })

    fun note(id: UUID) = Note(id, title.ifEmpty { null }, date, text, selectedFriends)

    fun toggling(friend: Friend): NoteScreenState {
        val remaining = selectedFriends.filterNot { it.id == friend.id }
        return copy(
            selectedFriends = if (remaining.size == selectedFriends.size) remaining + friend else remaining,
            suggestedFriend = null
        )
    }
}

private val whitespace = Regex("\\s+")

internal fun NoteScreenState.matchingFriend(prefix: String): Friend? = allFriends.firstOrNull { friend ->
    selectedFriends.none { it.id == friend.id } &&
        listOfNotNull(friend.name, friend.user?.name).any { name ->
            name.split(whitespace).any { it.lowercase().startsWith(prefix) }
        }
}
