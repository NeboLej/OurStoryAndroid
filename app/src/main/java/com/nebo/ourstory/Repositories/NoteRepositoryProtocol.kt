package com.nebo.ourstory.Repositories

import com.nebo.ourstory.Models.Note
import java.util.UUID

interface NoteRepositoryProtocol {
    suspend fun getAllNotes(): List<Note>
    suspend fun addNote(note: Note)
    suspend fun saveOrUpdateNote(note: Note)
    suspend fun updateNote(note: Note)
    suspend fun getNotes(friendID: UUID): List<Note>
    suspend fun getUnsentNotes(friendID: UUID): List<Note>
    suspend fun getTotalNotes(friendID: UUID): List<Note>
    suspend fun updateSentStatus(noteIDs: List<UUID>, friendID: UUID, isSent: Boolean)
    suspend fun resetSentStatus(noteID: UUID)
    suspend fun deleteNote(noteID: UUID)
    suspend fun deleteNotesOwnedByFriend(friendID: UUID)
    suspend fun removeNoteFriendLinks(friendID: UUID)
}
