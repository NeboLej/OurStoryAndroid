package com.nebo.ourstory.App

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nebo.ourstory.Models.BaseDate
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.Models.User
import com.nebo.ourstory.Repositories.RepositoryFactoryProtocol
import com.nebo.ourstory.Repositories.SupportEvent
import com.nebo.ourstory.Repositories.UserDefaultsManager
import com.nebo.ourstory.Resources.Localization.L10n
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface AppStoreProtocol {
    val userDefaultsManager: UserDefaultsManager
    val appCoordinator: AppCoordinator
    val selectedDate: LocalDate
    val user: User
    val allFriends: List<Friend>
    val allNotes: List<Note>
    val notesByDate: Map<BaseDate, List<Note>>
    val currentNotes: List<Note>
    val isLoaded: Boolean
    val storageError: Exception?
    fun notes(filter: NoteFilter): List<Note>
    fun send(action: AppAction): Job
}

class AppStore(
    private val repositoryFactory: RepositoryFactoryProtocol,
    override val userDefaultsManager: UserDefaultsManager,
    private val strings: () -> L10n
) : ViewModel(), AppStoreProtocol {
    override val appCoordinator = AppCoordinator()
    override var selectedDate by mutableStateOf(LocalDate.now())
        private set
    override var user by mutableStateOf(userDefaultsManager.getCurrentUser())
        private set
    override var storageError by mutableStateOf<Exception?>(null)
        private set

    private val friendsRepository = repositoryFactory.friendRepository
    private val noteRepository = repositoryFactory.noteRepository
    private val writes = Mutex()

    private class Data(val friends: List<Friend>, val notes: List<Note>) {
        val byDate = notes.groupBy { it.baseDate }
    }

    private var data by mutableStateOf<Data?>(null)
    override val isLoaded get() = data != null
    override val allFriends get() = data?.friends.orEmpty()
    override val allNotes get() = data?.notes.orEmpty()
    override val notesByDate get() = data?.byDate.orEmpty()
    override val currentNotes get() = notesByDate[BaseDate(selectedDate)].orEmpty()

    init {
        send(AppAction.LoadData)
    }

    override fun notes(filter: NoteFilter): List<Note> = when (filter) {
        is NoteFilter.ByDate -> notesByDate[filter.date].orEmpty()
        else -> filter.select(allNotes)
    }

    override fun send(action: AppAction): Job = viewModelScope.launch {
        // Keep writes and the publication of their results in submission order.
        writes.withLock {
            try {
                when (action) {
                    is AppAction.SelectedDate -> {
                        selectedDate = action.date
                        return@launch
                    }
                    is AppAction.EditProfile -> {
                        user = userDefaultsManager.editUser(action.name, action.color)
                        createWelcomeMessageIfNeeded()
                    }
                    AppAction.LoadData -> {
                        user = userDefaultsManager.getCurrentUser()
                        createWelcomeMessageIfNeeded()
                    }
                    // Commit the editor write and reload together so a failed refresh can be retried.
                    is AppAction.AddNewNote, is AppAction.EditNote -> Unit
                    is AppAction.ToggleNoteFriend -> {
                        // Resolve IDs inside the write lock so rapid taps build on the last committed edit.
                        val note = allNotes.firstOrNull { it.id == action.noteID && it.owner == null }
                            ?: return@launch
                        val friend = allFriends.firstOrNull { it.id == action.friendID } ?: return@launch
                        val remaining = note.friends.filterNot { it.id == friend.id }
                        val updated = if (remaining.size == note.friends.size) remaining + friend else remaining
                        noteRepository.updateNote(note.copy(friends = updated))
                    }
                    is AppAction.DeleteNote -> noteRepository.deleteNote(action.note.id)
                    is AppAction.MarkNotesSynced ->
                        noteRepository.updateSentStatus(action.noteIDs, action.friendID, true)
                    is AppAction.AddNewFriend -> friendsRepository.addNewFriend(action.friend)
                    is AppAction.EditFriend -> friendsRepository.editFriend(action.friend)
                    is AppAction.DeleteFriend -> friendsRepository.deleteFriend(action.friend)
                    is AppAction.DeleteFriendWithNotes -> friendsRepository.deleteFriendWithNotes(action.friend)
                    is AppAction.HideFriend -> friendsRepository.hideFriend(action.friend)
                }
                data = withContext(Dispatchers.IO) {
                    repositoryFactory.transaction {
                        if (action is AppAction.AddNewNote) noteRepository.addNote(action.note)
                        if (action is AppAction.EditNote) noteRepository.updateNote(action.note)
                        Data(friendsRepository.getAllFriends(), noteRepository.getAllNotes())
                    }
                }
                storageError = null
                if (action is AppAction.LoadData || action is AppAction.EditProfile) {
                    appCoordinator.checkOnboardingNeeded(user)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                storageError = error
            }
        }
    }

    private suspend fun createWelcomeMessageIfNeeded() {
        if (user.name.isBlank() || user.color.isBlank() ||
            userDefaultsManager.isShowSupportEvent(SupportEvent.WelcomeMessage)) return

        val author = Friend.ourStory
        val l10n = strings()
        val welcome = Note(
            title = l10n.welcomeTitle,
            text = l10n.welcomeText(user.name),
            date = Instant.now(),
            friends = emptyList(),
            owner = author
        )
        repositoryFactory.transaction {
            if (!friendsRepository.friendExists(author.id)) friendsRepository.addNewFriend(author)
            if (noteRepository.getTotalNotes(author.id).none { it.owner?.id == author.id }) {
                noteRepository.addNote(welcome)
            }
        }
        userDefaultsManager.setShowSupportEvent(SupportEvent.WelcomeMessage)
    }
}
