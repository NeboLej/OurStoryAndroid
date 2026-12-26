package com.nebo.ourstory

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStore
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Repositories.RepositoryFactory
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import com.nebo.ourstory.Repositories.UserDefaultsManager
import com.nebo.ourstory.Resources.Localization.L10n
import com.nebo.ourstory.Services.*
import com.nebo.ourstory.UI.CalendarScreen.*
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
    fun bodySwipeChangesOneDayAcrossWeeksWhileVerticalScrollKeepsTheDay() {
        val app = AppStore(RepositoryFactory(db), UserDefaultsManager(prefs)) { L10n(context.resources) }
        val home = HomeScreenStore(app)
        val sunday = LocalDate.of(2027, 1, 3)
        val note = Note(date = sunday.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant(),
            text = "История\n".repeat(90), friends = emptyList())
        runBlocking {
            app.send(AppAction.AddNewNote(note)).join()
            app.send(AppAction.SelectedDate(sunday)).join()
        }
        compose.setContent {
            ProvideLanguage(locales.currentLanguage) {
                OurStoryTheme(themes.currentTheme) { HomeScreen(home) }
            }
        }
        val body = compose.onNodeWithTag("dayContent")
        val row = compose.onNodeWithTag("note-${note.id}")
        val top = row.getUnclippedBoundsInRoot().top
        body.performTouchInput { swipeUp() }
        org.junit.Assert.assertTrue(row.getUnclippedBoundsInRoot().top < top)
        assertEquals(sunday, app.selectedDate)
        body.performTouchInput { swipe(center.copy(x = width * 0.75f), center.copy(x = width * 0.25f)) }
        compose.onNodeWithTag("day-2027-01-04").assertIsSelected().assertIsDisplayed()
        compose.onNodeWithTag("emptyDay").assertIsDisplayed()
        val area = body.fetchSemanticsNode().boundsInRoot
        val empty = compose.onNodeWithTag("emptyDay").fetchSemanticsNode().boundsInRoot
        assertEquals(area.center.y, empty.center.y, 1f)
        assertEquals(area.center.x, empty.center.x, 1f)
        body.performTouchInput { swipe(center.copy(x = width * 0.25f), center.copy(x = width * 0.75f)) }
        compose.onNodeWithTag("day-2027-01-03").assertIsSelected().assertIsDisplayed()
        row.assertIsDisplayed()
        compose.onNodeWithText("Удалить").assertDoesNotExist()
    }

    @Test
    fun noteMenuAndFriendPickerFollowTheSelectedDay() {
        val strings = L10n(AppLanguage.Russian.localizedContext(context).resources)
        val app = AppStore(RepositoryFactory(db), UserDefaultsManager(prefs)) { strings }
        val home = HomeScreenStore(app)
        val day = LocalDate.of(2028, 3, 1)
        val friend = Friend(name = "Лена", color = "3563FF")
        val note = Note(date = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant(),
            text = "Встреча", friends = listOf(friend))
        runBlocking {
            app.send(AppAction.AddNewFriend(friend)).join()
            app.send(AppAction.AddNewNote(note)).join()
            app.send(AppAction.SelectedDate(day)).join()
        }
        compose.setContent {
            ProvideLanguage(locales.currentLanguage) {
                OurStoryTheme(themes.currentTheme) { HomeScreen(home) }
            }
        }
        val row = compose.onNodeWithTag("note-${note.id}")
        compose.onNodeWithContentDescription(strings.friends).performClick()
        compose.onNodeWithText(friend.name).assertIsDisplayed().performClick()
        row.performClick()
        compose.onNodeWithText(strings.editAction).assertIsEnabled()
        compose.onNodeWithText(strings.tagFriendAction).performClick()
        compose.onNodeWithContentDescription(strings.newStory).assertDoesNotExist()
        compose.onNodeWithText(friend.name).assertIsOn().performClick()
        compose.waitUntil(5000) { app.currentNotes.singleOrNull()?.friends?.isEmpty() == true }
        compose.onNodeWithText(friend.name).assertIsOff()
        compose.onNodeWithContentDescription(strings.close).performClick()
        compose.onNodeWithText(strings.deleteAction).assertIsDisplayed()
        compose.onNodeWithTag("day-${day.plusDays(1)}").performClick()
        compose.onNodeWithTag("emptyDay").assertIsDisplayed()
        compose.onNodeWithTag("day-$day").performClick()
        compose.onNodeWithText(strings.deleteAction).assertDoesNotExist()
        row.performClick()
        compose.onNodeWithText(strings.deleteAction).performClick()
        compose.waitUntil(5000) { app.currentNotes.isEmpty() }
        compose.onNodeWithTag("emptyDay").assertIsDisplayed()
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
                OurStoryTheme(themes.currentTheme) { HomeScreen(home) }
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
                OurStoryTheme(themes.currentTheme) { HomeScreen(home) }
            }
        }
        compose.onNodeWithText("Декабрь 2026").assertIsDisplayed()
        compose.onNodeWithText("Друзья").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("Календарь").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("Поиск").assertIsDisplayed().assertHasClickAction()
        compose.onNodeWithText("Моменты").assertIsDisplayed().assertIsNotEnabled().assertHasNoClickAction()
        compose.onNodeWithContentDescription("НОВАЯ ИСТОРИЯ").assertIsDisplayed().assertHasClickAction()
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
        compose.runOnIdle {
            assertEquals(com.nebo.ourstory.UI.ScreenType.Setting, app.appCoordinator.currentScreen)
            app.appCoordinator.back()
            locales.currentLanguage = AppLanguage.English
        }
        compose.onNodeWithText("February 2024").assertIsDisplayed()
        compose.onNodeWithText("Memories").assertIsDisplayed()
        compose.onNodeWithContentDescription("NEW STORY").assertIsDisplayed()
        compose.onNodeWithTag("day-2024-02-25").assertIsDisplayed()
        compose.onNodeWithTag("day-2024-02-29").assertIsSelected()
    }

    @Test
    fun calendarShowsOnlySelectedDaysNotesAndKeepsHomeDate() {
        val strings = L10n(AppLanguage.Russian.localizedContext(context).resources)
        val app = AppStore(RepositoryFactory(db), UserDefaultsManager(prefs)) { strings }
        val day = LocalDate.of(2024, 2, 14)
        val note = Note(date = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant(),
            text = "Встреча", friends = emptyList())
        runBlocking {
            app.send(AppAction.AddNewNote(note)).join()
            app.send(AppAction.SelectedDate(day.minusDays(1))).join()
        }
        val calendar = CalendarScreenStore(app)
        compose.setContent {
            ProvideLanguage(AppLanguage.Russian) {
                OurStoryTheme(themes.currentTheme) { CalendarScreen(calendar) }
            }
        }
        compose.onNodeWithText(strings.daysAndStories(1, 1)).assertIsDisplayed()
        val empty = compose.onNodeWithTag("calendarDay-2024-02-12")
        empty.performClick().assertIsSelected()
        compose.onNodeWithTag("calendarPanel").assertDoesNotExist()
        val active = compose.onNodeWithTag("calendarDay-$day")
        active.performClick()
        compose.onNodeWithTag("note-${note.id}").assertIsDisplayed()
        compose.onNodeWithContentDescription(strings.close).performClick()
        compose.onNodeWithTag("calendarPanel").assertDoesNotExist()
        active.assertIsNotSelected()
        assertEquals(day.minusDays(1), app.selectedDate)
        compose.onNodeWithTag("calendarMonths").performTouchInput { swipeDown() }
        compose.runOnIdle { assertEquals(7, calendar.state.count) }
    }
}
