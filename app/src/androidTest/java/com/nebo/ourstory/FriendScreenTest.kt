package com.nebo.ourstory

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStore
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Repositories.RepositoryFactory
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import com.nebo.ourstory.Repositories.UserDefaultsManager
import com.nebo.ourstory.Resources.Localization.L10n
import com.nebo.ourstory.Services.*
import com.nebo.ourstory.UI.ScreenBuilder
import com.nebo.ourstory.UI.ScreenType
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class FriendScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val key = "friend-${UUID.randomUUID()}"
    private val prefs = context.getSharedPreferences(key, Context.MODE_PRIVATE)
    private val defaults = UserDefaultsManager(prefs)
    private val db = DatabaseManager.open(context, key)
    private val strings = L10n(AppLanguage.Russian.localizedContext(context).resources)

    @After fun close() {
        db.close()
        context.deleteDatabase(key)
        context.deleteSharedPreferences(key)
    }

    @Test fun createViewStoriesEditAndHide() {
        defaults.editUser("Анна", "FF7A00")
        val app = AppStore(RepositoryFactory(db), defaults) { strings }
        compose.setContent {
            ProvideLanguage(AppLanguage.Russian) {
                OurStoryTheme(AppTheme.Dark) { ScreenBuilder(app, ThemeManager(prefs), LocaleManager(prefs)) }
            }
        }
        compose.waitUntil(15000) { compose.onAllNodesWithText(strings.friends).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(strings.friends).performClick()
        compose.onNodeWithText(strings.addFriendShort).assertExists()
        compose.onNodeWithText(strings.addFriend, substring = true).performClick()
        compose.onNodeWithText(strings.getFriendProfile).assertIsNotEnabled().assertHasNoClickAction()
        compose.onNodeWithText(strings.createFriendProfile).performClick()
        compose.onNodeWithText(strings.save).assertIsNotEnabled()
        compose.onNodeWithTag("friendName").performTextReplacement(" Лена ")
        compose.onNodeWithContentDescription("#FF7A00").performScrollTo().performClick()
        compose.onNodeWithText(strings.save).performClick()
        compose.waitUntil(5000) { !app.appCoordinator.creatingFriend }
        val friend = app.allFriends.single()
        assertEquals("Лена", friend.name)
        assertEquals("FF7A00", friend.color)
        val note = Note(date = Instant.now(), text = "В горах", friends = listOf(friend))
        runBlocking { app.send(AppAction.AddNewNote(note)).join() }
        compose.onNodeWithText("ЛЕНА").performClick()
        compose.onNodeWithText(strings.untoldStories.uppercase()).performClick()
        compose.onNodeWithTag("note-${note.id}").assertIsDisplayed()
        compose.onNodeWithContentDescription(strings.back).performClick()
        compose.onNodeWithText(strings.edit).performClick()
        compose.onNodeWithTag("friendName").performTextReplacement("Елена")
        compose.onNodeWithText(strings.save).performClick()
        compose.waitUntil(5000) { app.allFriends.singleOrNull()?.name == "Елена" }
        assertEquals(friend.id, app.allFriends.single().id)
        assertEquals("Елена", app.allNotes.single { it.id == note.id }.friends.single().name)
        compose.onNodeWithText(strings.edit).performClick()
        compose.onNodeWithText(strings.deleteFriend).performClick()
        compose.onNodeWithText(strings.deleteFriendOnly).performClick()
        compose.waitUntil(5000) { app.appCoordinator.currentScreen == ScreenType.Friends }
        assertTrue(app.allFriends.isEmpty())
        assertTrue(app.allNotes.single { it.id == note.id }.friends.isEmpty())
    }
}
