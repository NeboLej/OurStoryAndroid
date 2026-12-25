package com.nebo.ourstory.Repositories.Room.Models

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.nebo.ourstory.Models.Note
import java.time.Instant
import java.util.UUID

@Entity(
    tableName = "note",
    foreignKeys = [ForeignKey(
        entity = FriendModelRoom::class,
        parentColumns = ["id"], childColumns = ["ownerID"],
        onDelete = ForeignKey.RESTRICT, onUpdate = ForeignKey.CASCADE
    )],
    indices = [Index("ownerID"), Index("date")]
)
data class NoteModelRoom(
    @PrimaryKey val id: UUID,
    val title: String?,
    val text: String,
    val date: Instant,
    val ownerID: UUID? = null,
    val updatedDate: Instant? = null
)

@Entity(
    tableName = "noteFriend",
    primaryKeys = ["noteID", "friendID"],
    foreignKeys = [
        ForeignKey(
            entity = NoteModelRoom::class,
            parentColumns = ["id"], childColumns = ["noteID"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = FriendModelRoom::class,
            parentColumns = ["id"], childColumns = ["friendID"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("friendID", "isSent")]
)
data class NoteFriend(
    val noteID: UUID,
    val friendID: UUID,
    @ColumnInfo(defaultValue = "0") val isSent: Boolean = false,
    val updatedDate: Instant? = null
)

data class TaggedFriend(
    @Embedded val link: NoteFriend,
    @Relation(entity = FriendModelRoom::class, parentColumn = "friendID", entityColumn = "id")
    val profile: FriendWithUser
)

data class NoteWithFriends(
    @Embedded val note: NoteModelRoom,
    @Relation(entity = FriendModelRoom::class, parentColumn = "ownerID", entityColumn = "id")
    val owner: FriendWithUser?,
    @Relation(entity = NoteFriend::class, parentColumn = "id", entityColumn = "noteID")
    val links: List<TaggedFriend>
) {
    fun toNote() = Note(
        id = note.id,
        title = note.title,
        date = note.date,
        text = note.text,
        friends = links.map { it.profile.toFriend() },
        owner = owner?.toFriend(),
        syncedFriendIDs = links.filter { it.link.isSent }.mapTo(mutableSetOf()) { it.link.friendID }
    )
}
