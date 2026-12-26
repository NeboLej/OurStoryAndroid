package com.nebo.ourstory.UI.SearchScreen

import androidx.compose.runtime.*
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.Services.NoteSearchEngine
import com.nebo.ourstory.UI.Base.BaseStore
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class SearchScreenStore(appStore: AppStoreProtocol) : BaseStore(appStore) {
    var state by mutableStateOf(SearchScreenState())
        private set
    val notes get() = appStore.allNotes

    fun createNoteListStore() = NoteListScreenStore(appStore, state.filter)

    fun send(action: SearchScreenAction) {
        when (action) {
            is SearchScreenAction.Search -> {
                val query = NoteSearchEngine.limitQuery(action.query)
                if (state.query == query) return
                state = if (NoteSearchEngine.canSearch(query)) state.copy(query = query, notFound = false)
                    else SearchScreenState(query)
            }
            SearchScreenAction.Close -> {
                state = SearchScreenState()
                appStore.appCoordinator.back()
            }
        }
    }

    // The screen cancels this coroutine when the query or source changes, or the screen leaves composition.
    suspend fun refresh() {
        val query = state.query
        if (!NoteSearchEngine.canSearch(query)) return
        val source = notes
        delay(150)
        val ids = withContext(Dispatchers.Default) {
            NoteSearchEngine.search(source, query).map { it.id }
        }
        if (query == state.query && source == notes) {
            state = SearchScreenState(query, NoteFilter.Ranked(ids), ids.isEmpty())
        }
    }
}
