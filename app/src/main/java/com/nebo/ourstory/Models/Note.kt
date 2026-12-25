package com.nebo.ourstory.Models

import java.time.Instant
import java.util.Collections
import java.util.UUID

class Note(
    val id: UUID = UUID.randomUUID(),
    val title: String? = null,
    val date: Instant,
    val text: String,
    friends: List<Friend>,
    val owner: Friend? = null,
    syncedFriendIDs: Set<UUID> = emptySet()
) {
    val friends: List<Friend> = Collections.unmodifiableList(ArrayList(friends))
    val syncedFriendIDs: Set<UUID> = Collections.unmodifiableSet(HashSet(syncedFriendIDs))

    init {
        val taggedIDs = this.friends.mapTo(hashSetOf()) { it.id }
        require(taggedIDs.size == this.friends.size) { "Duplicate noteFriend link" }
        require(taggedIDs.containsAll(this.syncedFriendIDs)) { "Sent status requires a noteFriend link" }
    }

    val baseDate: BaseDate get() = BaseDate(date)
    val isSyncedWithAllFriends: Boolean
        get() = friends.isNotEmpty() && friends.all(::isSynced)

    fun isSynced(friend: Friend): Boolean = friend.id in syncedFriendIDs

    fun markedSynced(friendID: UUID): Note {
        if (friendID in syncedFriendIDs || friends.none { it.id == friendID }) return this
        return Note(id, title, date, text, friends, owner, syncedFriendIDs + friendID)
    }

    fun replacingFriend(friend: Friend): Note {
        val isOwner = owner?.id == friend.id
        if (!isOwner && friends.none { it.id == friend.id }) return this
        return Note(
            id, title, date, text,
            friends = friends.map { if (it.id == friend.id) friend else it },
            owner = if (isOwner) friend else owner,
            syncedFriendIDs = syncedFriendIDs
        )
    }

    // Editing rebuilds all noteFriend rows with isSent = false in the iOS repository.
    fun copy(
        title: String? = null,
        date: Instant? = null,
        text: String? = null,
        friends: List<Friend>? = null
    ) = Note(id, title ?: this.title, date ?: this.date, text ?: this.text, friends ?: this.friends, owner)

    override fun equals(other: Any?): Boolean = other is Note &&
        id == other.id && title == other.title && date == other.date && text == other.text &&
        friends == other.friends && owner == other.owner && syncedFriendIDs == other.syncedFriendIDs

    override fun hashCode(): Int = java.util.Objects.hash(id, title, date, text, friends, owner, syncedFriendIDs)
}
