package com.nebo.ourstory.Services

import com.nebo.ourstory.Resources.Localization.L10n
import java.time.LocalDate

class TextFactory(private val strings: L10n, private val today: LocalDate) {
    private val emptyTextByDate = mutableMapOf<LocalDate, String>()

    fun getEmptyDayText(date: LocalDate): String = emptyTextByDate.getOrPut(date) {
        val texts = when {
            date == today -> strings.currentDayTexts
            date < today -> strings.oldDayTexts
            else -> strings.futureDayTexts
        }
        texts.randomOrNull().orEmpty()
    }
}
