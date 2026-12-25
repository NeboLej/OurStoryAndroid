package com.nebo.ourstory

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.platform.app.InstrumentationRegistry
import com.nebo.ourstory.Extensions.fromHex
import com.nebo.ourstory.Extensions.pickerColors
import com.nebo.ourstory.Extensions.toHex
import com.nebo.ourstory.Resources.Localization.L10n
import com.nebo.ourstory.Services.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class DesignSystemTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun formatsAllLanguages() {
        fun strings(language: AppLanguage) = L10n(language.localizedContext(context).resources)
        val ru = strings(AppLanguage.Russian)
        assertEquals("21 день · 2 истории", ru.daysAndStories(21, 2))
        assertEquals("11 дней · 14 историй", ru.daysAndStories(11, 14))
        assertEquals("5 записей", ru.entriesCount(5))
        val en = strings(AppLanguage.English)
        assertEquals("Sam is linked to Alex's account", en.friendLinkedTo("Sam", "Alex"))
        assertEquals("2 of 5", en.friendsCount(2, 5))
        val es = strings(AppLanguage.Spanish)
        assertEquals("Hace 1 año", es.memoriesYearsAgo(1))
        assertEquals("Hace 3 años", es.memoriesYearsAgo(3))
        for (strings in listOf(ru, en, es)) {
            assertEquals(8, strings.currentDayTexts.size)
            assertEquals(9, strings.oldDayTexts.size)
            assertEquals(5, strings.futureDayTexts.size)
            assertEquals(7, strings.notificationReminderTitles.size)
            assertEquals(7, strings.notificationReminderBodies.size)
            assertTrue(strings.welcomeText("Sam").contains("\n\n"))
        }
    }

    @Test
    fun themeAndLanguageRecomposeAndPersist() {
        val prefs = context.getSharedPreferences("DesignSystemTest", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val themes = ThemeManager(prefs)
        val locales = LocaleManager(prefs)
        compose.setContent {
            ProvideLanguage(locales.currentLanguage) {
                OurStoryTheme(themes.currentTheme) {
                    val text = MaterialTheme.colorScheme.onSurface.toHex()
                    Text("${stringResource(R.string.save)} ${LocalL10n.current.themeDark} $text")
                }
            }
        }
        compose.onNodeWithText("СОХРАНИТЬ Тёмная FEFFFF").assertExists()
        compose.runOnIdle {
            themes.currentTheme = AppTheme.Light
            locales.currentLanguage = AppLanguage.Spanish
        }
        compose.onNodeWithText("GUARDAR Oscuro 000000").assertExists()
        assertEquals(AppTheme.Light, ThemeManager(prefs).currentTheme)
        assertEquals(AppLanguage.Spanish, LocaleManager(prefs).currentLanguage)
        assertTrue(AppTheme.System.isDark(true))
        assertFalse(AppTheme.System.isDark(false))
    }

    @Test
    fun loadsAllLoraFonts() {
        listOf(
            R.font.lora_regular, R.font.lora_italic, R.font.lora_medium, R.font.lora_medium_italic,
            R.font.lora_semibold, R.font.lora_semibold_italic, R.font.lora_bold, R.font.lora_bold_italic,
            R.font.lora_variable, R.font.lora_italic_variable
        ).forEach { assertNotNull(context.resources.getFont(it)) }
    }

    @Test
    fun profileColorsMatchSwiftEncoding() {
        assertEquals(10, Color.pickerColors.size)
        Color.pickerColors.forEach { assertEquals(it, Color.fromHex(it.toHex())) }
        assertEquals("AABBCC", Color.fromHex("#abc").toHex())
        assertEquals("11223380", Color.fromHex("80112233").toHex())
    }
}
