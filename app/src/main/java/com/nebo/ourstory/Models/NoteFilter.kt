package com.nebo.ourstory.Models

import java.util.UUID

sealed interface NoteFilter {
    data class ByDate(val date: BaseDate) : NoteFilter
    data class ByFriend(val friendID: UUID) : NoteFilter
    data class Unsent(val friendID: UUID) : NoteFilter
    data class Every(val noteIDs: List<UUID>) : NoteFilter
    data class Ranked(val noteIDs: List<UUID>) : NoteFilter

    val preservesOrder: Boolean get() = this is Ranked

    fun select(notes: List<Note>): List<Note> {
        val matches = when (this) {
            is ByDate -> notes.filter { it.baseDate == date }
            is ByFriend -> notes.filter { note ->
                note.owner?.id == friendID || note.friends.any { it.id == friendID }
            }
            is Unsent -> notes.filter { note ->
                note.friends.any { it.id == friendID } && friendID !in note.syncedFriendIDs
            }
            is Every -> {
                val ids = noteIDs.toHashSet()
                notes.filter { it.id in ids }
            }
            is Ranked -> {
                if (noteIDs.isEmpty()) return emptyList()
                val byID = notes.asReversed().associateBy { it.id }
                return noteIDs.mapNotNull(byID::get)
            }
        }
        return matches.sortedByDescending { it.date }
    }
}
