package com.nebo.ourstory.Services.EmojiTranslator

import android.content.res.AssetManager
import java.text.BreakIterator
import java.util.Locale

internal data class EmojiToken(val word: String, val start: Int, val end: Int, val adjacent: Boolean) {
    val language = word.firstNotNullOfOrNull {
        when (it.code) {
            in 0x0400..0x052F -> "ru"
            in 97..122, in 0xC0..0x024F -> "en"
            else -> null
        }
    }
}

class EmojiTranslator internal constructor(private val load: (String) -> EmojiLexicon?) {
    constructor(assets: AssetManager) : this({ code ->
        kotlin.runCatching { EmojiLexicon.read(assets.open("emoji/emoji-$code.json")) }.getOrNull()
    })

    private val ru by lazy { load("ru") }
    private val en by lazy { load("en") }
    private val stop = "a an the i you he she it we they do does did am is are was were be been being have has had can could will would shall should may might must".split(' ').toSet()
    private val negatives = "не not never don't doesn't didn't can't cannot won't isn't aren't wasn't weren't".split(' ').toSet()

    private fun tokenize(text: String): List<EmojiToken> = buildList {
        val words = BreakIterator.getWordInstance(Locale.ROOT)
        words.setText(text)
        var start = words.first()
        var end = words.next()
        while (end != BreakIterator.DONE) {
            val word = text.substring(start, end)
            if (word.any { it.isLetterOrDigit() }) {
                val gap = text.substring(lastOrNull()?.end ?: 0, start)
                add(EmojiToken(word.lowercase().replace('ё', 'е').replace('’', '\''), start, end,
                    gap.isNotEmpty() && gap.all { it.isWhitespace() && it !in "\r\n\u2028\u2029" }))
            }
            start = end
            end = words.next()
        }
    }

    fun translate(text: String): String {
        val tokens = tokenize(text)
        fun match(index: Int): EmojiLexicon.Match? {
            val t = tokens[index]
            val lexicon = when (t.language) { "ru" -> ru; "en" -> en; else -> null }
            return lexicon?.match(tokens, index)?.takeUnless { it.end == index && t.word in stop }
        }
        val out = StringBuilder()
        var translated = false
        var ended = false
        fun ignored(start: Int, end: Int) {
            for (i in start until end) when (val c = text[i]) {
                '\n', '\r', '\u2028', '\u2029' -> out.append(c)
                '.', '!', '?', '…' -> {
                    if (translated) out.append(c)
                    ended = true
                }
            }
        }
        var cursor = 0
        var index = 0
        while (index < tokens.size) {
            val token = tokens[index]
            ignored(cursor, token.start)
            if (ended) { translated = false; ended = false }
            val hit = match(index)
            val next = tokens.getOrNull(index + 1)
            val negation = hit == null && token.word in negatives && next != null && next.adjacent &&
                next.language == token.language && next.word != "only" && next.word != "только" && match(index + 1) != null
            if (hit != null || negation) {
                if (out.isNotEmpty() && out.last() !in "\n\r\u2028\u2029") out.append(' ')
                out.append(hit?.emoji ?: "🚫")
                if (hit != null) translated = true
            }
            cursor = tokens[hit?.end ?: index].end
            index = (hit?.end ?: index) + 1
        }
        ignored(cursor, text.length)
        return out.toString()
    }
}
