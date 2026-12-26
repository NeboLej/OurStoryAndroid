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
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test

class SearchScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val key = "search-${UUID.randomUUID()}"
    private val prefs = context.getSharedPreferences(key, Context.MODE_PRIVATE)
    private val db = DatabaseManager.open(context, key)
    private val strings = L10n(AppLanguage.Russian.localizedContext(context).resources)

    @After fun close() {
        db.close()
        context.deleteDatabase(key)
        context.deleteSharedPreferences(key)
    }

    @Test fun latestQueryWinsAndEditingReevaluatesTheCurrentQuery() {
        val defaults = UserDefaultsManager(prefs)
        defaults.editUser("Анна", "FF7A00")
        val app = AppStore(RepositoryFactory(db), defaults) { strings }
        val story = Note(date = Instant.EPOCH, text = "Вечер на маяке", friends = emptyList())
        runBlocking { app.send(AppAction.AddNewNote(story)).join() }
        val themes = ThemeManager(prefs)
        val locales = LocaleManager(prefs)
        compose.setContent {
            ProvideLanguage(locales.currentLanguage) {
                OurStoryTheme(themes.currentTheme) { ScreenBuilder(app, themes, locales) }
            }
        }
        compose.waitUntil(15000) { compose.onAllNodesWithText(strings.search).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(strings.search).performClick()
        val field = compose.onNodeWithTag("searchInput")
        field.assertIsFocused().performTextReplacement("ма")
        compose.onNodeWithTag("search-idle").assertExists()
        field.performTextReplacement("абракадабра")
        field.performTextReplacement("маяк")
        val tag = "note-${story.id}"
        compose.waitUntil(5000) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        field.performImeAction()
        compose.onNodeWithTag(tag).performClick()
        compose.onNodeWithText(strings.editAction).performClick()
        compose.onNodeWithTag("noteText").performTextReplacement("Лесная тропа")
        compose.onNodeWithTag("saveNote").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithTag("search-not_found").fetchSemanticsNodes().isNotEmpty() }
        field.assertTextContains("маяк")
        compose.onNodeWithTag(tag).assertDoesNotExist()
        compose.onNodeWithContentDescription(strings.clearSearch).performClick()
        compose.onNodeWithTag("search-idle").assertExists()
        compose.onNodeWithContentDescription(strings.close).performClick()
        compose.onNodeWithText(strings.search).assertHasClickAction()
    }
}
