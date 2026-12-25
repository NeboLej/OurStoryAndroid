package com.nebo.ourstory.Repositories

import com.nebo.ourstory.Models.User

interface UserRepositoryProtocol {
    suspend fun getAllUsers(): List<User>
    suspend fun addNewUser(user: User)
}
