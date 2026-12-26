package com.nebo.ourstory.Repositories.Room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.nebo.ourstory.Repositories.Room.Models.DeletedRecordModelRoom
import com.nebo.ourstory.Repositories.Room.Models.FriendModelRoom
import com.nebo.ourstory.Repositories.Room.Models.FriendWithUser
import com.nebo.ourstory.Repositories.Room.Models.NoteFriend
import com.nebo.ourstory.Repositories.Room.Models.NoteModelRoom
import com.nebo.ourstory.Repositories.Room.Models.NoteWithFriends
import com.nebo.ourstory.Repositories.Room.Models.UserModelRoom
import java.time.Instant
import java.util.UUID

enum class NoteWrite { Insert, Update, Upsert }

@Dao
abstract class StoryDao {
    @Query("SELECT id FROM user")
    protected abstract suspend fun userIDs(): List<UUID>

    @Query("SELECT id FROM friend")
    protected abstract suspend fun friendIDs(): List<UUID>

    @Query("SELECT DISTINCT date FROM note")
    abstract suspend fun noteDates(): List<Instant>

    @Query("SELECT id FROM note")
    protected abstract suspend fun noteIDs(): List<UUID>

    @Transaction
    open suspend fun restore(contents: BackupContents, policy: BackupConflictPolicy?) {
        val plan = contents.resolve(userIDs().toHashSet(), friendIDs().toHashSet(), noteIDs().toHashSet(), policy)
        val now = Instant.now()
        for (user in plan.users) {
            saveUser(user.copy(updatedDate = now))
            clearDeletion("CD_User", user.id.key())
        }
        for (friend in plan.friends) {
            saveFriend(friend.copy(updatedDate = now))
            clearDeletion("CD_Friend", friend.id.key())
        }
        val tags = plan.links.groupBy { it.noteID }
        for (note in plan.notes) {
            saveNote(note.copy(updatedDate = now), tags[note.id].orEmpty().map { it.copy(updatedDate = now) })
        }
    }

    @Query("SELECT * FROM user")
    abstract suspend fun getAllUsers(): List<UserModelRoom>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertUserIfMissing(user: UserModelRoom)

    @Upsert
    abstract suspend fun saveUser(user: UserModelRoom)

    @Transaction
    @Query("SELECT * FROM friend WHERE isHidden = 0")
    abstract suspend fun getVisibleFriends(): List<FriendWithUser>

    @Query("SELECT EXISTS(SELECT 1 FROM friend WHERE id = :id)")
    abstract suspend fun friendExists(id: UUID): Boolean

    @Upsert
    abstract suspend fun saveFriend(friend: FriendModelRoom)

    @Transaction
    open suspend fun writeFriend(friend: FriendModelRoom, user: UserModelRoom?, editing: Boolean) {
        require(friend.userID == user?.id)
        check(friendExists(friend.id) == editing) { if (editing) "Missing friend" else "Duplicate friend" }
        if (user != null) insertUserIfMissing(user)
        saveFriend(friend)
        clearDeletion("CD_Friend", friend.id.key())
    }

    @Transaction
    @Query("SELECT * FROM note ORDER BY date DESC")
    abstract suspend fun getAllNotes(): List<NoteWithFriends>

    @Transaction
    @Query("""
        SELECT note.* FROM note JOIN noteFriend ON note.id = noteFriend.noteID
        WHERE friendID = :id AND (:unsentOnly = 0 OR isSent = 0)
        ORDER BY note.date DESC
    """)
    abstract suspend fun taggedNotes(id: UUID, unsentOnly: Boolean): List<NoteWithFriends>

    @Transaction
    @Query("""
        SELECT * FROM note WHERE ownerID = :id
        OR id IN (SELECT noteID FROM noteFriend WHERE friendID = :id)
        ORDER BY date DESC
    """)
    abstract suspend fun totalNotes(id: UUID): List<NoteWithFriends>

    @Query("SELECT EXISTS(SELECT 1 FROM note WHERE id = :id)")
    protected abstract suspend fun noteExists(id: UUID): Boolean

    @Upsert
    protected abstract suspend fun saveNoteRow(note: NoteModelRoom)

    @Query("DELETE FROM noteFriend WHERE noteID = :noteID")
    protected abstract suspend fun clearTags(noteID: UUID)

    @Insert
    protected abstract suspend fun insertTags(links: List<NoteFriend>)

    @Transaction
    open suspend fun saveNote(
        note: NoteModelRoom,
        links: List<NoteFriend>,
        mode: NoteWrite = NoteWrite.Upsert
    ) {
        require(links.all { it.noteID == note.id }) { "Tag belongs to another note" }
        when (mode) {
            NoteWrite.Insert -> if (noteExists(note.id)) return
            NoteWrite.Update -> check(noteExists(note.id)) { "Missing note" }
            NoteWrite.Upsert -> Unit
        }
        val newIDs = links.mapTo(hashSetOf()) { it.friendID }
        val removed = tagsForNote(note.id).filterNot { it.friendID in newIDs }
        saveNoteRow(note)
        clearTags(note.id)
        insertTags(links)
        recordTags(removed, Instant.now())
        clearDeletion("CD_Note", note.id.key())
        for (link in links) clearDeletion("CD_NoteFriend", link.key())
    }

