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
import com.nebo.ourstory.UI.HomeScreen.HomeScreen
import com.nebo.ourstory.UI.HomeScreen.HomeScreenStore
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class WeekCalendarViewTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val key = "week-${UUID.randomUUID()}"
    private val prefs = context.getSharedPreferences(key, Context.MODE_PRIVATE)
    private val db = DatabaseManager.open(context, key)
    private val locales = LocaleManager(prefs)
    private val themes = ThemeManager(prefs)

    @After
    fun close() {
        db.close()
        context.deleteDatabase(key)
        context.deleteSharedPreferences(key)
    }

    @Test
    fun emptyDayFollowsSelectedDateAndStoredNotes() {
        val strings = L10n(AppLanguage.Russian.localizedContext(context).resources)
        val app = AppStore(RepositoryFactory(db), UserDefaultsManager(prefs)) { strings }
        val home = HomeScreenStore(app)
        val day = LocalDate.of(2040, 12, 3)
        val note = Note(date = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant(),
            text = "История", friends = emptyList())
        runBlocking { app.send(AppAction.SelectedDate(day)).join() }
        compose.setContent {
            ProvideLanguage(locales.currentLanguage) {
                OurStoryTheme(themes.currentTheme) { HomeScreen(home, themes, locales) }
            }
        }
        compose.onNodeWithText("03").assertIsDisplayed()
        compose.onNodeWithText("декабря").assertIsDisplayed()
        val caption = strings.futureDayTexts.single {
            compose.onAllNodesWithText(it).fetchSemanticsNodes().isNotEmpty()
        }
        runBlocking { app.send(AppAction.AddNewNote(note)).join() }
        compose.onNodeWithTag("emptyDay").assertDoesNotExist()
        runBlocking { app.send(AppAction.SelectedDate(day.plusDays(1))).join() }
        compose.onNodeWithText("04").assertIsDisplayed()
        runBlocking {
            app.send(AppAction.SelectedDate(day)).join()
            app.send(AppAction.DeleteNote(note)).join()
        }
        compose.onNodeWithText(caption).assertIsDisplayed()
        compose.runOnIdle { locales.currentLanguage = AppLanguage.English }
        compose.onNodeWithText("December").assertIsDisplayed()
        compose.onNodeWithText(caption).assertDoesNotExist()
    }

    @Test
    fun browsingWeeksDoesNotSelectADayAndExternalSelectionScrollsIntoView() {
        val app = AppStore(RepositoryFactory(db), UserDefaultsManager(prefs)) { L10n(context.resources) }
        val home = HomeScreenStore(app)
        val initial = LocalDate.of(2027, 1, 1)
        runBlocking { app.send(AppAction.SelectedDate(initial)).join() }
        compose.setContent {
            ProvideLanguage(locales.currentLanguage) {
                OurStoryTheme(themes.currentTheme) { HomeScreen(home, themes, locales) }
            }
        }
        compose.onNodeWithText("Декабрь 2026").assertIsDisplayed()
        listOf("Друзья", "Календарь", "Моменты", "Поиск").forEach {
            compose.onNodeWithText(it).assertIsDisplayed().assertIsNotEnabled().assertHasNoClickAction()
        }
        compose.onNodeWithContentDescription("НОВАЯ ИСТОРИЯ").assertIsDisplayed().assertHasNoClickAction()
        compose.onNodeWithTag("day-2027-01-01").assertIsSelected()
        val pager = compose.onNodeWithTag("weekPager")
        pager.performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithText("Январь 2027").assertIsDisplayed()
        assertEquals(initial, app.selectedDate)
        compose.onNodeWithTag("day-2027-01-05").performClick().assertIsSelected()
        assertEquals(LocalDate.of(2027, 1, 5), app.selectedDate)
        pager.performTouchInput { swipeRight() }
        compose.waitForIdle()
        compose.onNodeWithText("Декабрь 2026").assertIsDisplayed()
        runBlocking { app.send(AppAction.SelectedDate(LocalDate.of(2024, 2, 29))).join() }
        compose.onNodeWithTag("day-2024-02-29").assertIsSelected().assertIsDisplayed()
        compose.onNodeWithContentDescription("Настройки").performClick()
        compose.onNodeWithText("English").performScrollTo().performClick()
        compose.onNodeWithText("February 2024").assertIsDisplayed()
        compose.onNodeWithText("Memories").assertIsDisplayed()
        compose.onNodeWithContentDescription("NEW STORY").assertIsDisplayed()
        compose.onNodeWithTag("day-2024-02-25").assertIsDisplayed()
        compose.onNodeWithTag("day-2024-02-29").assertIsSelected()
    }
}
