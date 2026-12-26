package com.nebo.ourstory.UI.MemoriesScreen

import androidx.compose.runtime.*
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Services.MemoriesService
import com.nebo.ourstory.UI.Base.BaseStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.*

class MemoriesScreenStore(appStore: AppStoreProtocol, private val service: MemoriesService) : BaseStore(appStore) {
    private val defaults = appStore.userDefaultsManager
    var state by mutableStateOf(MemoriesScreenState())
        private set
    val hasViewedToday get() = defaults.memoriesLastViewedDate?.atZone(ZoneId.systemDefault())?.toLocalDate() == state.date

    suspend fun refresh(notes: List<Note>, day: LocalDate, zone: ZoneId) {
        val previous = state.memories
        if (state.date != day) state = MemoriesScreenState(date = day)
        val result = withContext(Dispatchers.Default) { service.select(notes, day, previous, zone) }
        state = MemoriesScreenState(day, result, false)
    }

    fun send(action: MemoriesScreenAction) {
        when (action) {
            MemoriesScreenAction.ScreenAppeared -> if (!state.isLoading && state.memories.isNotEmpty()) {
                defaults.memoriesLastViewedDate = Instant.now()
            }
            is MemoriesScreenAction.OpenNotesByDate -> appStore.appCoordinator.toMemoryDay(action.day)
            MemoriesScreenAction.Back -> appStore.appCoordinator.back()
        }
    }
}
