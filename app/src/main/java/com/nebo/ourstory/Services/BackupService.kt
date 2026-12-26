package com.nebo.ourstory.Services

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.nebo.ourstory.Repositories.Room.BackupContents
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class DatabaseBackup(val file: File, val date: Instant)
data class BackupDetails(val noteCount: Int, val friendCount: Int)

class BackupService(private val db: DatabaseManager, private val directory: File) {
    companion object {
        const val DIRECTORY = "DatabaseBackups"
        private val lock = Mutex()
    }

    private suspend fun <T> access(block: () -> T) = withContext(Dispatchers.IO) {
        lock.withLock {
            check(directory.isDirectory || directory.mkdirs())
            // A process killed during a copy may leave an unpublished snapshot behind.
            directory.listFiles { _, name -> name.startsWith(".") && name.endsWith(".tmp") }
                ?.forEach { SQLiteDatabase.deleteDatabase(it) }
            block()
        }
    }

    private fun files() = checkNotNull(directory.listFiles())
        .filter { it.isFile && it.extension == "ourstory" }
        .map { DatabaseBackup(it, Instant.ofEpochMilli(it.lastModified())) }
        .sortedByDescending { it.date }

    suspend fun list() = access { files() }

    private fun checked(backup: DatabaseBackup): File = backup.file.also {
        require(it.canonicalFile.parentFile == directory.canonicalFile && it.isFile && it.extension == "ourstory")
    }

    suspend fun read(backup: DatabaseBackup) = access { readContents(checked(backup)) }

    suspend fun details(backup: DatabaseBackup) = access {
        open(checked(backup), false).use { source ->
            fun count(table: String) = source.compileStatement("SELECT count(*) FROM $table").use {
                it.simpleQueryForLong().toInt()
            }
            BackupDetails(count("note"), count("friend"))
        }
    }

    suspend fun export(backup: DatabaseBackup, destination: () -> OutputStream) = access {
        checked(backup).inputStream().use { input -> destination().use { input.copyTo(it) } }
    }

    suspend fun importBackup(name: String, source: () -> InputStream) = access {
        require(name.endsWith(".ourstory", ignoreCase = true))
        publish { file -> source().use { input -> file.outputStream().use { input.copyTo(it) } } }
    }

    suspend fun createIfNeeded() = access {
        val latest = files().firstOrNull()
        if (latest == null || Duration.between(latest.date, Instant.now()) >= Duration.ofHours(48)) snapshot()
    }

    suspend fun create() = access { snapshot() }

    // VACUUM INTO takes a consistent SQLite snapshot, including committed pages still in the WAL.
    private fun snapshot() = publish { file ->
        db.openHelper.writableDatabase.execSQL("VACUUM INTO ?", arrayOf(file.absolutePath))
    }

    private fun publish(write: (File) -> Unit): DatabaseBackup {
        val id = UUID.randomUUID()
        val stage = File(directory, ".$id.tmp")
        val target = File(directory, "OurStory-$id.ourstory")
        try {
            write(stage)
            require(stage.length() >= 100)
            open(stage, true).use { source ->
                source.rawQuery("PRAGMA journal_mode=DELETE", null).use {
                    check(it.moveToFirst() && it.getString(0).equals("delete", true))
                }
            }
            readContents(stage)
            check(stage.renameTo(target))
            files().filterNot { it.file == target }.drop(9).forEach { check(it.file.delete()) }
            return DatabaseBackup(target, Instant.ofEpochMilli(target.lastModified()))
        } finally {
            SQLiteDatabase.deleteDatabase(stage)
        }
    }

    private fun open(file: File, writable: Boolean): SQLiteDatabase {
        val mode = if (writable) SQLiteDatabase.OPEN_READWRITE else SQLiteDatabase.OPEN_READONLY
        return SQLiteDatabase.openDatabase(file.path, null, mode or SQLiteDatabase.NO_LOCALIZED_COLLATORS) {
            // A damaged import must not trigger Android's default database deletion handler.
        }
    }

    private fun readContents(file: File) = open(file, false).use { source ->
        BackupContents.read { sql ->
            source.rawQuery(sql, null).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(List(cursor.columnCount) { index ->
                        when (cursor.getType(index)) {
                            Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(index)
                            Cursor.FIELD_TYPE_FLOAT -> cursor.getDouble(index)
                            Cursor.FIELD_TYPE_BLOB -> cursor.getBlob(index)
                            Cursor.FIELD_TYPE_STRING -> cursor.getString(index)
                            else -> null
                        }
                    })
                }
            }
        }
    }
}
