package com.nebo.ourstory.Services

import com.nebo.ourstory.Models.Note
import com.nebo.ourstory.UI.MemoriesScreen.Memory
import com.nebo.ourstory.UI.MemoriesScreen.MemoryPeriod
import java.text.BreakIterator
import java.time.*
import java.util.Locale
import kotlin.random.Random

class MemoriesService(private val random: Random = Random.Default, private val translate: (String) -> String) {
    companion object {
        // Preserve the Swift priorities, including two months before three.
        fun periods(dates: Set<LocalDate>, day: LocalDate): List<Pair<MemoryPeriod, LocalDate>> = buildList {
            val first = dates.minOfOrNull { it.year } ?: return@buildList
            for (years in (day.year - first) downTo 1) {
                val target = day.minusYears(years.toLong())
                if (target in dates) add(MemoryPeriod.Years(years) to target)
            }
            for (months in listOf(6, 2, 3, 1)) {
                val target = day.minusMonths(months.toLong())
                if (target in dates) add(MemoryPeriod.Months(months) to target)
            }
            val week = day.minusWeeks(1)
            if (week in dates) add(MemoryPeriod.Week to week)
        }

        private val sentences = Regex("[^.!?…]+[.!?…]*")
        private fun length(text: String): Int {
            val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
            iterator.setText(text)
            var count = 0
            while (iterator.next() != BreakIterator.DONE) count++
            return count
        }
        private val priority = compareBy<Note> { it.friends.size }.thenBy { it.owner != null }
            .thenBy { length(it.text) }.thenBy { it.id.toString() }
    }

    fun select(notes: List<Note>, day: LocalDate, previous: List<Memory>, zone: ZoneId = ZoneId.systemDefault()): List<Memory> {
        val byDate = notes.groupBy { it.date.atZone(zone).toLocalDate() }
        val cache = previous.associateBy { it.period }
        return periods(byDate.keys, day).map { (period, date) ->
            val note = byDate.getValue(date).maxWith(priority)
            cache[period]?.takeIf { it.note == note } ?: preview(period, note)
        }
    }

    private fun preview(period: MemoryPeriod, note: Note): Memory {
        if (random.nextInt(4) == 0) {
            val emoji = translate(note.text)
            val count = length(emoji.filterNot { it.isWhitespace() || it in ".!?…" })
            if (count in 4..15) return Memory(period, note, emoji, true)
        }
        return Memory(period, note, fragment(note.text), false)
    }

    internal fun fragment(text: String): String {
        val parts = sentences.findAll(text).map { it.value.trim() }.filter { it.isNotEmpty() }.toList()
        val lengths = parts.map(::length)
        val candidates = parts.indices.filter { lengths[it] >= 20 }
        val preferred = candidates.filter { lengths[it] <= 140 }.ifEmpty { candidates }
        val weighted = preferred.flatMap { index -> List(if (index * 3 >= parts.size) 2 else 1) { parts[index] } }
        val sentence = weighted.ifEmpty { parts }.randomOrNull(random) ?: text.trim()
        val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
        iterator.setText(sentence)
        val limit = iterator.next(60)
        if (limit == BreakIterator.DONE || limit == sentence.length) return sentence
        val boundary = sentence.take(limit).indexOfLast { it.isWhitespace() }.takeIf { it >= 0 }
            ?: sentence.indexOfAny(charArrayOf(' ', '\t', '\n'), limit).takeIf { it >= 0 } ?: sentence.length
        return sentence.take(boundary).trim() + "…"
    }
}
