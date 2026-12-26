package com.nebo.ourstory

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStore
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Repositories.RepositoryFactory
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import com.nebo.ourstory.Repositories.UserDefaultsManager
import com.nebo.ourstory.Resources.Localization.L10n
import com.nebo.ourstory.Services.*
import com.nebo.ourstory.UI.NoteScreen.NoteScreenAction.*
import com.nebo.ourstory.UI.NoteScreen.NoteScreenStore
import com.nebo.ourstory.UI.ScreenBuilder
import com.nebo.ourstory.UI.ScreenType
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class NoteScreenIntegrationTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val key = "editor-${UUID.randomUUID()}"
    private val prefs = context.getSharedPreferences(key, Context.MODE_PRIVATE)
    private val defaults = UserDefaultsManager(prefs)
    private val db = DatabaseManager.open(context, key)
    private val strings = L10n(AppLanguage.Russian.localizedContext(context).resources)
    private val factory = RepositoryFactory(db)
    private val friend = Friend(name = "Лена", color = "00CC00")
    private val day = LocalDate.of(2028, 2, 29)

    private fun start(): AppStore {
        defaults.editUser("Анна", "FF7A00")
        val app = AppStore(factory, defaults) { strings }
        runBlocking {
            app.send(AppAction.AddNewFriend(friend)).join()
            app.send(AppAction.SelectedDate(day)).join()
        }
        compose.setContent {
            ProvideLanguage(AppLanguage.Russian) {
                OurStoryTheme(AppTheme.Dark) { ScreenBuilder(app, ThemeManager(prefs), LocaleManager(prefs)) }
            }
        }
        compose.waitUntil(15000) {
            compose.onAllNodesWithContentDescription(strings.newStory).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(strings.newStory).performClick()
        return app
    }

    @After fun close() {
        db.close()
        context.deleteDatabase(key)
        context.deleteSharedPreferences(key)
    }

    @Test fun createRestoreAndEditWithoutLosingAnotherDraft() {
        val app = start()
        val body = compose.onNodeWithTag("noteText")
        val title = compose.onNodeWithTag("noteTitle")
        val save = compose.onNodeWithTag("saveNote")
        save.assertIsNotEnabled()
        title.performTextReplacement("Встреча")
        body.performTextReplacement("Вчера с Леной")
        compose.waitUntil(3000) {
            compose.onAllNodesWithText(strings.tagFriend(friend.name)).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(strings.tagFriend(friend.name)).performClick()
        compose.waitUntil(4000) { defaults.loadNoteDraft()?.friendIDs == listOf(friend.id) }
        compose.onNodeWithContentDescription(strings.back).assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription(strings.newStory).performClick()
        compose.onNodeWithText(strings.draftRestoredClear).assertExists()
        body.assertTextContains("Вчера с Леной")
        title.assertTextContains("Встреча")
        save.performClick()
        compose.waitUntil(5000) { app.appCoordinator.fullScreenCover == null }
        compose.onNodeWithText(strings.notificationPromptTitle).assertIsDisplayed()
        compose.onNodeWithText(strings.notNow).performClick()
        assertTrue(defaults.isNotificationPromptShown)
        assertFalse(defaults.reminder.active)
        val original = app.currentNotes.single()
        assertEquals(listOf(friend.id), original.friends.map { it.id })
        assertNull(defaults.loadNoteDraft())
        runBlocking { app.send(AppAction.MarkNotesSynced(listOf(original.id), friend.id)).join() }
        val other = UserDefaultsManager.NoteDraft(null, "Другая запись", original.date, emptyList())
        defaults.saveNoteDraft(other)
        compose.onNodeWithTag("note-${original.id}").performClick()
        compose.onNodeWithText(strings.editAction).performClick()
        title.performTextClearance()
        body.performTextReplacement("Обновлённая история")
        save.performClick()
        compose.waitUntil(5000) { app.appCoordinator.fullScreenCover == null }
        compose.onNodeWithText(strings.notificationPromptTitle).assertDoesNotExist()
        val updated = runBlocking { factory.noteRepository.getAllNotes().single { it.id == original.id } }
        assertEquals("Обновлённая история", updated.text)
        assertNull(updated.title)
        assertTrue(updated.syncedFriendIDs.isEmpty())
        assertEquals(original.friends, updated.friends)
        assertEquals(other, defaults.loadNoteDraft())
    }

    @Test fun manualTagAndCalendarPreserveTheSelectedDay() {
        val app = start()
        compose.onNodeWithTag("noteText").performTextReplacement("Встреча")
        compose.onNodeWithText(strings.tagFriendAction).performClick()
        compose.onNodeWithText(friend.name).performClick().assertIsOn()
        compose.onNodeWithText(strings.tagFriendAction).performClick()
        compose.onNodeWithContentDescription(strings.calendar).performClick()
        compose.onNodeWithText(strings.continueAction).performClick()
        compose.onNode(hasText(strings.save) and hasAnyAncestor(isDialog())).performClick()
        compose.onNodeWithTag("saveNote").performClick()
        compose.waitUntil(5000) { app.appCoordinator.fullScreenCover == null }
        val story = app.currentNotes.single()
        assertEquals(day, story.baseDate.date)
        assertEquals(listOf(friend.id), story.friends.map { it.id })
    }

    @Test fun newFriendFromEditorKeepsTextAndCanBeTaggedImmediately() {
        val app = start()
        val body = compose.onNodeWithTag("noteText")
        body.performTextReplacement("Встреча в горах")
        compose.onNodeWithText(strings.tagFriendAction).performClick()
        compose.onNodeWithText(strings.newFriend, substring = true).performClick()
        compose.onNodeWithText(strings.getFriendProfile).assertIsNotEnabled().assertHasNoClickAction()
        compose.onNodeWithText(strings.createFriendProfile).performClick()
        compose.onNodeWithTag("friendName").performTextReplacement("Андрей")
        compose.onNode(hasText(strings.save) and hasAnyAncestor(isDialog())).performClick()
        compose.waitUntil(5000) { !app.appCoordinator.creatingFriend }
        body.assertTextContains("Встреча в горах")
        compose.onNodeWithText(strings.tagFriendAction).performClick()
        compose.onNodeWithText("Андрей").performClick().assertIsOn()
        compose.onNodeWithText(strings.tagFriendAction).performClick()
        compose.onNodeWithTag("saveNote").performClick()
        compose.waitUntil(5000) { app.appCoordinator.fullScreenCover == null }
        assertEquals("Андрей", app.currentNotes.single().friends.single().name)
    }

    @Test fun failedWriteKeepsEditorAndDraftUntilRetry() {
        val app = start()
        db.openHelper.writableDatabase.execSQL("""
            CREATE TRIGGER reject_note BEFORE INSERT ON note
            BEGIN SELECT RAISE(ABORT, 'rejected'); END
        """)
        compose.onNodeWithTag("noteText").performTextReplacement("Текст")
        compose.onNodeWithTag("saveNote").performClick()
        compose.waitUntil(5000) { app.storageError != null }
        assertTrue(app.appCoordinator.fullScreenCover is ScreenType.Editor)
        assertFalse(defaults.isNotificationPromptShown)
        assertTrue(app.currentNotes.isEmpty())
        assertEquals("Текст", defaults.loadNoteDraft()?.text)
        db.openHelper.writableDatabase.execSQL("DROP TRIGGER reject_note")
        compose.onNodeWithTag("saveNote").assertIsEnabled().performClick()
        compose.waitUntil(5000) { app.appCoordinator.fullScreenCover == null }
        assertEquals("Текст", app.currentNotes.single().text)
        assertNull(defaults.loadNoteDraft())
    }

    @Test fun draftLimitsAndClearRespectCombinedEmoji() {
        val app = AppStore(factory, defaults) { strings }
        runBlocking { app.send(AppAction.SelectedDate(day)).join() }
        compose.runOnIdle {
            val store = NoteScreenStore(app, null)
            val emoji = "👨‍👩‍👧‍👦"
            store.send(UpdateTitle("я".repeat(299) + emoji + "!"))
            store.send(UpdateStoryText("а".repeat(4999) + emoji + "!"))
            assertEquals(5000, store.state.count)
            assertTrue(store.state.title.endsWith(emoji))
            assertTrue(store.state.text.endsWith(emoji))
            store.send(Close)
            val restored = NoteScreenStore(app, null)
            assertTrue(restored.state.isShowDraftHint)
            restored.send(ClearDraft)
            assertNull(defaults.loadNoteDraft())
            assertFalse(restored.state.canSave)
        }
    }
}
