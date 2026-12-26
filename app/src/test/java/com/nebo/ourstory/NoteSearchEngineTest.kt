package com.nebo.ourstory

import com.nebo.ourstory.App.AppCoordinator
import com.nebo.ourstory.Models.Friend
import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.Services.NoteSearchEngine
import com.nebo.ourstory.UI.ScreenType
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class NoteSearchEngineTest {
    private val anna = Friend(name = "Анна", color = "3563FF", isHidden = true)
    private fun story(time: Long, title: String? = null, text: String = "", friend: Friend? = null, owner: Friend? = null) =
        Note(title = title, date = Instant.ofEpochSecond(time), text = text, friends = listOfNotNull(friend), owner = owner)

    @Test fun bestMatchPerWordAndDateTieBreak() = runBlocking {
        val title = story(1, title = "Про Анну")
        val prefix = story(2, title = "Анна")
        val tag = story(3, friend = Friend(name = "Аннушка", color = "000000"))
        val author = story(4, owner = anna)
        val body = story(5, text = "Анну", friend = anna)
        val notes = listOf(author, body, title, prefix, tag)
        assertEquals(listOf(title, tag, prefix, body, author), NoteSearchEngine.search(notes, " АнНу "))
    }

    @Test fun everyTokenMustMatchButCanMatchDifferentFields() = runBlocking {
        val both = story(2, title = "На реке", friend = anna)
        val missing = story(3, title = "Река", text = "На реке")
        val lower = story(4, text = "На реке", owner = anna)
        assertEquals(listOf(both, lower), NoteSearchEngine.search(listOf(missing, lower, both), "АННОЙ   реке"))
        assertTrue(NoteSearchEngine.search(listOf(both), "Анна река").isEmpty())
    }

    @Test fun exactAuthorAndTagMatchOutrankNewerBodyAndShortTokenCannotMatchByPrefixAlone() = runBlocking {
        val tag = story(2, text = "в", friend = anna)
        val owner = story(3, text = "в", owner = anna)
        val body = story(4, text = "Анна в пути")
        assertEquals(listOf(owner, tag, body), NoteSearchEngine.search(listOf(body, tag, owner), "анна в"))
        assertTrue(NoteSearchEngine.search(listOf(owner), "анна я").isEmpty())
    }

    @Test fun shortQueryWhitespaceUnicodeAndLimit() = runBlocking {
        val note = story(1, text = "Café 💚")
        assertTrue(NoteSearchEngine.search(listOf(note), "  Ca ").isEmpty())
        assertFalse(NoteSearchEngine.canSearch("💚💚"))
        assertTrue(NoteSearchEngine.canSearch("💚💚💚"))
        assertEquals(listOf(note), NoteSearchEngine.search(listOf(note), "CAFE\u0301"))
        val limit = "x".repeat(499) + "💚"
        assertEquals(limit, NoteSearchEngine.limitQuery(limit + "z"))
        assertEquals("a b", NoteSearchEngine.limitQuery("a\nb"))
    }

    @Test fun editorReturnsToSearchAndCloseReturnsHome() {
        val coordinator = AppCoordinator()
        coordinator.toSearch()
        coordinator.toNote(story(0))
        coordinator.dismissNote()
        assertEquals(ScreenType.Search, coordinator.currentScreen)
        coordinator.back()
        assertEquals(ScreenType.Home, coordinator.currentScreen)
    }
}
