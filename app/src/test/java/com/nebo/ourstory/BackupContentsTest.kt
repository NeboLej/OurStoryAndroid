package com.nebo.ourstory

import com.nebo.ourstory.Repositories.Room.*
import com.nebo.ourstory.Repositories.Room.Base.DatabaseConverters
import com.nebo.ourstory.Repositories.Room.Models.*
import java.time.Instant
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class BackupContentsTest {
    private val user = UserModelRoom(UUID.randomUUID(), "Катя", "AABBCC")
    private val friend = FriendModelRoom(UUID.randomUUID(), "Amiga", "ABCDEF", user.id, isHidden = true)
    private val story = NoteModelRoom(UUID.randomUUID(), null, "Привет 🌎", Instant.EPOCH, friend.id)
    private val other = story.copy(id = UUID.randomUUID(), ownerID = null)
    private val sent = NoteFriend(story.id, friend.id, true)
    private val pending = NoteFriend(other.id, friend.id, false)
    private val snapshot = BackupContents(listOf(user), listOf(friend), listOf(story, other), listOf(sent, pending))
    private fun plan(policy: BackupConflictPolicy?) =
        snapshot.resolve(setOf(user.id), setOf(friend.id), setOf(story.id), policy)

    @Test fun existingUserFriendOrStoryRequiresExplicitChoice() {
        val none = emptySet<UUID>()
        assertThrows(BackupConflicts::class.java) { snapshot.resolve(setOf(user.id), none, none, null) }
        assertThrows(BackupConflicts::class.java) { snapshot.resolve(none, setOf(friend.id), none, null) }
        assertThrows(BackupConflicts::class.java) { snapshot.resolve(none, none, setOf(story.id), null) }
        assertEquals(plan(BackupConflictPolicy.Replace), snapshot.resolve(none, none, none, null))
    }

    @Test fun skipLeavesExistingTagsAloneAndIncludesNewStoryWithExistingFriend() {
        val changes = plan(BackupConflictPolicy.Skip)
        assertTrue(changes.users.isEmpty() && changes.friends.isEmpty())
        assertEquals(listOf(other), changes.notes)
        assertEquals(listOf(pending), changes.links)
    }

    @Test fun replacePreservesAuthorshipHiddenProfileAndIndependentSentFlags() {
        val changes = plan(BackupConflictPolicy.Replace)
        assertEquals(user.id, changes.friends.single().userID)
        assertTrue(changes.friends.single().isHidden)
        assertEquals(friend.id, changes.notes.first().ownerID)
        assertEquals(listOf(sent, pending), changes.links)
    }

    @Test fun rejectsDuplicateAndDanglingReferencesEvenWithoutSqliteConstraints() {
        assertThrows(IllegalArgumentException::class.java) { snapshot.copy(users = emptyList()) }
        assertThrows(IllegalArgumentException::class.java) { snapshot.copy(friends = emptyList(), links = emptyList()) }
        assertThrows(IllegalArgumentException::class.java) { snapshot.copy(notes = listOf(other)) }
        assertThrows(IllegalArgumentException::class.java) { snapshot.copy(links = listOf(sent, sent)) }
        assertThrows(IllegalArgumentException::class.java) { snapshot.copy(notes = listOf(story, other, other)) }
    }

    @Test fun decodesBlobIdsTextAndLegacyNumericDatesByColumn() {
        val codec = DatabaseConverters()
        val decoded = BackupContents.read { sql ->
            when {
                sql == "PRAGMA integrity_check" -> listOf(listOf("ok"))
                sql == "PRAGMA foreign_key_check" -> emptyList()
                "sqlite_master" in sql -> listOf("user", "friend", "note", "noteFriend").map { listOf(it) }
                sql.endsWith("FROM user") -> listOf(listOf(codec.encodeUUID(user.id), user.name, user.color, 0.125))
                sql.endsWith("FROM friend") -> listOf(listOf(friend.id.toString(), friend.name, friend.color,
                    codec.encodeUUID(user.id), 0L, null, 1L))
                sql.endsWith("FROM note") -> listOf(listOf(codec.encodeUUID(story.id), null, story.text,
                    "2024-02-29 13:12:25.125", codec.encodeUUID(friend.id), null))
                sql.endsWith("FROM noteFriend") -> listOf(listOf(codec.encodeUUID(story.id), friend.id.toString(), 1L, null))
                else -> error(sql)
            }
        }
        assertEquals(Instant.parse("2001-01-01T00:00:00.125Z"), decoded.users.single().updatedDate)
        assertEquals(Instant.EPOCH, decoded.friends.single().lastSyncDate)
        assertEquals(Instant.parse("2024-02-29T13:12:25.125Z"), decoded.notes.single().date)
        assertEquals(sent, decoded.links.single())
    }
}
