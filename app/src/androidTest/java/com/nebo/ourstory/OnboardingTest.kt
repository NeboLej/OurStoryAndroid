package com.nebo.ourstory

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.SavedStateHandle
import androidx.test.platform.app.InstrumentationRegistry
import com.airbnb.lottie.LottieCompositionFactory
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStore
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Repositories.RepositoryFactory
import com.nebo.ourstory.Repositories.Room.Base.DatabaseManager
import com.nebo.ourstory.Repositories.UserDefaultsManager
import com.nebo.ourstory.Resources.Localization.L10n
import com.nebo.ourstory.Services.*
import com.nebo.ourstory.UI.OnboardingScreen.*
import com.nebo.ourstory.UI.ScreenBuilder
import com.nebo.ourstory.UI.ScreenType
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class OnboardingTest {
    @get:Rule val compose = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val key = "start-${UUID.randomUUID()}"
    private val database = DatabaseManager.open(context, key)
    private val prefs = context.getSharedPreferences(key, Context.MODE_PRIVATE)
    private val defaults = UserDefaultsManager(prefs)
    private fun appStore() = AppStore(RepositoryFactory(database), defaults) {
        L10n(AppLanguage.Russian.localizedContext(context).resources)
    }

    @After
    fun close() {
        database.close()
        context.deleteDatabase(key)
        context.deleteSharedPreferences(key)
    }

    @Test
    fun bothOriginalAnimationsDecode() {
        for (resource in listOf(R.raw.our_story_launch, R.raw.our_story_launch_v2)) {
            val composition = checkNotNull(LottieCompositionFactory.fromRawResSync(context, resource).value)
            assertTrue(composition.layers.isNotEmpty())
            assertTrue(composition.duration in 2400f..2800f)
        }
    }

    @Test
    fun firstLaunchSavesOnlyOnceAndReturningUserSkipsOnboarding() {
        val store = appStore()
        compose.setContent {
            ProvideLanguage(AppLanguage.Russian) {
                OurStoryTheme(AppTheme.Dark) { ScreenBuilder(store, ThemeManager(prefs), LocaleManager(prefs)) }
            }
        }
        compose.waitUntil(15_000) {
            compose.onAllNodesWithTag("profileName").fetchSemanticsNodes().isNotEmpty()
        }
        val name = compose.onNodeWithTag("profileName")
        val save = compose.onNodeWithText("ПРОДОЛЖИТЬ")
        save.assertIsNotEnabled()
        name.performTextReplacement("    ")
        save.assertIsNotEnabled()
        name.performTextReplacement("  Лена  ")
        name.performImeAction()
        compose.onNodeWithContentDescription("#FF7A00").performClick().assertIsSelected()
        compose.onNodeWithContentDescription("Другой цвет").performClick()
        compose.onNodeWithTag("hue").performTouchInput { click(center) }
        compose.onNodeWithTag("saturationBrightness").performTouchInput { click(center) }
        compose.onNodeWithText("ПРИМЕНИТЬ").performClick()
        compose.onNodeWithContentDescription("Другой цвет").assertIsSelected()
        save.assertIsEnabled().performScrollTo().performClick()
        compose.waitUntil(10_000) { store.appCoordinator.fullScreenCover == null }
        compose.onNodeWithTag("day-${store.selectedDate}").assertIsSelected()
        val welcome = store.currentNotes.single()
        val row = compose.onNodeWithTag("note-${welcome.id}")
        row.assertIsDisplayed()
        val fullWidth = row.fetchSemanticsNode().boundsInRoot.width
        row.performClick()
        compose.onNodeWithText("Удалить").assertIsDisplayed()
        compose.onNodeWithText("Отметить друга").assertDoesNotExist()
        compose.onNodeWithText("Редактировать").assertDoesNotExist()
        val narrowWidth = row.fetchSemanticsNode().boundsInRoot.width
        compose.mainClock.autoAdvance = false
        try {
            row.performClick()
            compose.mainClock.advanceTimeBy(170)
            val halfway = row.fetchSemanticsNode().boundsInRoot.width
            assertTrue(halfway > narrowWidth && halfway < fullWidth)
        } finally {
            compose.mainClock.autoAdvance = true
        }
        compose.onNodeWithText("Удалить").assertDoesNotExist()
        assertEquals(fullWidth, row.fetchSemanticsNode().boundsInRoot.width, 1f)
        val user = defaults.getCurrentUser()
        assertEquals("Лена", user.name)
        assertEquals(6, user.color.length)
        assertNotEquals("FF7A00", user.color)
        val again = appStore()
        runBlocking { again.send(AppAction.LoadData).join() }
        assertTrue(again.isLoaded)
        assertNull(again.appCoordinator.fullScreenCover)
        assertEquals(user, again.user)
        assertEquals(Friend.ourStory, again.allNotes.single().owner)
        assertTrue(again.allNotes.single().text.contains("Лена"))
    }

    @Test
    fun incompleteProfileLimitsGraphemesAndRestoresForm() = runBlocking {
        defaults.editUser("Nebo", "")
        val app = appStore()
        app.send(AppAction.LoadData).join()
        assertEquals(ScreenType.Onboarding, app.appCoordinator.fullScreenCover)
        val saved = SavedStateHandle()
        val store = OnboardingScreenStore(app, saved)
        val expected = "я".repeat(99) + "👨‍👩‍👧‍👦"
        store.send(OnboardingScreenAction.SetName(expected + "лишнее"))
        assertEquals(expected, store.state.name)
        assertEquals(store.state, OnboardingScreenStore(app, saved).state)
    }
}
