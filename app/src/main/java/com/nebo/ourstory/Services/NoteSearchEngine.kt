package com.nebo.ourstory.Services

import com.nebo.ourstory.Models.Note
import java.text.BreakIterator
import java.text.Normalizer
import java.util.Locale
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

object NoteSearchEngine {
    const val minQueryLength = 3
    private val spaces = Regex("[\\p{Zs}\\t]+")

    private fun boundary(value: String, count: Int): Int {
        if (value.length < count) return BreakIterator.DONE
        val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
        iterator.setText(value)
        return iterator.next(count)
    }

    fun canSearch(query: String) = boundary(query.trim(), minQueryLength) != BreakIterator.DONE

    fun limitQuery(value: String): String {
        val line = value.replace('\n', ' ').replace('\r', ' ')
        if (line.length <= 500) return line
        val end = boundary(line, 500)
        return if (end == BreakIterator.DONE) line else line.substring(0, end)
    }

    private fun String.normalized() = Normalizer.normalize(lowercase(), Normalizer.Form.NFC)

    private class Token(val value: String) {
        val prefix = boundary(value, minQueryLength).takeIf { it != BreakIterator.DONE }?.let(value::take)
    }

    suspend fun search(notes: List<Note>, query: String): List<Note> {
        if (!canSearch(query)) return emptyList()
        val tokens = query.trim().normalized().split(spaces).map(::Token)
        val scored = mutableListOf<Pair<Note, Double>>()
        for (note in notes) {
            currentCoroutineContext().ensureActive()
            val score = score(note, tokens)
            if (score > 0) scored.add(note to score)
        }
        return scored.sortedWith(compareByDescending<Pair<Note, Double>> { it.second }
            .thenByDescending { it.first.date }).map { it.first }
    }

    private fun score(note: Note, tokens: List<Token>): Double {
        val title = note.title.orEmpty().normalized()
        val text = note.text.normalized()
        val names = note.friends.mapTo(mutableListOf()) { it.name.normalized() }
        note.owner?.let { names.add(it.name.normalized()) }
        var total = 0.0
        for (token in tokens) {
            val prefix = token.prefix
            // Each token contributes only its best match, and all tokens must match.
            total += when {
                token.value in title -> 3.0
                prefix != null && title.startsWith(prefix) -> 2.0
                names.any { token.value in it } -> 2.0
                token.value in text -> 1.5
                prefix != null && names.any { it.startsWith(prefix) } -> 1.5
                else -> return 0.0
            }
        }
        return total
    }
}
