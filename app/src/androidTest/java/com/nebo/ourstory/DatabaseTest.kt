package com.nebo.ourstory

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import com.nebo.ourstory.Repositories.Room.Models.FriendModelRoom
import com.nebo.ourstory.Repositories.Room.Models.NoteFriend
import com.nebo.ourstory.Repositories.Room.Models.NoteModelRoom
import com.nebo.ourstory.Repositories.Room.Models.UserModelRoom
import com.nebo.ourstory.Services.BackupService
import com.nebo.ourstory.Services.BackupDetails
import com.nebo.ourstory.Repositories.Room.BackupConflictPolicy
import com.nebo.ourstory.Repositories.Room.BackupConflicts
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class DatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "test-${UUID.randomUUID()}.sqlite"
    private lateinit var db: DatabaseManager
    private val directory = context.cacheDir.resolve(name)
    private val backups get() = BackupService(db, directory)
    private val dao get() = db.stories()
    private val sql get() = db.openHelper.writableDatabase
    private val date = Instant.parse("2024-03-01T00:30:00.123Z")
    private val user = UserModelRoom(UUID.randomUUID(), "Анна", "FF7A00", date)
    private val author = FriendModelRoom(UUID.randomUUID(), "Аня", "FF7A00", user.id, date)
    private val tag = FriendModelRoom(UUID.randomUUID(), "Друг", "A8E600")
    private val note = NoteModelRoom(UUID.randomUUID(), null, "История", date, author.id)
    private val sent = NoteFriend(note.id, tag.id, true, date)

    @Before
    fun open() {
        db = DatabaseManager.open(context, name)
        assertEquals(1, scalar("PRAGMA foreign_keys"))
    }

    @After
    fun close() {
        db.close()
        context.deleteDatabase(name)
        directory.deleteRecursively()
    }

    private fun scalar(query: String) = sql.query(query).use {
        check(it.moveToFirst())
        it.getInt(0)
    }

    private fun checkIntegrity() {
        sql.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        sql.query("PRAGMA integrity_check").use {
            assertTrue(it.moveToFirst())
            assertEquals("ok", it.getString(0))
        }
    }

    private suspend fun seed() {
        dao.saveUser(user)
        dao.saveFriend(author)
        dao.saveFriend(tag)
        dao.saveNote(note, listOf(sent))
    }

    private suspend fun rejects(block: suspend () -> Unit) {
        try {
            block()
            fail("Expected a SQLite constraint failure")
        } catch (_: SQLiteConstraintException) {
            checkIntegrity()
        }
    }

    @Test
    fun roundTripWithSharedProfileAndDistinctDeliveryFlags() = runBlocking {
        seed()
        dao.saveFriend(tag.copy(userID = user.id))
        dao.saveNote(note, listOf(sent, NoteFriend(note.id, author.id)))
        dao.saveUser(user.copy(name = "Anna"))
        db.close()
        db = DatabaseManager.open(context, name)
        val result = dao.getAllNotes().single().toNote()
        assertEquals("Anna", result.owner?.user?.name)
        assertEquals(author.id, result.owner?.id)
        assertEquals(date, result.owner?.lastSyncDate)
        assertEquals(2, result.friends.size)
        assertTrue(result.friends.all { it.user?.id == user.id })
        assertEquals(setOf(tag.id), result.syncedFriendIDs)
        assertFalse(result.isSyncedWithAllFriends)
        checkIntegrity()
    }

    @Test
    fun restrictsParentsAndRejectsOrphanReferences() = runBlocking {
        seed()
        rejects { sql.execSQL("DELETE FROM user") }
        rejects { dao.deleteFriend(author.id) }
        rejects { dao.saveFriend(tag.copy(userID = UUID.randomUUID())) }
        rejects { dao.saveNote(note.copy(ownerID = UUID.randomUUID()), emptyList()) }
        rejects { sql.execSQL("INSERT INTO noteFriend VALUES(randomblob(16),randomblob(16),0,NULL)") }
        assertEquals(setOf(tag.id), dao.getAllNotes().single().toNote().syncedFriendIDs)
    }

    @Test
    fun failedEditRollsBackStoryAndAllTags() = runBlocking {
        seed()
        val edit = note.copy(text = "Новый текст")
        rejects { dao.saveNote(edit, listOf(sent, sent)) }
        rejects { dao.saveNote(edit, listOf(sent, sent.copy(friendID = UUID.randomUUID()))) }
        val original = dao.getAllNotes().single()
        assertEquals(note, original.note)
        assertEquals(sent, original.links.single().link)
        dao.saveNote(edit, listOf(sent.copy(isSent = false)))
        assertTrue(dao.getAllNotes().single().toNote().syncedFriendIDs.isEmpty())
    }

    @Test
    fun deletingTagOrStoryCascadesOnlyToLinks() = runBlocking {
        seed()
        val other = note.copy(id = UUID.randomUUID(), ownerID = null)
        dao.saveNote(other, listOf(sent.copy(noteID = other.id)))
        assertEquals(1, dao.deleteNote(other.id))
        assertEquals(1, scalar("SELECT COUNT(*) FROM noteFriend"))
        assertEquals(2, scalar("SELECT COUNT(*) FROM friend"))
        assertEquals(1, dao.deleteFriend(tag.id))
        assertTrue(dao.getAllNotes().single().links.isEmpty())
        checkIntegrity()
    }

    @Test
    fun hidePreservesAuthorshipAndDeleteWithNotesPreservesOtherStories() = runBlocking {
        seed()
        val own = note.copy(id = UUID.randomUUID(), ownerID = null)
        dao.saveNote(own, listOf(NoteFriend(own.id, author.id), NoteFriend(own.id, tag.id)))
        dao.hideFriend(author.id, date)
        val stories = dao.getAllNotes().associateBy { it.note.id }
        assertTrue(stories.getValue(note.id).toNote().owner!!.isHidden)
        assertEquals(tag.id, stories.getValue(own.id).links.single().link.friendID)
        dao.deleteFriendWithNotes(author.id)
        assertEquals(own, dao.getAllNotes().single().note)
        assertEquals(1, scalar("SELECT COUNT(*) FROM noteFriend"))
        assertEquals(1, scalar("SELECT COUNT(*) FROM user"))
        checkIntegrity()
    }

    @Test
    fun updatesCascadeToReferencesButNotToJoinKeys() = runBlocking {
        seed()
        sql.execSQL("UPDATE user SET id = randomblob(16)")
        sql.execSQL("UPDATE friend SET id = randomblob(16) WHERE userID IS NOT NULL")
        val owner = dao.getAllNotes().single().toNote().owner!!
        assertNotEquals(author.id, owner.id)
        assertNotEquals(user.id, owner.user!!.id)
        rejects { sql.execSQL("UPDATE note SET id = randomblob(16)") }
        rejects { sql.execSQL("UPDATE friend SET id = randomblob(16) WHERE userID IS NULL") }
    }

    @Test
    fun matchesSwiftGRDBStorage() = runBlocking {
        // Values written by GRDB 0d8cf958 with the iOS DatabaseManager schema.
        val id = UUID.fromString("01234567-89ab-cdef-8123-456789abcdef")
        sql.execSQL("INSERT INTO note VALUES(x'0123456789abcdef8123456789abcdef',NULL,'GRDB','2024-03-01 00:30:00.123',NULL,NULL)")
        val expected = NoteModelRoom(id, null, "GRDB", date)
        assertEquals(expected, dao.getAllNotes().single().note)
        dao.deleteNote(id)
        dao.saveNote(expected, emptyList())
        sql.query("SELECT hex(id), typeof(date), date FROM note").use {
            assertTrue(it.moveToFirst())
            assertEquals("0123456789ABCDEF8123456789ABCDEF", it.getString(0))
            assertEquals("text", it.getString(1))
            assertEquals("2024-03-01 00:30:00.123", it.getString(2))
        }
        checkIntegrity()
    }

    @Test
    fun missingMigrationDoesNotEraseData() = runBlocking {
        seed()
        sql.version = 2
        db.close()
        db = DatabaseManager.open(context, name)
        assertThrows(IllegalStateException::class.java) { db.openHelper.writableDatabase }
        SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READONLY).use {
            assertEquals(2, it.version)
            assertEquals(1L, it.compileStatement("SELECT COUNT(*) FROM noteFriend").use { s -> s.simpleQueryForLong() })
        }
    }

    @Test fun backupRoundTripAndConflictPolicies() = runBlocking {
        seed()
        dao.saveFriend(author.copy(isHidden = true))
        val added = note.copy(id = UUID.randomUUID())
        dao.saveNote(added, listOf(sent.copy(noteID = added.id, isSent = false)))
        val backup = backups.create()
        assertEquals(BackupDetails(2, 2), backups.details(backup))
        val bytes = ByteArrayOutputStream()
        backups.export(backup) { bytes }
        val imported = backups.importBackup("copy.ourstory") { bytes.toByteArray().inputStream() }
        val contents = backups.read(imported)
        assertEquals(backups.read(backup), contents)
        dao.deleteNote(added.id)
        dao.saveNote(note.copy(text = "Local"), listOf(NoteFriend(note.id, author.id)))
        try {
            dao.restore(contents, null)
            fail("Expected conflict")
        } catch (_: BackupConflicts) {
            assertEquals("Local", dao.getAllNotes().single().note.text)
        }
        dao.restore(contents, BackupConflictPolicy.Skip)
        val skipped = dao.getAllNotes().associateBy { it.note.id }
        assertEquals(author.id, skipped.getValue(note.id).links.single().link.friendID)
        assertFalse(skipped.getValue(added.id).links.single().link.isSent)
        dao.restore(contents, BackupConflictPolicy.Replace)
        val restored = dao.getAllNotes().single { it.note.id == note.id }
        assertEquals(note.text, restored.note.text)
        assertEquals(tag.id, restored.links.single().link.friendID)
        assertTrue(restored.links.single().link.isSent)
        assertTrue(restored.owner!!.friend.isHidden)
        assertEquals(user.id, restored.owner?.user?.id)
        assertEquals(date, restored.owner?.friend?.lastSyncDate)
        val key = "${note.id}_${author.id}".uppercase()
        assertEquals(1, scalar("SELECT COUNT(*) FROM deletedRecord WHERE recordType='CD_NoteFriend' AND recordID='$key'"))
        assertEquals(1, scalar("SELECT COUNT(*) FROM deletedRecord"))
        checkIntegrity()
    }

    @Test fun failedRestoreRollsBackAllTablesAndDeletionJournal() = runBlocking {
        seed()
        val contents = backups.read(backups.create())
        dao.saveUser(user.copy(name = "Local user"))
        dao.saveFriend(author.copy(name = "Local author"))
        dao.saveNote(note.copy(text = "Local"), emptyList())
        sql.execSQL("CREATE TRIGGER reject_tag BEFORE INSERT ON noteFriend BEGIN SELECT RAISE(ABORT, 'rejected'); END")
        rejects { dao.restore(contents, BackupConflictPolicy.Replace) }
        val current = dao.getAllNotes().single()
        assertEquals("Local", current.note.text)
        assertEquals("Local user", current.owner?.user?.name)
        assertEquals("Local author", current.owner?.friend?.name)
        assertTrue(current.links.isEmpty())
        assertEquals(1, scalar("SELECT COUNT(*) FROM deletedRecord"))
    }

    @Test fun automaticBackupIntervalRetentionAndInvalidFile() = runBlocking {
        seed()
        backups.createIfNeeded()
        backups.createIfNeeded()
        val first = backups.list().single()
        assertTrue(first.file.setLastModified(System.currentTimeMillis() - 49L * 3600000))
        backups.createIfNeeded()
        assertEquals(2, backups.list().size)
        repeat(9) { backups.create() }
        val before = backups.list()
        assertEquals(10, before.size)
        assertFalse(first.file.exists())
        val result = runCatching { backups.importBackup("broken.ourstory") { ByteArray(150).inputStream() } }
        assertTrue(result.isFailure)
        assertEquals(before, backups.list())
        assertEquals(note.id, dao.getAllNotes().single().note.id)
        checkIntegrity()
    }
}
