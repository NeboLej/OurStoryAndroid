package com.nebo.ourstory.UI

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.Models.BaseDate
import com.nebo.ourstory.Services.EmojiTranslator.EmojiTranslator
import com.nebo.ourstory.Services.MemoriesService
import com.nebo.ourstory.UI.Components.WeekCalendar.rememberLocalDay
import com.nebo.ourstory.UI.MemoriesScreen.*
import androidx.compose.runtime.LaunchedEffect
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.nebo.ourstory.UI.CalendarScreen.CalendarScreen
import com.nebo.ourstory.UI.SettingScreen.*
import com.nebo.ourstory.UI.HelpScreen.*
import com.nebo.ourstory.UI.SearchScreen.*
import com.nebo.ourstory.UI.SettingScreen.NotificationScreen.*
import com.nebo.ourstory.Services.NotificationService
import com.nebo.ourstory.Services.BackupService
import androidx.compose.ui.platform.LocalContext
import com.nebo.ourstory.UI.CalendarScreen.CalendarScreenStore
import com.nebo.ourstory.UI.FriendListScreen.*
import com.nebo.ourstory.UI.FriendScreen.*
import com.nebo.ourstory.UI.NewFriendScreen.*
import com.nebo.ourstory.UI.NoteListScreen.*
import java.util.UUID
import com.nebo.ourstory.UI.NoteScreen.NoteScreen
import com.nebo.ourstory.UI.NoteScreen.NoteScreenStore
import com.nebo.ourstory.App.AppAction
import com.nebo.ourstory.App.AppStoreProtocol
import com.nebo.ourstory.R
import com.nebo.ourstory.Services.ThemeManager
import com.nebo.ourstory.Services.LocaleManager
import com.nebo.ourstory.UI.HomeScreen.HomeScreen
import com.nebo.ourstory.UI.HomeScreen.HomeScreenStore
import com.nebo.ourstory.Services.LocalL10n
import com.nebo.ourstory.UI.LaunchScreen.LaunchScreen
import com.nebo.ourstory.UI.OnboardingScreen.OnboardingScreen
import com.nebo.ourstory.UI.OnboardingScreen.OnboardingScreenStore

sealed interface ScreenType {
    data object Launch : ScreenType
    data object Onboarding : ScreenType
    data object LoadError : ScreenType
    class Editor(val note: Note?) : ScreenType
    data object HelpList : ScreenType
    data class Help(val type: HelpType) : ScreenType
    data object Backups : ScreenType
    data object Notifications : ScreenType
    data object Setting : ScreenType
    data object Memories : ScreenType
    data class MemoryDay(val day: LocalDate) : ScreenType
    data object Search : ScreenType
    data object Calendar : ScreenType
    data object Friends : ScreenType
    data class FriendProfile(val id: UUID) : ScreenType
    data class FriendNotes(val id: UUID, val unsent: Boolean) : ScreenType
    data object Home : ScreenType
}

