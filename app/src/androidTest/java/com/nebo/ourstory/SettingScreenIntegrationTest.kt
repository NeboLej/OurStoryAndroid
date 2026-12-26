package com.nebo.ourstory

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.nebo.ourstory.App.AppStore
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.UI.SettingScreen.CloudBackupScreen
import com.nebo.ourstory.UI.SettingScreen.CloudBackupScreenStore
import java.time.Instant
import kotlinx.coroutines.runBlocking
import com.nebo.ourstory.Repositories.RepositoryFactory
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import com.nebo.ourstory.Repositories.UserDefaultsManager
import com.nebo.ourstory.Resources.Localization.L10n
import com.nebo.ourstory.Services.*
import com.nebo.ourstory.UI.CalendarScreen.CalendarScreenStore
import com.nebo.ourstory.UI.ScreenBuilder
import java.util.UUID
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingScreenIntegrationTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val key = "settings-${UUID.randomUUID()}"
    private val prefs = context.getSharedPreferences(key, Context.MODE_PRIVATE)
    private val db = DatabaseManager.open(context, key)
    private val defaults = UserDefaultsManager(prefs)
    private val themes = ThemeManager(prefs)
    private val locales = LocaleManager(prefs)
    private val ru = L10n(AppLanguage.Russian.localizedContext(context).resources)

    private fun start(): AppStore {
        defaults.editUser("Анна", "FF7A00")
        val app = AppStore(RepositoryFactory(db), defaults) { L10n(locales.currentLanguage.localizedContext(context).resources) }
        compose.setContent {
            ProvideLanguage(locales.currentLanguage) {
                OurStoryTheme(themes.currentTheme) { ScreenBuilder(app, themes, locales) }
            }
        }
        compose.waitUntil(15000) {
            compose.onAllNodesWithContentDescription(ru.settings).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription(ru.settings).performClick()
        return app
    }

    @Test fun memoriesGameOpensStoryDayAndReturnsToList() {
        val app = start()
        val day = java.time.LocalDate.now().minusMonths(1)
        val note = Note(date = day.atTime(12, 0).atZone(java.time.ZoneId.systemDefault()).toInstant(),
            text = "Зимний вечер", friends = emptyList())
        runBlocking { app.send(AppAction.AddNewNote(note)).join() }
        compose.onNodeWithContentDescription(ru.back).performClick()
        compose.onNodeWithText(ru.memories).performClick()
        compose.waitUntil(10000) { compose.onAllNodesWithText(ru.memoriesOpenStory).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(ru.memoriesOpenStory).performClick()
        compose.onNodeWithText(ru.memoriesRecallDay).performClick()
        compose.onNodeWithTag("note-${note.id}").assertExists()
        compose.onNodeWithContentDescription(ru.back).performClick()
        compose.onNodeWithText(ru.memoriesTodayHeading).assertExists()
        compose.onNodeWithContentDescription(ru.memoriesGame).performClick()
        compose.onNodeWithText(ru.memoriesOpenStory).performClick()
        compose.onNodeWithText(ru.memoriesNext).performClick()
        compose.onNodeWithText(ru.memoriesTodayHeading).assertExists()
    }

    @Test fun bundledDictionariesTranslateBothLanguages() {
        val translator = com.nebo.ourstory.Services.EmojiTranslator.EmojiTranslator(context.assets)
        assertEquals("🐈 🐕!\n🐈 🐕", translator.translate("Кот собака!\ncat dog"))
    }

    @After fun close() {
        db.close()
        context.deleteDatabase(key)
        context.deleteSharedPreferences(key)
        context.cacheDir.resolve(key).deleteRecursively()
    }

    @Test fun cancelDiscardsDraftAndSaveKeepsIdentityAndStories() {
        val app = start()
        val user = app.user
        val ids = app.allNotes.map { it.id }
        val calendar = CalendarScreenStore(app)
        val name = compose.onNodeWithTag("profileName")
        compose.onNodeWithText(ru.edit).performClick()
        name.performTextReplacement("   ")
        compose.onNodeWithText(ru.save).assertIsNotEnabled()
        compose.onNodeWithContentDescription("#3563FF").performScrollTo().performClick()
        compose.onNodeWithText(ru.cancel).performClick()
        assertEquals(user, defaults.getCurrentUser())
        compose.onNodeWithText(ru.edit).performClick()
        name.assertTextEquals(user.name).performTextReplacement("  Лена  ")
        compose.onNodeWithContentDescription("#FF7A00").assertIsSelected()
        compose.onNodeWithContentDescription("#3563FF").performScrollTo().performClick()
        compose.onNodeWithText(ru.save).performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithText("ЛЕНА").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(user.copy(name = "Лена", color = "3563FF"), UserDefaultsManager(prefs).getCurrentUser())
        assertEquals("3563FF", calendar.profileColor)
        assertEquals(ids, app.allNotes.map { it.id })
    }

    @Test fun cancelKeepsLocalChangesAndReplaceRefreshesTheApp() {
        val profile = defaults.editUser("Анна", "FF7A00")
        val app = AppStore(RepositoryFactory(db), defaults) { ru }
        val note = Note(date = Instant.now(), text = "В копии", friends = emptyList())
        val service = app.backups(context.cacheDir.resolve(key))
        val backup = runBlocking {
            app.send(AppAction.AddNewNote(note)).join()
            val snapshot = service.create()
            app.send(AppAction.EditNote(note.copy(text = "На устройстве"))).join()
            snapshot
        }
        val store = CloudBackupScreenStore(app, service, context.contentResolver)
        compose.setContent {
            ProvideLanguage(AppLanguage.Russian) {
                OurStoryTheme(AppTheme.Dark) { CloudBackupScreen(store) }
            }
        }
        fun ready() = compose.waitUntil(5000) { !store.state.busy }
        fun text(id: UUID) = app.allNotes.single { it.id == id }.text
        ready()
        compose.onNodeWithTag("backup-${backup.file.name}").performScrollTo().performClick()
        ready()
        val restore = compose.onNodeWithText(ru.backupRestore)
        restore.performScrollTo().performClick()
        ready()
        compose.onNodeWithText(ru.cancel).performClick()
        assertEquals("На устройстве", text(note.id))
        restore.performScrollTo().performClick()
        ready()
        compose.onNodeWithText(ru.restoreReplace).performClick()
        ready()
        compose.onNodeWithText(ru.restoreComplete).assertIsDisplayed()
        assertEquals(note.text, text(note.id))
        assertEquals(profile, app.user)
        assertEquals(profile, defaults.getCurrentUser())
    }

    @Test fun notificationsOpenWithDailyReminderOff() {
        start()
        compose.onNodeWithText(ru.notifications).performScrollTo().performClick()
        compose.onNodeWithTag("notificationsEnabled").assertIsOff()
        compose.onNodeWithTag("dailyReminderEnabled").assertIsNotEnabled().assertIsOff()
        compose.onNodeWithTag("reminderTime").assertIsNotEnabled()
        compose.onNodeWithTag("memoryReminderEnabled").assertIsNotEnabled().assertIsOn()
        compose.onNodeWithContentDescription(ru.back).performClick()
        compose.onNodeWithText(ru.edit).assertIsDisplayed()
    }

    @Test fun bothGuidesIncludeAllStepsAndReturnToTheList() {
        start()
        compose.onNodeWithText(ru.help).performScrollTo().performClick()
        fun guide(title: String, first: String, second: String, third: String) {
            compose.onNodeWithText(title).performScrollTo().performClick()
            compose.onNodeWithTag("help-$first").assertIsDisplayed()
            compose.onNodeWithText(ru.helpNext).performClick()
            compose.onNodeWithTag("help-$second").assertIsDisplayed()
            compose.onNodeWithText(ru.helpNext).performClick()
            compose.onNodeWithTag("help-$third").assertIsDisplayed()
            compose.onNodeWithText(ru.helpDone).performClick()
            compose.onNodeWithText(title).assertHasClickAction()
        }
        guide(ru.helpAddFriendTitle, "storytellers", "add_remote", "add_nearby")
        guide(ru.helpExchangeTitle, "approach", "press", "exchange")
        compose.onNodeWithContentDescription(ru.back).performClick()
        compose.onNodeWithText(ru.edit).assertIsDisplayed()
    }

    @Test fun preferencesChangeImmediatelyAndPersist() {
        start()
        compose.onNodeWithText(ru.help).performScrollTo().assertHasClickAction()
        compose.onNodeWithText(ru.backupsTitle).performScrollTo().assertHasClickAction()
        compose.onNodeWithText(ru.languageLabel).performScrollTo().performClick()
        compose.onNodeWithText("English").performScrollTo().performClick()
        val en = L10n(AppLanguage.English.localizedContext(context).resources)
        compose.onNodeWithText(en.theme).performScrollTo().performClick()
        compose.onNodeWithText(en.themeLight).performScrollTo().performClick()
        compose.onNodeWithText("Español").performScrollTo().performClick()
        val es = L10n(AppLanguage.Spanish.localizedContext(context).resources)
        compose.onNodeWithText(es.settings).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(es.back).performClick()
        compose.onNodeWithContentDescription(es.settings).assertIsDisplayed()
        assertEquals(AppLanguage.Spanish, LocaleManager(prefs).currentLanguage)
        assertEquals(AppTheme.Light, ThemeManager(prefs).currentTheme)
    }
}
