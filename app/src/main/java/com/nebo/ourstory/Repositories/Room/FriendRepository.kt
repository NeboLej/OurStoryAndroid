package com.nebo.ourstory.Repositories.Room

import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Repositories.FriendRepositoryProtocol
import com.nebo.ourstory.Repositories.Room.Models.FriendModelRoom
import java.time.Instant
import java.util.UUID

class FriendRepository(private val dao: StoryDao) : FriendRepositoryProtocol {
    override suspend fun getAllFriends() = dao.getVisibleFriends().map { it.toFriend() }

    override suspend fun friendExists(id: UUID) = dao.friendExists(id)

    override suspend fun addNewFriend(friend: Friend) = write(friend, editing = false)

    override suspend fun editFriend(friend: Friend) = write(friend, editing = true)

    private suspend fun write(friend: Friend, editing: Boolean) {
        val now = Instant.now()
        val row = FriendModelRoom(
            friend.id, friend.name, friend.color, friend.user?.id,
            friend.lastSyncDate, now, friend.isHidden
        )
        dao.writeFriend(row, friend.user?.toRow(now), editing)
    }

    override suspend fun deleteFriend(friend: Friend) {
        dao.deleteFriend(friend.id)
    }

    override suspend fun deleteFriendWithNotes(friend: Friend) = dao.deleteFriendWithNotes(friend.id)

    override suspend fun hideFriend(friend: Friend) = dao.hideFriend(friend.id, Instant.now())
}