@Composable
fun ScreenBuilder(
    appStore: AppStoreProtocol,
    themes: ThemeManager,
    locales: LocaleManager,
    onScreenChanged: (ScreenType) -> Unit = {}
) {
    var launchCompleted by rememberSaveable { mutableStateOf(false) }
    val coordinator = appStore.appCoordinator
    val context = LocalContext.current.applicationContext
    val notifications = viewModel {
        NotificationScreenStore(appStore, NotificationService(context, appStore.userDefaultsManager))
    }
    NotificationHost(notifications, coordinator)
    val memories = viewModel {
        MemoriesScreenStore(appStore, MemoriesService(translate = EmojiTranslator(context.assets)::translate))
    }
    val (today, zone) = rememberLocalDay()
    val notes = appStore.allNotes
    LaunchedEffect(appStore.isLoaded, notes, today, zone) {
        if (!appStore.isLoaded) return@LaunchedEffect
        val dates = withContext(Dispatchers.Default) { notes.mapTo(hashSetOf()) { it.date.atZone(zone).toLocalDate() } }
        notifications.updateDates(dates)
        memories.refresh(notes, today, zone)
    }
    val screen = when {
        !launchCompleted -> ScreenType.Launch
        appStore.isLoaded -> coordinator.fullScreenCover ?: coordinator.currentScreen
        appStore.storageError != null -> ScreenType.LoadError
        else -> ScreenType.Launch
    }
    SideEffect { onScreenChanged(screen) }
    Crossfade(screen, label = "Startup") { destination ->
        when (destination) {
            ScreenType.Launch -> LaunchScreen { launchCompleted = true }
            ScreenType.Onboarding -> OnboardingScreen(
                viewModel { OnboardingScreenStore(appStore, createSavedStateHandle()) }
            )
            ScreenType.LoadError -> Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(stringResource(R.string.local_load_error))
                TextButton(onClick = { appStore.send(AppAction.LoadData) }) {
                    Text(LocalL10n.current.cloudSyncRetry)
                }
            }
            is ScreenType.Editor -> {
                val owner = rememberViewModelStoreOwner()
                NoteScreen(viewModel(viewModelStoreOwner = owner) { NoteScreenStore(appStore, destination.note) })
            }
            ScreenType.HelpList -> HelpListScreen(coordinator::toHelp, coordinator::back)
            is ScreenType.Help -> HelpScreen(destination.type, coordinator::back)
            ScreenType.Backups -> {
                val owner = rememberViewModelStoreOwner()
                CloudBackupScreen(viewModel(viewModelStoreOwner = owner) {
                    CloudBackupScreenStore(appStore, appStore.backups(context.filesDir.resolve(BackupService.DIRECTORY)),
                        context.contentResolver)
                })
            }
            ScreenType.Notifications -> NotificationScreen(notifications)
            ScreenType.Setting -> {
                val owner = rememberViewModelStoreOwner()
                SettingScreen(viewModel(viewModelStoreOwner = owner) { SettingScreenStore(appStore) }, themes, locales)
            }
            ScreenType.Memories -> MemoriesScreen(memories)
            is ScreenType.MemoryDay -> {
                val owner = rememberViewModelStoreOwner()
                NoteListScreen(memoryDate(destination.day), viewModel(viewModelStoreOwner = owner) {
                    NoteListScreenStore(appStore, NoteFilter.ByDate(BaseDate(destination.day)))
                }, coordinator::back)
            }
            ScreenType.Search -> SearchScreen(viewModel { SearchScreenStore(appStore) })
            ScreenType.Calendar -> CalendarScreen(viewModel { CalendarScreenStore(appStore) })
            ScreenType.Friends -> FriendListScreen(viewModel { FriendListScreenStore(appStore) })
            is ScreenType.FriendProfile -> {
                val owner = rememberViewModelStoreOwner()
                FriendScreen(viewModel(viewModelStoreOwner = owner) { FriendScreenStore(appStore, destination.id) })
            }
            is ScreenType.FriendNotes -> {
                val owner = rememberViewModelStoreOwner()
                val friend = appStore.allFriends.firstOrNull { it.id == destination.id }
                val strings = LocalL10n.current
                val filter = if (destination.unsent) NoteFilter.Unsent(destination.id) else NoteFilter.ByFriend(destination.id)
                val title = if (destination.unsent) strings.myUntoldStories else strings.ourStoriesWith(friend?.name.orEmpty())
                NoteListScreen(title, viewModel(viewModelStoreOwner = owner) {
                    NoteListScreenStore(appStore, filter)
                }, coordinator::back)
            }
            ScreenType.Home -> HomeScreen(viewModel { HomeScreenStore(appStore) }, memories.state.memories.isNotEmpty())
        }
    }
    if (coordinator.creatingFriend) {
        val owner = rememberViewModelStoreOwner()
        NewFriendScreen(viewModel(viewModelStoreOwner = owner) { NewFriendScreenStore(appStore) })
    }
}
