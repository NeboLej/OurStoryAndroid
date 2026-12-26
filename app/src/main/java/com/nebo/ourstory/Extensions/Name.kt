package com.nebo.ourstory.Extensions

import android.icu.text.BreakIterator

internal fun limitName(value: String): String {
    val singleLine = value.replace('\n', ' ').replace('\r', ' ')
    if (singleLine.length <= 100) return singleLine
    // Match Swift Character boundaries, including combined emoji.
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(singleLine)
    val end = iterator.next(100)
    return if (end == BreakIterator.DONE) singleLine else singleLine.substring(0, end)
}
