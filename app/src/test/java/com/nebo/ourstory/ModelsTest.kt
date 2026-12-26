package com.nebo.ourstory

import com.nebo.ourstory.Models.BaseDate
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Models.NoteFilter
import com.nebo.ourstory.Models.User
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

class ModelsTest {
    private val date = Instant.parse("2024-02-29T23:30:00Z")
    private val user = User(name = "Alex", color = "3563FF")
    private val alex = Friend(name = "Саша", color = "FF7A00", user = user)
    private val sam = Friend(name = "Сэм", color = "A8E600")
    private val note = Note(date = date, text = "Встреча", friends = listOf(alex, sam))

    @Test
    fun friendIdentityIsIndependentOfLinkedUser() {
        val linked = sam.copy(user = user, lastSyncDate = date)
        assertEquals(sam.id, linked.id)
        assertNull(sam.user)
        assertEquals(alex.user, linked.user)
        assertNotEquals(alex.id, linked.id)
        val sent = note.markedSynced(alex.id)
        assertFalse(sent.isSynced(linked))
        assertFalse(sent.isSyncedWithAllFriends)
        assertTrue(sent.markedSynced(sam.id).isSyncedWithAllFriends)
        assertSame(sent, sent.markedSynced(alex.id))
    }

    @Test
    fun hiddenOwnerDoesNotCreateATagOrDelivery() {
        val owner = Friend.ourStory
        assertTrue(owner.isHidden)
        assertEquals(UUID.fromString("00000000-0000-0000-0000-4F5552535459"), owner.id)
        val received = Note(date = date, text = "Привет", friends = emptyList(), owner = owner)
        assertFalse(received.isSyncedWithAllFriends)
        assertSame(received, received.markedSynced(owner.id))
        assertEquals(listOf(received), NoteFilter.ByFriend(owner.id).select(listOf(received, note)))
    }

    @Test
    fun friendListsDistinguishOwnershipTagsAndPerFriendStatus() {
        val received = Note(date = date, text = "Ответ", friends = emptyList(), owner = alex)
        val both = Note(date = date, text = "История", friends = listOf(alex), owner = alex)
        val notes = listOf(received, note.markedSynced(alex.id), both)
        assertEquals(notes, NoteFilter.ByFriend(alex.id).select(notes))
        assertEquals(listOf(both), NoteFilter.Unsent(alex.id).select(notes))
        assertEquals(listOf(notes[1]), NoteFilter.Unsent(sam.id).select(notes))
        assertTrue(NoteFilter.Unsent(alex.id).select(listOf(received, note.copy(friends = listOf(sam)))).isEmpty())
    }

    @Test
    fun friendRoutesSurviveEditorAndNewFriendModal() {
        val coordinator = com.nebo.ourstory.App.AppCoordinator()
        coordinator.toFriends()
        coordinator.toFriend(alex.id)
        coordinator.toFriendNotes(alex.id, true)
        val notes = coordinator.currentScreen
        coordinator.toNote(note)
        val editor = coordinator.fullScreenCover
        assertNotNull(editor)
        coordinator.toNewFriend()
        assertTrue(coordinator.creatingFriend)
        coordinator.dismissNewFriend()
        assertSame(editor, coordinator.fullScreenCover)
        coordinator.dismissNote()
        assertSame(notes, coordinator.currentScreen)
        coordinator.back()
        assertEquals(com.nebo.ourstory.UI.ScreenType.FriendProfile(alex.id), coordinator.currentScreen)
        coordinator.back()
        assertEquals(com.nebo.ourstory.UI.ScreenType.Friends, coordinator.currentScreen)
        coordinator.back()
        assertEquals(com.nebo.ourstory.UI.ScreenType.Home, coordinator.currentScreen)
    }

    @Test
    fun invalidJoinRowsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            note.copy(friends = listOf(alex, alex.copy(name = "Другое имя")))
        }
        assertThrows(IllegalArgumentException::class.java) {
            Note(date = date, text = "", friends = listOf(alex), syncedFriendIDs = setOf(user.id))
        }
    }

    @Test
    fun mutableInputsCannotInvalidateLinks() {
        val tags = mutableListOf(alex)
        val sent = mutableSetOf(alex.id)
        val snapshot = Note(date = date, text = "", friends = tags, syncedFriendIDs = sent)
        tags.clear()
        sent.clear()
        assertTrue(snapshot.isSyncedWithAllFriends)
    }

    @Test
    fun changingFriendKeepsDeliveryButEditingStoryResetsIt() {
        val original = Note(title = "Заголовок", date = date, text = "Текст",
            friends = listOf(alex), owner = alex, syncedFriendIDs = setOf(alex.id))
        val renamed = alex.copy(name = "Александр")
        val refreshed = original.replacingFriend(renamed)
        assertEquals(renamed, refreshed.owner)
        assertEquals(listOf(renamed), refreshed.friends)
        assertTrue(refreshed.isSyncedWithAllFriends)
        assertSame(refreshed, refreshed.replacingFriend(sam))
        val edit = refreshed.copy(text = "Новый текст")
        assertEquals(original.id, edit.id)
        assertEquals(original.title, edit.title)
        assertEquals(renamed, edit.owner)
        assertTrue(edit.syncedFriendIDs.isEmpty())
        assertTrue(refreshed.copy(friends = listOf(sam)).syncedFriendIDs.isEmpty())
    }

    @Test
    fun baseDateUsesLocalCalendarDay() {
        assertEquals(BaseDate(LocalDate.of(2024, 2, 29)), BaseDate(date, ZoneId.of("UTC")))
        val next = BaseDate(date, ZoneId.of("Europe/Moscow"))
        assertEquals(listOf(2024, 3, 1), listOf(next.year, next.month, next.day))
        assertEquals(listOf(note), NoteFilter.ByDate(note.baseDate).select(listOf(note)))
    }

    @Test
    fun friendshipIncludesBothRolesOnceAndRankedKeepsSearchOrder() {
        val newer = Note(date = date.plusSeconds(10), text = "Ответ", friends = listOf(alex), owner = alex)
        val notes = listOf(note, newer)
        val ids = listOf(note.id, UUID.randomUUID(), newer.id)
        assertEquals(notes.reversed(), NoteFilter.ByFriend(alex.id).select(notes))
        assertEquals(notes.reversed(), NoteFilter.Every(ids).select(notes))
        assertFalse(NoteFilter.Every(ids).preservesOrder)
        assertTrue(NoteFilter.Ranked(ids).preservesOrder)
        assertEquals(notes, NoteFilter.Ranked(ids).select(notes))
    }
}
