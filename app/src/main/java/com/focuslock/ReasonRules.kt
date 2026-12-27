package com.focuslock

object ReasonRules {
    const val MIN_WORDS = 10
    private const val PASTED_WORDS = 3
    private val spaces = Regex("\\s+")

    fun wordCount(text: String) = text.split(spaces).count { word -> word.any(Char::isLetter) }

    fun isEnough(text: String) = wordCount(text) >= MIN_WORDS

    /** Typing and swiping add a word or two per edit. More than that came from the clipboard. */
    fun looksPasted(before: String, after: String) = wordCount(after) - wordCount(before) >= PASTED_WORDS
}
