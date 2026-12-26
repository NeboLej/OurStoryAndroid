package com.nebo.ourstory

import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.User
import com.nebo.ourstory.UI.NoteScreen.NoteScreenState
import com.nebo.ourstory.UI.NoteScreen.matchingFriend
import com.nebo.ourstory.UI.NoteScreen.noteInstant
import com.nebo.ourstory.UI.NoteScreen.pickerDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class NoteScreenTest {
    private val friend = Friend(name = "Лена Иванова", color = "3563FF",
        user = User(name = "Helen May", color = "00CC00"))
    private val state = NoteScreenState(Instant.parse("2028-02-29T22:04:00Z"), listOf(friend))

    @Test fun whitespaceAndDoubleSaveAreBlocked() {
        assertFalse(state.copy(title = "Название", text = " \n\t").canSave)
        assertTrue(state.copy(text = "🌿").canSave)
        assertFalse(state.copy(text = "История", saving = true).canSave)
    }

    @Test fun tagsAndDraftUseIDs() {
        val marked = state.toggling(friend)
        assertEquals(listOf(friend.id), marked.draft().friendIDs)
        assertFalse(marked.draft().isEmpty)
        assertTrue(marked.toggling(friend.copy(name = "Другое имя")).draft().isEmpty)
    }

    @Test fun editingKeepsIdentityAndDropsTitleAndSentFlags() {
        val id = UUID.randomUUID()
        val previous = state.toggling(friend).copy(title = "Было", text = "Текст").note(id).markedSynced(friend.id)
        assertTrue(previous.isSyncedWithAllFriends)
        val edited = state.copy(isEditing = true, text = "Стало", selectedFriends = previous.friends)
            .note(previous.id)
        assertEquals(id, edited.id)
        assertNull(edited.title)
        assertEquals("Стало", edited.text)
        assertEquals(state.date, edited.date)
        assertEquals(previous.friends, edited.friends)
        assertTrue(edited.syncedFriendIDs.isEmpty())
    }

    @Test fun nameSuggestionIncludesLinkedProfileAndSkipsSelectedFriends() {
        assertEquals(friend, state.matchingFriend("ива"))
        assertEquals(friend, state.matchingFriend("hel"))
        assertNull(state.toggling(friend).matchingFriend("лен"))
        assertNull(state.matchingFriend("нет"))
    }

    @Test fun calendarDaySurvivesBothSidesOfUtcAndYearBoundary() {
        val day = LocalDate.of(2028, 1, 1)
        val millis = pickerDay(day)
        assertEquals(Instant.parse("2028-01-01T00:00:00Z").toEpochMilli(), millis)
        assertEquals(Instant.parse("2027-12-31T10:05:00Z"),
            noteInstant(millis, 0, 5, ZoneId.of("Pacific/Kiritimati")))
        assertEquals(Instant.parse("2028-01-02T07:59:00Z"),
            noteInstant(millis, 23, 59, ZoneId.of("America/Los_Angeles")))
    }
}
