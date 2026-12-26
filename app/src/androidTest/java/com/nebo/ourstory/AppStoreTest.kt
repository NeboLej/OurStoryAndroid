package com.nebo.ourstory

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.test.platform.app.InstrumentationRegistry
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStore
import com.nebo.ourstory.Models.DailyReminder
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.Models.User
import com.nebo.ourstory.Repositories.RepositoryFactory
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import com.nebo.ourstory.Repositories.SupportEvent
import com.nebo.ourstory.Repositories.UserDefaultsManager
import com.nebo.ourstory.Resources.Localization.L10n
import com.nebo.ourstory.Services.AppLanguage
import com.nebo.ourstory.UI.ScreenType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Test

class AppStoreTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "repository-test-${UUID.randomUUID()}"
    private val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
    private val defaults = UserDefaultsManager(prefs)
    private var db = DatabaseManager.open(context, name)
    private val factory get() = RepositoryFactory(db)
    private val date = Instant.parse("2024-03-01T10:00:00.123Z")
    private val user = User(name = "Anna", color = "3563FF")
    private val friend = Friend(name = "Аня", color = "FF7A00", user = user)
    private val note = Note(date = date, text = "Встреча", friends = listOf(friend))

    @After
    fun close() {
        db.close()
        context.deleteDatabase(name)
        context.deleteSharedPreferences(name)
    }

    private fun store() = AppStore(factory, UserDefaultsManager(prefs)) {
        L10n(AppLanguage.Russian.localizedContext(context).resources)
    }

    @Test
    fun startsOnHome() = runBlocking {
        val store = store()
        store.send(AppAction.LoadData).join()
        assertTrue(store.isLoaded)
        assertTrue(store.allNotes.isEmpty())
        assertEquals(ScreenType.Home, store.appCoordinator.currentScreen)
    }

    @Test
    fun rapidTagChangesUseLatestLinksAndResetSentStatus() = runBlocking {
        val store = store()
        val second = Friend(name = "Leo", color = "3563FF")
        val third = Friend(name = "Sam", color = "FF7A00")
        listOf(friend, second, third).forEach { store.send(AppAction.AddNewFriend(it)).join() }
        store.send(AppAction.AddNewNote(note)).join()
        store.send(AppAction.MarkNotesSynced(listOf(note.id), friend.id)).join()
        assertTrue(store.allNotes.single().isSynced(friend))
        store.send(AppAction.ToggleNoteFriend(note.id, second.id))
        store.send(AppAction.ToggleNoteFriend(note.id, third.id)).join()
        val stored = factory.noteRepository.getAllNotes().single()
        assertEquals(setOf(friend.id, second.id, third.id), stored.friends.map { it.id }.toSet())
        assertTrue(stored.syncedFriendIDs.isEmpty())
        store.send(AppAction.ToggleNoteFriend(note.id, second.id)).join()
        assertEquals(setOf(friend.id, third.id), store.allNotes.single().friends.map { it.id }.toSet())
        val received = Note(date = date, text = "От друга", owner = friend, friends = emptyList())
        store.send(AppAction.AddNewNote(received)).join()
        store.send(AppAction.ToggleNoteFriend(received.id, second.id)).join()
        assertTrue(store.allNotes.single { it.id == received.id }.friends.isEmpty())
        assertNull(store.storageError)
    }

    @Test
    fun selectingDateUpdatesStore() = runBlocking {
        val store = store()
        store.send(AppAction.AddNewFriend(friend))
        store.send(AppAction.AddNewNote(note)).join()
        store.send(AppAction.SelectedDate(note.baseDate.date)).join()
        assertEquals(note.baseDate.date, store.selectedDate)
        assertEquals(listOf(note), store.currentNotes)
        assertEquals(listOf(note), store.notes(NoteFilter.ByFriend(friend.id)))
        store.send(AppAction.SelectedDate(LocalDate.of(2020, 1, 1))).join()
        assertTrue(store.currentNotes.isEmpty())
    }

    @Test
    fun profileAndStoriesSurviveRestartWithoutDuplicateWelcome() = runBlocking {
        val first = store()
        val id = first.user.id
        first.send(AppAction.EditProfile("Никита", "FF7A00")).join()
        assertNull(first.storageError)
        assertTrue(first.allFriends.isEmpty())
        val welcome = first.allNotes.single()
        assertEquals(Friend.ourStory, welcome.owner)
        assertTrue(welcome.text.contains("Никита"))
        first.send(AppAction.AddNewFriend(friend)).join()
        first.send(AppAction.AddNewNote(note)).join()
        first.send(AppAction.MarkNotesSynced(listOf(note.id), friend.id)).join()
        db.close()
        db = DatabaseManager.open(context, name)
        val second = store()
        second.send(AppAction.EditProfile("Ник", "A8E600")).join()
        assertNull(second.storageError)
        assertEquals(User(id, "Ник", "A8E600"), second.user)
        assertEquals(listOf(user), factory.userRepository.getAllUsers())
        assertEquals(listOf(friend), second.allFriends)
        assertEquals(2, second.allNotes.size)
        assertEquals(welcome, second.allNotes.single { it.owner != null })
        assertTrue(second.allNotes.single { it.id == note.id }.isSynced(friend))
        second.send(AppAction.DeleteNote(welcome)).join()
        second.send(AppAction.LoadData).join()
        assertEquals(note.id, second.allNotes.single().id)
    }

    @Test
    fun queriesDistinguishOwnerTagsAndUnsentAndRespectDuplicateInsert() = runBlocking {
        val repo = factory.noteRepository
        factory.friendRepository.addNewFriend(friend)
        factory.userRepository.addNewUser(user.copy(name = "Duplicate"))
        val received = Note(date = date, text = "Ответ", friends = emptyList(), owner = friend)
        val both = Note(date = date, text = "Общая", friends = listOf(friend), owner = friend)
        listOf(note, received, both).forEach { repo.addNote(it) }
        val batch = List(1000) { UUID.randomUUID() } + note.id
        repo.updateSentStatus(batch, friend.id, true)
        repo.addNote(note.copy(text = "Дубликат"))
        assertEquals(setOf(note.id, both.id), repo.getNotes(friend.id).map { it.id }.toSet())
        assertEquals(3, repo.getTotalNotes(friend.id).size)
        assertEquals(listOf(both), repo.getUnsentNotes(friend.id))
        assertEquals(note.text, repo.getAllNotes().single { it.id == note.id }.text)
        repo.updateNote(note.copy(text = "Изменено"))
        assertEquals(2, repo.getUnsentNotes(friend.id).size)
        repo.updateSentStatus(listOf(note.id), friend.id, true)
        repo.resetSentStatus(note.id)
        assertEquals(2, repo.getUnsentNotes(friend.id).size)
        repo.deleteNotesOwnedByFriend(friend.id)
        repo.removeNoteFriendLinks(friend.id)
        assertTrue(repo.getAllNotes().single().friends.isEmpty())
        assertTrue(repo.getTotalNotes(friend.id).isEmpty())
    }

    @Test
    fun failedFriendWriteRollsBackUserAndFailedDeletePreservesState() = runBlocking {
        val store = store()
        db.openHelper.writableDatabase.execSQL("""
            CREATE TRIGGER reject_friend BEFORE INSERT ON friend
            BEGIN SELECT RAISE(ABORT, 'rejected'); END
        """)
        store.send(AppAction.AddNewFriend(friend)).join()
        assertTrue(store.storageError is SQLiteConstraintException)
        assertTrue(factory.userRepository.getAllUsers().isEmpty())
        db.openHelper.writableDatabase.execSQL("DROP TRIGGER reject_friend")
        store.send(AppAction.AddNewFriend(friend)).join()
        val owned = Note(date = date, text = "Ответ", friends = emptyList(), owner = friend)
        store.send(AppAction.AddNewNote(owned)).join()
        store.send(AppAction.DeleteFriend(friend)).join()
        assertTrue(store.storageError is SQLiteConstraintException)
        assertEquals(listOf(friend), store.allFriends)
        assertEquals(owned, store.allNotes.single())
        store.send(AppAction.HideFriend(friend)).join()
        assertNull(store.storageError)
        assertTrue(store.allFriends.isEmpty())
        assertTrue(store.allNotes.single().owner!!.isHidden)
        store.send(AppAction.DeleteFriendWithNotes(friend)).join()
        assertTrue(store.allNotes.isEmpty())
        assertFalse(factory.friendRepository.friendExists(friend.id))
    }

    @Test
    fun tracksRemovedLinksAndClearsDeletionOnRecreation() = runBlocking {
        val repo = factory.noteRepository
        factory.friendRepository.addNewFriend(friend)
        repo.addNote(note)
        repo.updateNote(note.copy(friends = emptyList()))
        fun deletions() = db.openHelper.readableDatabase.query("SELECT recordID FROM deletedRecord").use {
            buildSet { while (it.moveToNext()) add(it.getString(0)) }
        }
        val key = "${note.id}_${friend.id}".uppercase()
        assertEquals(setOf(key), deletions())
        repo.saveOrUpdateNote(note)
        assertTrue(deletions().isEmpty())
        repo.deleteNote(note.id)
        assertEquals(setOf(key, note.id.toString().uppercase()), deletions())
        repo.saveOrUpdateNote(note)
        assertTrue(deletions().isEmpty())
    }

    @Test
    fun editedAndHiddenFriendKeepsAuthorshipAndOtherDeliveryStatusesAfterRestart() = runBlocking {
        val app = store()
        val second = Friend(name = "Лена", color = "3063FF")
        val own = note.copy(friends = listOf(friend, second))
        val received = Note(date = date, text = "Ответ", friends = emptyList(), owner = friend)
        listOf(friend, second).forEach { app.send(AppAction.AddNewFriend(it)).join() }
        listOf(own, received).forEach { app.send(AppAction.AddNewNote(it)).join() }
        listOf(friend, second).forEach { app.send(AppAction.MarkNotesSynced(listOf(own.id), it.id)).join() }
        val renamed = friend.copy(name = "Анна", color = "C9EE80")
        app.send(AppAction.EditFriend(renamed)).join()
        assertNull(app.storageError)
        assertEquals(renamed, app.allNotes.single { it.id == received.id }.owner)
        val edited = app.allNotes.single { it.id == own.id }
        assertEquals(renamed, edited.friends.single { it.id == friend.id })
        assertTrue(edited.isSyncedWithAllFriends)
        app.send(AppAction.HideFriend(renamed)).join()
        assertNull(app.storageError)
        db.close()
        db = DatabaseManager.open(context, name)
        val again = store()
        again.send(AppAction.LoadData).join()
        assertEquals(listOf(second), again.allFriends)
        assertEquals(renamed.copy(isHidden = true), again.allNotes.single { it.id == received.id }.owner)
        val kept = again.allNotes.single { it.id == own.id }
        assertEquals(listOf(second), kept.friends)
        assertEquals(setOf(second.id), kept.syncedFriendIDs)
        assertEquals(user, factory.userRepository.getAllUsers().single())
    }

    @Test
    fun deleteWithStoriesPreservesGroupStoriesAndOtherFriendsDeliveryStatus() = runBlocking {
        val app = store()
        val second = Friend(name = "Лена", color = "3063FF")
        val group = Note(date = date, text = "Вместе", friends = listOf(friend, second))
        val received = Note(date = date, text = "Ответ", friends = listOf(second), owner = friend)
        val other = Note(date = date, text = "Другая", friends = listOf(friend), owner = second)
        val kept = Note(date = date, text = "Отдельно", friends = listOf(second))
        listOf(friend, second).forEach { app.send(AppAction.AddNewFriend(it)).join() }
        listOf(note, group, received, other, kept).forEach { app.send(AppAction.AddNewNote(it)).join() }
        app.send(AppAction.MarkNotesSynced(listOf(group.id, kept.id), second.id)).join()
        val shared = app.notes(NoteFilter.ByFriend(friend.id))
        assertEquals(setOf(note.id, group.id, received.id, other.id), shared.map { it.id }.toSet())
        app.send(AppAction.DeleteFriendWithNotes(friend)).join()
        assertNull(app.storageError)
        assertFalse(factory.friendRepository.friendExists(friend.id))
        assertEquals(listOf(second), app.allFriends)
        val remaining = factory.noteRepository.getAllNotes().associateBy { it.id }
        assertEquals(setOf(group.id, kept.id), remaining.keys)
        assertEquals(group.copy(friends = listOf(second)).markedSynced(second.id), remaining[group.id])
        assertEquals(kept.markedSynced(second.id), remaining[kept.id])
        assertEquals(remaining, app.allNotes.associateBy { it.id })
        db.openHelper.readableDatabase.query("SELECT recordID FROM deletedRecord WHERE recordType = 'CD_NoteFriend'").use {
            val removed = buildSet { while (it.moveToNext()) add(it.getString(0)) }
            assertTrue("${group.id}_${friend.id}".uppercase() in removed)
            assertFalse("${group.id}_${second.id}".uppercase() in removed)
        }
        db.openHelper.readableDatabase.query("SELECT recordID FROM deletedRecord WHERE recordType = 'CD_Note'").use {
            val deleted = buildSet { while (it.moveToNext()) add(UUID.fromString(it.getString(0))) }
            assertEquals(setOf(note.id, received.id, other.id), deleted)
        }
        db.openHelper.readableDatabase.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
    }

    @Test
    fun sharedStoryKeepsItsAuthorEvenWhenTheAuthorIsAlsoTagged() = runBlocking {
        val app = store()
        val second = Friend(name = "Лена", color = "3063FF")
        val group = Note(date = date, text = "Общая", friends = listOf(friend, second), owner = friend)
        listOf(friend, second).forEach { app.send(AppAction.AddNewFriend(it)).join() }
        app.send(AppAction.AddNewNote(group)).join()
        app.send(AppAction.DeleteFriendWithNotes(friend)).join()
        assertNull(app.storageError)
        assertEquals(listOf(second), app.allFriends)
        val remaining = factory.noteRepository.getAllNotes().single()
        assertEquals(group.id, remaining.id)
        assertEquals(friend.copy(isHidden = true), remaining.owner)
        assertEquals(listOf(second), remaining.friends)
    }

    @Test
    fun failedCombinedDeleteRestoresStoriesTagsAndDeletionLog() = runBlocking {
        val friends = factory.friendRepository
        val notes = factory.noteRepository
        friends.addNewFriend(friend)
        val owned = Note(date = date, text = "Ответ", friends = listOf(friend), owner = friend)
        notes.addNote(owned)
        notes.updateSentStatus(listOf(owned.id), friend.id, true)
        val renamed = friend.copy(name = "Анна")
        friends.editFriend(renamed)
        val before = notes.getAllNotes().single()
        assertEquals(renamed, before.owner)
        assertEquals(renamed, before.friends.single())
        assertTrue(before.isSyncedWithAllFriends)
        notes.addNote(note)
        val original = notes.getAllNotes().associateBy { it.id }

        db.openHelper.writableDatabase.execSQL("""
            CREATE TRIGGER reject_delete BEFORE DELETE ON friend
            BEGIN SELECT RAISE(ABORT, 'rejected'); END
        """)
        try {
            friends.deleteFriendWithNotes(renamed)
            fail("Expected friend deletion to fail")
        } catch (_: SQLiteConstraintException) {
            assertEquals(original, notes.getAllNotes().associateBy { it.id })
            assertEquals(renamed, friends.getAllFriends().single())
            db.openHelper.readableDatabase.query("SELECT * FROM deletedRecord").use {
                assertFalse(it.moveToFirst())
            }
        }
    }

    @Test
    fun reminderSettingsSurviveReopeningAndDisablingKeepsTime() {
        assertEquals(DailyReminder(), defaults.reminder)
        val active = DailyReminder(true, true, LocalTime.of(0, 15))
        defaults.reminder = active
        defaults.isNotificationPromptShown = true
        defaults.notificationPermissionRequested = true
        defaults.lastReminderDay = LocalDate.of(2028, 2, 29)
        defaults.scheduledReminder = 123456L
        val reopened = UserDefaultsManager(prefs)
        assertEquals(active, reopened.reminder)
        assertTrue(reopened.isNotificationPromptShown)
        assertTrue(reopened.notificationPermissionRequested)
        assertEquals(LocalDate.of(2028, 2, 29), reopened.lastReminderDay)
        assertEquals(123456L, reopened.scheduledReminder)
        reopened.reminder = active.copy(notificationsEnabled = false, dailyEnabled = false)
        assertFalse(defaults.reminder.active)
        assertEquals(active.time, defaults.reminder.time)
    }

    @Test
    fun preferencesPreserveDraftOrderMidnightAndFlags() {
        val draft = UserDefaultsManager.NoteDraft(null, "Текст\n✨", date, listOf(friend.id, user.id))
        defaults.saveNoteDraft(draft)
        defaults.setShowSupportEvent(SupportEvent.AddFriend)
        assertEquals(21, defaults.dailyReminderHour)
        defaults.dailyReminderHour = 0
        defaults.memoriesLastViewedDate = date
        val reopened = UserDefaultsManager(prefs)
        assertEquals(draft, reopened.loadNoteDraft())
        assertTrue(reopened.isShowSupportEvent(SupportEvent.AddFriend))
        assertEquals(0, reopened.dailyReminderHour)
        assertEquals(date, reopened.memoriesLastViewedDate)
        assertTrue(reopened.isMemoryReminderEnabled)
        reopened.clearNoteDraft()
        assertNull(defaults.loadNoteDraft())
    }
}
