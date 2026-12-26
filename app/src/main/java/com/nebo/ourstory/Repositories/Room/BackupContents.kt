package com.nebo.ourstory.Repositories.Room

import com.nebo.ourstory.Repositories.Room.Base.DatabaseConverters
import com.nebo.ourstory.Repositories.Room.Models.*
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlin.math.roundToLong

enum class BackupConflictPolicy { Replace, Skip }
class BackupConflicts : Exception()

data class RestorePlan(
    val users: List<UserModelRoom>,
    val friends: List<FriendModelRoom>,
    val notes: List<NoteModelRoom>,
    val links: List<NoteFriend>
)

// Only the four portable tables participate in a restore. Never execute SQL from the file.
data class BackupContents(
    val users: List<UserModelRoom>,
    val friends: List<FriendModelRoom>,
    val notes: List<NoteModelRoom>,
    val links: List<NoteFriend>
) {
    init {
        val userIDs = users.mapTo(hashSetOf()) { it.id }
        val friendIDs = friends.mapTo(hashSetOf()) { it.id }
        val noteIDs = notes.mapTo(hashSetOf()) { it.id }
        require(users.size == userIDs.size && friends.size == friendIDs.size && notes.size == noteIDs.size)
        require(links.mapTo(hashSetOf()) { it.noteID to it.friendID }.size == links.size)
        require(friends.all { it.userID == null || it.userID in userIDs })
        require(notes.all { it.ownerID == null || it.ownerID in friendIDs })
        require(links.all { it.noteID in noteIDs && it.friendID in friendIDs })
    }

    fun resolve(userIDs: Set<UUID>, friendIDs: Set<UUID>, noteIDs: Set<UUID>, policy: BackupConflictPolicy?): RestorePlan {
        if (policy == BackupConflictPolicy.Replace) return RestorePlan(users, friends, notes, links)
        val newUsers = users.filterNot { it.id in userIDs }
        val newFriends = friends.filterNot { it.id in friendIDs }
        val newNotes = notes.filterNot { it.id in noteIDs }
        if (policy == null && (newUsers.size != users.size || newFriends.size != friends.size || newNotes.size != notes.size)) {
            throw BackupConflicts()
        }
        return RestorePlan(newUsers, newFriends, newNotes, links.filterNot { it.noteID in noteIDs })
    }

    companion object {
        private val codec = DatabaseConverters()

        private fun Any.id(): UUID = when (this) {
            is ByteArray -> codec.decodeUUID(this)
            is String -> UUID.fromString(this).also { require(it.toString().equals(this, true)) }
            else -> error("Invalid UUID")
        }

        private fun Any?.flag(): Boolean = when (this) {
            0L -> false
            1L -> true
            else -> error("Invalid boolean")
        }

        private fun Any.date(updated: Boolean = false): Instant {
            val value = when (this) {
                is String -> codec.decodeDate(this)
                is Number -> {
                    // Legacy updatedDate used Foundation's reference date. GRDB reads other numeric dates as Unix seconds.
                    val seconds = toDouble() + if (updated) 978307200 else 0
                    Instant.ofEpochMilli((seconds * 1000).roundToLong())
                }
                else -> error("Invalid date")
            }
            require(value.atZone(ZoneOffset.UTC).year in 1..9999)
            return value
        }

        fun read(query: (String) -> List<List<Any?>>): BackupContents {
            require(query("PRAGMA integrity_check").single().single() == "ok")
            require(query("PRAGMA foreign_key_check").isEmpty())
            require(query("SELECT name FROM sqlite_master WHERE type='table' AND name IN ('user','friend','note','noteFriend') AND upper(sql) NOT LIKE '%VIRTUAL TABLE%'").size == 4)
            val users = query("SELECT id,name,color,updatedDate FROM user").map {
                UserModelRoom(it[0]!!.id(), it[1] as String, it[2] as String, it[3]?.date(true))
            }
            val friends = query("SELECT id,name,color,userID,lastSyncDate,updatedDate,isHidden FROM friend").map {
                FriendModelRoom(it[0]!!.id(), it[1] as String, it[2] as String, it[3]?.id(),
                    it[4]?.date(), it[5]?.date(true), it[6].flag())
            }
            val notes = query("SELECT id,title,text,date,ownerID,updatedDate FROM note").map {
                NoteModelRoom(it[0]!!.id(), it[1] as String?, it[2] as String, it[3]!!.date(), it[4]?.id(), it[5]?.date(true))
            }
            val links = query("SELECT noteID,friendID,isSent,updatedDate FROM noteFriend").map {
                NoteFriend(it[0]!!.id(), it[1]!!.id(), it[2].flag(), it[3]?.date(true))
            }
            return BackupContents(users, friends, notes, links)
        }
    }
}
