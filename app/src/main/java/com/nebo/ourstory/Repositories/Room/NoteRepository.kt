package com.nebo.ourstory.Repositories.Room

import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Repositories.NoteRepositoryProtocol
import com.nebo.ourstory.Repositories.Room.Models.NoteFriend
import com.nebo.ourstory.Repositories.Room.Models.NoteModelRoom
import com.nebo.ourstory.Repositories.Room.Models.NoteWithFriends
import java.time.Instant
import java.util.UUID

class NoteRepository(private val dao: StoryDao) : NoteRepositoryProtocol {
    override suspend fun getAllNotes() = dao.getAllNotes().map(NoteWithFriends::toNote)

    override suspend fun getNotes(friendID: UUID) =
        dao.taggedNotes(friendID, unsentOnly = false).map(NoteWithFriends::toNote)

    override suspend fun getUnsentNotes(friendID: UUID) =
        dao.taggedNotes(friendID, unsentOnly = true).map(NoteWithFriends::toNote)

    override suspend fun getTotalNotes(friendID: UUID) =
        dao.totalNotes(friendID).map(NoteWithFriends::toNote)

    override suspend fun addNote(note: Note) = write(note, NoteWrite.Insert)
    override suspend fun updateNote(note: Note) = write(note, NoteWrite.Update)
    override suspend fun saveOrUpdateNote(note: Note) = write(note, NoteWrite.Upsert)

    private suspend fun write(note: Note, mode: NoteWrite) {
        val now = Instant.now()
        val row = NoteModelRoom(note.id, note.title, note.text, note.date, note.owner?.id, now)
        val links = note.friends.map { NoteFriend(note.id, it.id, isSent = false, updatedDate = now) }
        dao.saveNote(row, links, mode)
    }

    override suspend fun updateSentStatus(noteIDs: List<UUID>, friendID: UUID, isSent: Boolean) {
        if (noteIDs.isNotEmpty()) dao.updateSentStatus(noteIDs, friendID, isSent, Instant.now())
    }

    override suspend fun resetSentStatus(noteID: UUID) = dao.resetSentStatus(noteID, Instant.now())

    override suspend fun deleteNote(noteID: UUID) {
        dao.deleteNote(noteID)
    }

    override suspend fun deleteNotesOwnedByFriend(friendID: UUID) = dao.deleteOwnedNotes(friendID)

    override suspend fun removeNoteFriendLinks(friendID: UUID) = dao.removeTags(friendID)
}
