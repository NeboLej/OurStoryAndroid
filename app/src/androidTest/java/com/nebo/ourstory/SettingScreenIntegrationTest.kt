package com.nebo.ourstory

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.nebo.ourstory.App.AppStore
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

    @After fun close() {
        db.close()
        context.deleteDatabase(key)
        context.deleteSharedPreferences(key)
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

    @Test fun notificationsOpenWithDailyReminderOff() {
        start()
        compose.onNodeWithText(ru.notifications).performScrollTo().performClick()
        compose.onNodeWithTag("notificationsEnabled").assertIsOff()
        compose.onNodeWithTag("dailyReminderEnabled").assertIsNotEnabled().assertIsOff()
        compose.onNodeWithTag("reminderTime").assertIsNotEnabled()
        compose.onNodeWithText(ru.memoryReminderEnabled).assertDoesNotExist()
        compose.onNodeWithContentDescription(ru.back).performClick()
        compose.onNodeWithText(ru.edit).assertIsDisplayed()
    }

    @Test fun preferencesChangeImmediatelyAndPersist() {
        start()
        listOf(ru.cloudAndBackups, ru.help).forEach {
            compose.onNodeWithText(it).performScrollTo().assertIsNotEnabled().assertHasNoClickAction()
        }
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
