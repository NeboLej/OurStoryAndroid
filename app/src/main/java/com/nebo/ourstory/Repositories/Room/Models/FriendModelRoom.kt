package com.nebo.ourstory.Repositories.Room.Models

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.nebo.ourstory.Models.Friend
import java.time.Instant
import java.util.UUID

@Entity(
    tableName = "friend",
    foreignKeys = [ForeignKey(
        entity = UserModelRoom::class,
        parentColumns = ["id"], childColumns = ["userID"],
        onDelete = ForeignKey.RESTRICT, onUpdate = ForeignKey.CASCADE
    )],
    indices = [Index("userID")]
)
data class FriendModelRoom(
    @PrimaryKey val id: UUID,
    val name: String,
    val color: String,
    val userID: UUID? = null,
    val lastSyncDate: Instant? = null,
    val updatedDate: Instant? = null,
    @ColumnInfo(defaultValue = "0") val isHidden: Boolean = false
)

data class FriendWithUser(
    @Embedded val friend: FriendModelRoom,
    @Relation(parentColumn = "userID", entityColumn = "id")
    val user: UserModelRoom?
) {
    fun toFriend() = Friend(
        friend.id, friend.name, friend.color, user?.toUser(), friend.lastSyncDate, friend.isHidden
    )
}
