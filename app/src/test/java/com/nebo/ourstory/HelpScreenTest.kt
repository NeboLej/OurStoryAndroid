package com.nebo.ourstory

import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.nebo.ourstory.App.AppCoordinator
import com.nebo.ourstory.UI.HelpScreen.HelpType
import com.nebo.ourstory.UI.HelpScreen.helpText
import com.nebo.ourstory.UI.ScreenType
import org.junit.Assert.assertEquals
import org.junit.Test

class HelpScreenTest {
    @Test fun bothTopicsReturnToHelpThenSettings() {
        val coordinator = AppCoordinator()
        coordinator.toSettings()
        coordinator.toHelpListScreen()
        assertEquals(listOf(1, 2), HelpType.entries.map { it.id })
        for (topic in HelpType.entries) {
            coordinator.toHelp(topic)
            assertEquals(ScreenType.Help(topic), coordinator.currentScreen)
            coordinator.back()
            assertEquals(ScreenType.HelpList, coordinator.currentScreen)
        }
        coordinator.back()
        assertEquals(ScreenType.Setting, coordinator.currentScreen)
    }

    @Test fun emphasisPreservesNumberingWhitespaceAndLineBreaks() {
        val result = helpText("**Начало**\n\n 1.  *Рядом*\n 2.  **Готово!**")
        assertEquals("Начало\n\n 1.  Рядом\n 2.  Готово!", result.text)
        assertEquals(3, result.spanStyles.size)
        assertEquals(FontWeight.Bold, result.spanStyles.first().item.fontWeight)
        assertEquals(FontStyle.Italic, result.spanStyles[1].item.fontStyle)
        assertEquals(FontWeight.Bold, result.spanStyles.last().item.fontWeight)
    }
}
