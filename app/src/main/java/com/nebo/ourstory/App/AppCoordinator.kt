package com.nebo.ourstory.App

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.nebo.ourstory.Models.User
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.UI.ScreenType
import com.nebo.ourstory.UI.HelpScreen.HelpType
import java.util.UUID

class AppCoordinator {
    private val path = mutableStateListOf<ScreenType>()
    val currentScreen: ScreenType get() = path.lastOrNull() ?: ScreenType.Home
    var creatingFriend by mutableStateOf(false)
        private set

    var showNotificationPrompt by mutableStateOf(false)

    fun toHelpListScreen() {
        if (currentScreen == ScreenType.Setting) path.add(ScreenType.HelpList)
    }

    fun toHelp(type: HelpType) {
        if (currentScreen == ScreenType.HelpList) path.add(ScreenType.Help(type))
    }

    fun toCloudBackups() {
        if (currentScreen == ScreenType.Setting) path.add(ScreenType.Backups)
    }

    fun toNotificationSettings() {
        if (currentScreen == ScreenType.Setting) path.add(ScreenType.Notifications)
    }

    fun toSettings() {
        if (currentScreen == ScreenType.Home) path.add(ScreenType.Setting)
    }

    fun toMemories() {
        if (currentScreen == ScreenType.Home) path.add(ScreenType.Memories)
    }

    fun toMemoryDay(day: java.time.LocalDate) {
        if (currentScreen == ScreenType.Memories) path.add(ScreenType.MemoryDay(day))
    }

    fun toSearch() {
        if (currentScreen == ScreenType.Home) path.add(ScreenType.Search)
    }

    fun toCalendar() {
        if (currentScreen == ScreenType.Home) path.add(ScreenType.Calendar)
    }

    fun toFriends() {
        if (currentScreen == ScreenType.Home) path.add(ScreenType.Friends)
    }

    fun toFriend(id: UUID) {
        if (currentScreen == ScreenType.Friends) path.add(ScreenType.FriendProfile(id))
    }

    fun toFriendNotes(id: UUID, unsent: Boolean) {
        if (currentScreen == ScreenType.FriendProfile(id)) path.add(ScreenType.FriendNotes(id, unsent))
    }

    fun back() {
        if (path.isNotEmpty()) path.removeAt(path.lastIndex)
    }

    fun toNewFriend() { creatingFriend = true }
    fun dismissNewFriend() { creatingFriend = false }

    var fullScreenCover by mutableStateOf<ScreenType?>(null)
        private set

    fun toNote(note: Note? = null) {
        if (fullScreenCover == null && note?.owner == null) fullScreenCover = ScreenType.Editor(note)
    }

    fun dismissNote() {
        if (fullScreenCover is ScreenType.Editor) fullScreenCover = null
    }

    fun checkOnboardingNeeded(user: User) {
        fullScreenCover = if (user.name.isBlank() || user.color.isBlank()) ScreenType.Onboarding else null
    }
}
