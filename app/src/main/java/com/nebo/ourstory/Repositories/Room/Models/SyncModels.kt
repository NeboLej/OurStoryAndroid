package com.nebo.ourstory.Repositories.Room.Models

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant

@Entity(tableName = "deletedRecord", primaryKeys = ["recordType", "recordID"])
data class DeletedRecordModelRoom(
    val recordType: String,
    val recordID: String,
    val deletionDate: Instant
)

@Entity(tableName = "cloudSyncMetadata")
class CloudSyncMetadataRoom(
    @PrimaryKey val key: String,
    val value: String?,
    val dataValue: ByteArray?
)
