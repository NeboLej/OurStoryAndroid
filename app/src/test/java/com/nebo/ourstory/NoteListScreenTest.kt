package com.nebo.ourstory

import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenAction.*
import com.nebo.ourstory.UI.NoteListScreen.NoteListScreenState
import com.nebo.ourstory.UI.NoteListScreen.NoteSelection.*
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class NoteListScreenTest {
    private val friend = Friend(name = "Лена", color = "3563FF")
    private val day = LocalDate.of(2024, 2, 29)
    private fun note(offset: Long, hour: Int, owner: Friend? = null) = Note(
        date = day.plusDays(offset).atTime(hour, 0).atZone(ZoneId.systemDefault()).toInstant(),
        text = "История", owner = owner, friends = if (owner == null) listOf(friend) else emptyList()
    )
    private val morning = note(0, 9)
    private val evening = note(0, 18)
    private val received = note(1, 10, friend)
    private val notes = listOf(evening, received, morning)
    private val state = NoteListScreenState(notes, listOf(friend), false)

    @Test fun ordinaryListSortsDaysAndTimeAscending() {
        assertEquals(listOf(day, day.plusDays(1)), state.groupedNotes.map { it.date })
        assertEquals(listOf(morning, evening, received), state.groupedNotes.flatMap { it.notes })
        assertTrue(NoteListScreenState(emptyList(), emptyList(), false).groupedNotes.isEmpty())
    }

    @Test fun rankedListOnlyCombinesAdjacentDays() {
        val ranked = NoteListScreenState(notes + note(0, 7), emptyList(), true)
        assertEquals(listOf(day, day.plusDays(1), day), ranked.groupedNotes.map { it.date })
        assertEquals(ranked.notes, ranked.groupedNotes.flatMap { it.notes })
    }

    @Test fun tappingTextTogglesMenuAndReplacesInlineFriends() {
        val menu = state.nextSelection(null, SelectMenuNote(morning.id))
        assertEquals(Menu(morning.id), menu)
        assertNull(state.nextSelection(menu, SelectMenuNote(morning.id)))
        val expanded = state.nextSelection(menu, SelectFriendsNote(evening.id))
        assertEquals(Friends(evening.id), expanded)
        assertEquals(Menu(evening.id), state.nextSelection(expanded, SelectMenuNote(evening.id)))
        assertNull(state.nextSelection(expanded, Dismiss))
    }

    @Test fun dismissClosesPickerBeforeMenu() {
        val menu = Menu(morning.id)
        val picker = state.nextSelection(menu, ToggleFriendsList)
        assertEquals(Menu(morning.id, true), picker)
        assertEquals(picker, state.nextSelection(picker, UpdateFriendInNote(friend.id)))
        assertEquals(menu, state.nextSelection(picker, Dismiss))
        assertNull(state.nextSelection(menu, Dismiss))
        assertNull(state.nextSelection(menu, DeleteNote(morning.id)))
    }

    @Test fun receivedNotesDoNotExposeTags() {
        val menu = Menu(received.id)
        assertEquals(menu, state.nextSelection(menu, ToggleFriendsList))
        assertNull(state.nextSelection(null, SelectFriendsNote(received.id)))
    }
}
