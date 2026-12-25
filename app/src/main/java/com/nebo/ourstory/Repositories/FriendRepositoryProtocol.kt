package com.nebo.ourstory.Repositories

import com.nebo.ourstory.Models.Friend
import java.util.UUID

interface FriendRepositoryProtocol {
    suspend fun getAllFriends(): List<Friend>
    suspend fun addNewFriend(friend: Friend)
    suspend fun editFriend(friend: Friend)
    suspend fun deleteFriend(friend: Friend)
    suspend fun deleteFriendWithNotes(friend: Friend)
    suspend fun hideFriend(friend: Friend)
    suspend fun friendExists(id: UUID): Boolean
}
