package com.nebo.ourstory

import com.nebo.ourstory.Models.*
import com.nebo.ourstory.Services.EmojiTranslator.*
import com.nebo.ourstory.Services.MemoriesService
import com.nebo.ourstory.UI.MemoriesScreen.MemoryPeriod.*
import java.time.*
import java.util.UUID
import kotlin.random.Random
import org.junit.Assert.*
import org.junit.Test

class MemoriesServiceTest {
    private val zone = ZoneId.of("Europe/Madrid")
    private val today = LocalDate.of(2028, 3, 31)
    private val now = today.atStartOfDay(zone)
    private val time = LocalTime.of(21, 0)
    private val date = today.minusMonths(1).atStartOfDay(zone).toInstant()
    private val zero = object : Random() { override fun nextBits(bitCount: Int) = 0 }
    private val service = MemoriesService(zero) { "" }
    private val note = Note(date = date, text = "Зимний вечер", friends = emptyList())

    @Test fun periodsFollowSwiftOrderAndClampLeapMonth() {
        val dates = setOf(today.minusWeeks(1), today.minusYears(4), today.minusYears(1),
            today.minusMonths(6), today.minusMonths(3), today.minusMonths(2), LocalDate.of(2028, 2, 29), today)
        assertEquals(listOf(Years(4), Years(1), Months(6), Months(2), Months(3), Months(1), Week),
            MemoriesService.periods(dates, today).map { it.first })
        assertTrue(service.select(listOf(note), today, emptyList(), ZoneOffset.UTC).isEmpty())
    }

    @Test fun friendsThenOwnerThenLengthThenUnsignedUuid() {
        val friend = Friend(name = "Анна", color = "FFFFFF")
        val own = note.copy(text = "Длинная история", friends = listOf(friend))
        val received = Note(date = date, text = "A", friends = listOf(friend), owner = friend)
        val longer = Note(UUID(1, 0), date = date, text = "AB", friends = listOf(friend), owner = friend)
        val last = Note(UUID(-1, 0), date = date, text = "CD", friends = listOf(friend), owner = friend)
        val candidates = mutableListOf(note.copy(text = "Длинная история без друзей"))
        for (winner in listOf(own, received, longer, last)) {
            candidates.add(0, winner)
            assertEquals(winner, service.select(candidates, today, emptyList(), zone).single().note)
        }
    }

    @Test fun cacheKeepsHintUntilEditAndDropsDeletedNotes() {
        val initial = service.select(listOf(note), today, emptyList(), zone)
        assertSame(initial.single(), service.select(listOf(note), today, initial, zone).single())
        assertEquals("Весна", service.select(listOf(note.copy(text = "Весна")), today, initial, zone).single().hint)
        assertTrue(service.select(emptyList(), today, initial, zone).isEmpty())
    }

    @Test fun emojiBoundariesAndWholeWordsInFragment() {
        for (count in listOf(3, 4, 15, 16)) {
            val item = MemoriesService(zero) { "🐈 ".repeat(count) + "!" }.select(listOf(note), today, emptyList(), zone).single()
            assertEquals(count in 4..15, item.emoji)
        }
        assertEquals("слово ".repeat(10).trim() + "…", service.fragment("Привет! " + "слово ".repeat(15)))
    }

    @Test fun phrasesRespectNegationInflectionsAndPunctuation() {
        val lexicon = EmojiLexicon().apply {
            add(listOf("ice"), "🧊", 1)
            add(listOf("ice", "cream"), "🍦", 2)
            add(listOf("кот"), "🐈", 1)
            addForm("коты", listOf("кот"))
        }
        val translator = EmojiTranslator { lexicon }
        assertEquals("🍦!\n🚫 🐈?", translator.translate("Ice cream!\nНе коты?"))
        assertEquals("🧊", translator.translate("ice, cream"))
    }

    @Test fun prefersMostPeriodsThenEarliestButKeepsValidPendingDate() {
        val dates = (0L..2L).map { today.plusDays(it).minusYears(1) }.toSet() +
            setOf(today.plusDays(1).minusWeeks(1), today.plusDays(2).minusWeeks(1))
        val first = today.atTime(time).atZone(zone)
        assertEquals(first.plusDays(1), MemoryReminder.next(dates, now, time, null, null))
        assertEquals(first, MemoryReminder.next(dates, now, time, null, null, first.toInstant()))
        assertEquals(first.plusDays(2), MemoryReminder.next(dates, now, time, null, today.plusDays(1)))
    }

    @Test fun skipsLoneWeekPastTimeAndDatesOutsideWindow() {
        val dates = setOf(today.minusWeeks(1), today.plusDays(7).minusYears(1))
        assertNull(MemoryReminder.next(dates, now, time, null, null))
        assertNull(MemoryReminder.next(setOf(today.minusYears(1)), now.withHour(22), time, null, null))
        assertNull(MemoryReminder.next(setOf(today.minusYears(1)), now, time, null, today))
    }

    @Test fun sharedAlarmPrefersMemoryFallsBackAfterDeletionAndCannotRepeat() {
        val fire = today.atTime(time).atZone(zone).toInstant()
        val trigger = fire.toEpochMilli()
        val dates = setOf(today.minusYears(1))
        fun deliver(daily: Boolean, available: Set<LocalDate>, last: LocalDate? = null) =
            MemoryReminder.delivery(DailyReminder(true, daily, time), available, now.withHour(22),
                trigger, trigger, last, fire)
        assertEquals(MemoryReminder.Kind.MEMORY, deliver(true, dates))
        assertEquals(MemoryReminder.Kind.MEMORY, deliver(false, dates))
        assertEquals(MemoryReminder.Kind.DAILY, deliver(true, emptySet()))
        assertNull(deliver(false, emptySet()))
        assertNull(deliver(true, dates, today))
    }

    @Test fun fiveCalendarDaysAcrossDaylightSaving() {
        val fire = today.atTime(time).atZone(zone)
        val dates = setOf(today.minusYears(1))
        assertEquals(fire, MemoryReminder.next(dates, now, time, fire.minusDays(5).toInstant(), null))
        assertNull(MemoryReminder.next(dates, now, time, fire.minusDays(5).plusMinutes(1).toInstant(), null))
    }
}
