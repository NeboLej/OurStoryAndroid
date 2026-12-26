package com.nebo.ourstory.UI.NoteScreen

import android.icu.text.BreakIterator
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.UI.Base.BaseStore
import com.nebo.ourstory.UI.NoteScreen.NoteScreenAction.*
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class NoteScreenStore(appStore: AppStoreProtocol, note: Note?) : BaseStore(appStore) {
    private val defaults = appStore.userDefaultsManager
    private val id = note?.id ?: UUID.randomUUID()
    private var draftJob: Job? = null
    private var suggestionJob: Job? = null
    private var closed = false
    private val restoredCount: Int
    private var form by mutableStateOf(blankState())
    var state: NoteScreenState
        get() = if (form.allFriends === appStore.allFriends) form else form.copy(allFriends = appStore.allFriends)
        private set(value) { form = value }

    init {
        require(note?.owner == null)
        val draft = if (note == null) defaults.loadNoteDraft()?.takeUnless { it.isEmpty } else null
        val text = note?.text ?: draft?.text.orEmpty()
        restoredCount = characters(text).second
        state = state.copy(
            date = note?.date ?: draft?.date ?: state.date,
            title = note?.title ?: draft?.title.orEmpty(),
            text = text, count = restoredCount,
            isEditing = note != null, isShowDraftHint = draft != null,
            selectedFriends = note?.friends ?: draft?.friendIDs.orEmpty().distinct().mapNotNull { id ->
                state.allFriends.find { it.id == id }
            }
        )
    }

    private fun blankState() = NoteScreenState(
        date = appStore.selectedDate.atTime(LocalTime.now().withNano(0)).atZone(ZoneId.systemDefault()).toInstant(),
        allFriends = appStore.allFriends
    )

    fun send(action: NoteScreenAction) {
        if (closed || state.saving) return
        when (action) {
            is UpdateTitle -> state = state.copy(title = characters(action.title, 300).first)
            is UpdateStoryText -> {
                val (text, count) = characters(action.text, 5000)
                state = state.copy(text = text, count = count, suggestedFriend = null,
                    isShowDraftHint = state.isShowDraftHint && abs(count - restoredCount) < 5)
                suggestionJob?.cancel()
                suggestionJob = viewModelScope.launch {
                    delay(300)
                    val word = text.trimEnd().takeLastWhile { !it.isWhitespace() }.lowercase()
                    val (prefix, length) = characters(word, 3)
                    if (length == 3) state = state.copy(suggestedFriend = state.matchingFriend(prefix))
                }
            }
            is SelectDate -> state = state.copy(date = action.date)
            is SelectFriend -> state = state.toggling(action.friend)
            AcceptSuggestion -> state = state.toggling(state.suggestedFriend ?: return)
            ClearDraft -> {
                if (state.isEditing) return
                draftJob?.cancel()
                suggestionJob?.cancel()
                defaults.clearNoteDraft()
                state = blankState()
                return
            }
            SaveNote -> return save()
            AddNewFriend -> {
                flushDraft()
                return appStore.appCoordinator.toNewFriend()
            }
            Close -> {
                flushDraft()
                return dismiss()
            }
        }
        if (!state.isEditing) {
            draftJob?.cancel()
            draftJob = viewModelScope.launch {
                delay(1000)
                writeDraft()
            }
        }
    }

    fun flushDraft() {
        if (closed || state.isEditing) return
        draftJob?.cancel()
        writeDraft()
    }

    private fun writeDraft() {
        val draft = state.draft()
        if (draft.isEmpty) defaults.clearNoteDraft() else defaults.saveNoteDraft(draft)
    }

    private fun save() {
        if (!state.canSave) return
        flushDraft()
        suggestionJob?.cancel()
        state = state.copy(saving = true, saveFailed = false)
        val note = state.note(id)
        viewModelScope.launch {
            val action = if (state.isEditing) AppAction.EditNote(note) else AppAction.AddNewNote(note)
            appStore.send(action).join()
            if (appStore.storageError != null) {
                state = state.copy(saving = false, saveFailed = true)
            } else {
                if (!state.isEditing) {
                    defaults.clearNoteDraft()
                    if (!defaults.isNotificationPromptShown) {
                        defaults.isNotificationPromptShown = true
                        appStore.appCoordinator.showNotificationPrompt = !defaults.reminder.notificationsEnabled &&
                            !defaults.notificationPermissionRequested
                    }
                }
                dismiss()
            }
        }
    }

    private fun dismiss() {
        closed = true
        suggestionJob?.cancel()
        appStore.appCoordinator.dismissNote()
    }
}

// One Swift Character may contain several UTF-16 code units (for example a family emoji).
private fun characters(value: String, limit: Int = Int.MAX_VALUE): Pair<String, Int> {
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(value)
    var count = 0
    var end = 0
    while (count < limit) {
        val next = iterator.next()
        if (next == BreakIterator.DONE) break
        end = next
        count++
    }
    return value.substring(0, end) to count
}
