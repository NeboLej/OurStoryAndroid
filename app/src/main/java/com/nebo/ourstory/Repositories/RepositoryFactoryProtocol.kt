package com.nebo.ourstory.Repositories

import androidx.room.withTransaction
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import com.nebo.ourstory.Repositories.Room.FriendRepository
import com.nebo.ourstory.Repositories.Room.NoteRepository
import com.nebo.ourstory.Repositories.Room.UserRepository

interface RepositoryFactoryProtocol {
    val userRepository: UserRepositoryProtocol
    val friendRepository: FriendRepositoryProtocol
    val noteRepository: NoteRepositoryProtocol
    suspend fun <T> transaction(block: suspend () -> T): T
}

class RepositoryFactory(private val db: DatabaseManager) : RepositoryFactoryProtocol {
    override val userRepository = UserRepository(db.stories())
    override val friendRepository = FriendRepository(db.stories())
    override val noteRepository = NoteRepository(db.stories())

    override suspend fun <T> transaction(block: suspend () -> T): T = db.withTransaction(block)
}
