package com.nebo.ourstory.Repositories.Room.Base

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nebo.ourstory.Repositories.Room.Models.CloudSyncMetadataRoom
import com.nebo.ourstory.Repositories.Room.Models.DeletedRecordModelRoom
import com.nebo.ourstory.Repositories.Room.Models.FriendModelRoom
import com.nebo.ourstory.Repositories.Room.Models.NoteFriend
import com.nebo.ourstory.Repositories.Room.Models.NoteModelRoom
import com.nebo.ourstory.Repositories.Room.Models.UserModelRoom
import com.nebo.ourstory.Repositories.Room.StoryDao

@Database(
    entities = [
        UserModelRoom::class, FriendModelRoom::class, NoteModelRoom::class,
        NoteFriend::class, DeletedRecordModelRoom::class, CloudSyncMetadataRoom::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(DatabaseConverters::class)
abstract class DatabaseManager : RoomDatabase() {
    abstract fun stories(): StoryDao

    companion object {
        @Volatile private var instance: DatabaseManager? = null

        fun shared(context: Context): DatabaseManager = instance ?: synchronized(this) {
            instance ?: open(context, "ourstory.sqlite").also { instance = it }
        }

        internal fun open(context: Context, name: String): DatabaseManager =
            Room.databaseBuilder(context.applicationContext, DatabaseManager::class.java, name)
                .build()
    }
}