    @Query("UPDATE noteFriend SET isSent = :sent, updatedDate = :now WHERE friendID = :friendID AND noteID IN (:ids)")
    protected abstract suspend fun updateBatch(ids: List<UUID>, friendID: UUID, sent: Boolean, now: Instant)

    @Transaction
    open suspend fun updateSentStatus(ids: List<UUID>, friendID: UUID, sent: Boolean, now: Instant) {
        // Leave space for the other bind arguments on SQLite builds limited to 999.
        ids.chunked(900).forEach { updateBatch(it, friendID, sent, now) }
    }

    @Query("UPDATE noteFriend SET isSent = 0, updatedDate = :now WHERE noteID = :id")
    abstract suspend fun resetSentStatus(id: UUID, now: Instant)

    @Upsert
    protected abstract suspend fun recordDeleted(records: List<DeletedRecordModelRoom>)

    @Query("DELETE FROM deletedRecord WHERE recordType = :type AND recordID = :key")
    protected abstract suspend fun clearDeletion(type: String, key: String)

    private fun UUID.key() = toString().uppercase()
    private fun NoteFriend.key() = noteID.key() + "_" + friendID.key()

    private suspend fun recordTags(tags: List<NoteFriend>, now: Instant) {
        if (tags.isNotEmpty()) {
            recordDeleted(tags.map { DeletedRecordModelRoom("CD_NoteFriend", it.key(), now) })
        }
    }

    @Query("SELECT * FROM noteFriend WHERE noteID = :id")
    protected abstract suspend fun tagsForNote(id: UUID): List<NoteFriend>

    @Query("SELECT * FROM noteFriend WHERE friendID = :id")
    protected abstract suspend fun tagsForFriend(id: UUID): List<NoteFriend>

    @Query("DELETE FROM note WHERE id = :id")
    protected abstract suspend fun deleteNoteRow(id: UUID): Int

    @Transaction
    open suspend fun deleteNote(id: UUID): Int {
        val tags = tagsForNote(id)
        val count = deleteNoteRow(id)
        if (count > 0) {
            val now = Instant.now()
            recordTags(tags, now)
            recordDeleted(listOf(DeletedRecordModelRoom("CD_Note", id.key(), now)))
        }
        return count
    }

    @Query("DELETE FROM friend WHERE id = :id")
    protected abstract suspend fun deleteFriendRow(id: UUID): Int

    @Transaction
    open suspend fun deleteFriend(id: UUID): Int {
        val tags = tagsForFriend(id)
        val count = deleteFriendRow(id)
        if (count > 0) {
            val now = Instant.now()
            recordTags(tags, now)
            recordDeleted(listOf(DeletedRecordModelRoom("CD_Friend", id.key(), now)))
        }
        return count
    }

    @Query("SELECT id FROM note WHERE ownerID = :id")
    protected abstract suspend fun ownedNoteIDs(id: UUID): List<UUID>

    @Transaction
    open suspend fun deleteOwnedNotes(id: UUID) {
        ownedNoteIDs(id).forEach { deleteNote(it) }
    }

    @Query("""
        SELECT tag.noteID FROM noteFriend AS tag
        WHERE tag.friendID = :id AND EXISTS (
            SELECT 1 FROM noteFriend AS other
            WHERE other.noteID = tag.noteID AND other.friendID != :id
        )
    """)
    protected abstract suspend fun sharedTaggedNoteIDs(id: UUID): List<UUID>

    @Transaction
    open suspend fun deleteFriendWithNotes(id: UUID) {
        val owned = ownedNoteIDs(id)
        val shared = sharedTaggedNoteIDs(id).toHashSet()
        val related = owned.toMutableSet()
        tagsForFriend(id).mapTo(related) { it.noteID }
        related.removeAll(shared)
        related.forEach { deleteNote(it) }

        // A retained story still needs its author. Both paths remove only this friend's tags.
        if (owned.any { it in shared }) hideFriend(id, Instant.now()) else deleteFriend(id)
    }

    @Query("DELETE FROM noteFriend WHERE friendID = :id")
    protected abstract suspend fun removeTagRows(id: UUID)

    @Transaction
    open suspend fun removeTags(id: UUID) {
        recordTags(tagsForFriend(id), Instant.now())
        removeTagRows(id)
    }

    @Query("UPDATE friend SET isHidden = 1, updatedDate = :updatedDate WHERE id = :id")
    protected abstract suspend fun markHidden(id: UUID, updatedDate: Instant)

    @Transaction
    open suspend fun hideFriend(id: UUID, updatedDate: Instant) {
        removeTags(id)
        markHidden(id, updatedDate)
    }
}
