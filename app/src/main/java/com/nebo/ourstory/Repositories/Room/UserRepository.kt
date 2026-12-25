package com.nebo.ourstory.Repositories.Room

import com.nebo.ourstory.Models.User
import com.nebo.ourstory.Repositories.Room.Models.UserModelRoom
import com.nebo.ourstory.Repositories.UserRepositoryProtocol
import java.time.Instant

internal fun User.toRow(now: Instant) = UserModelRoom(id, name, color, now)

class UserRepository(private val dao: StoryDao) : UserRepositoryProtocol {
    override suspend fun getAllUsers() = dao.getAllUsers().map { it.toUser() }

    override suspend fun addNewUser(user: User) {
        dao.insertUserIfMissing(user.toRow(Instant.now()))
    }
}
