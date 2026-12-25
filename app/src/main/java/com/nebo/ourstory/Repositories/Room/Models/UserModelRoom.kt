package com.nebo.ourstory.Repositories.Room.Models

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.nebo.ourstory.Models.User
import java.time.Instant
import java.util.UUID

@Entity(tableName = "user")
data class UserModelRoom(
    @PrimaryKey val id: UUID,
    val name: String,
    val color: String,
    val updatedDate: Instant? = null
) {
    fun toUser() = User(id, name, color)
}
