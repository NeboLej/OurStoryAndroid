package com.nebo.ourstory.Services.EmojiTranslator

import android.util.JsonReader
import java.io.InputStream

internal class EmojiLexicon {
    private class Node {
        val children = mutableMapOf<String, Node>()
        var emoji: String? = null
        var priority = 0
    }

    private val root = Node()
    private val forms = HashMap<String, List<String>>()

    fun add(words: List<String>, emoji: String, priority: Int) {
        val node = words.fold(root) { parent, word -> parent.children.getOrPut(word) { Node() } }
        node.emoji = emoji
        node.priority = priority
    }

    fun addForm(word: String, variants: List<String>) { forms[word] = variants }

    data class Match(val end: Int, val priority: Int, val exact: Int, val emoji: String)
    private val order = compareByDescending<Match> { it.end }.thenBy { it.priority }
        .thenByDescending { it.exact }.thenBy { it.emoji }

    fun match(tokens: List<EmojiToken>, start: Int): Match? {
        var best: Match? = null
        fun visit(node: Node, index: Int, exact: Int) {
            if (index >= tokens.size || index - start >= 8) return
            val token = tokens[index]
            if (index != start && !token.adjacent) return
            for (variant in forms[token.word] ?: listOf(token.word)) {
                val child = node.children[variant] ?: continue
                val count = exact + if (variant == token.word) 1 else 0
                child.emoji?.let {
                    val candidate = Match(index, child.priority, count, it)
                    if (best == null || order.compare(candidate, best) < 0) best = candidate
                }
                if (child.children.isNotEmpty()) visit(child, index + 1, count)
            }
        }
        visit(root, start, 0)
        return best
    }

    companion object {
        // Stream the dictionaries so that the complete JSON tree never occupies the heap.
        fun read(input: InputStream): EmojiLexicon = EmojiLexicon().apply {
            JsonReader(input.bufferedReader()).use { reader ->
                fun strings(): List<String> = buildList {
                    reader.beginArray()
                    while (reader.hasNext()) add(reader.nextString())
                    reader.endArray()
                }
                reader.beginObject()
                while (reader.hasNext()) when (reader.nextName()) {
                    "forms" -> {
                        reader.beginObject()
                        while (reader.hasNext()) addForm(reader.nextName(), strings())
                        reader.endObject()
                    }
                    "phrases" -> {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            var words = emptyList<String>()
                            var emoji = ""
                            var priority = 0
                            reader.beginObject()
                            while (reader.hasNext()) when (reader.nextName()) {
                                "words" -> words = strings()
                                "emoji" -> emoji = reader.nextString()
                                "priority" -> priority = reader.nextInt()
                                else -> reader.skipValue()
                            }
                            reader.endObject()
                            add(words, emoji, priority)
                        }
                        reader.endArray()
                    }
                    else -> reader.skipValue()
                }
                reader.endObject()
            }
        }
    }
}
