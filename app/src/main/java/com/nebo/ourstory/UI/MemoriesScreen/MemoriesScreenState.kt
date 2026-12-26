package com.nebo.ourstory.UI.MemoriesScreen

import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Resources.Localization.L10n
import java.time.LocalDate

sealed interface MemoryPeriod {
    data object Week : MemoryPeriod
    data class Months(val count: Int) : MemoryPeriod
    data class Years(val count: Int) : MemoryPeriod

    fun text(strings: L10n): String = when (this) {
        Week -> strings.memoriesWeekAgo
        is Years -> strings.memoriesYearsAgo(count)
        is Months -> when (count) {
            1 -> strings.memoriesMonthAgo
            2 -> strings.memoriesTwoMonthsAgo
            3 -> strings.memoriesThreeMonthsAgo
            6 -> strings.memoriesSixMonthsAgo
            else -> error("Unsupported period")
        }
    }
}

data class Memory(val period: MemoryPeriod, val note: Note, val hint: String, val emoji: Boolean)

data class MemoriesScreenState(
    val date: LocalDate? = null,
    val memories: List<Memory> = emptyList(),
    val isLoading: Boolean = true
)
