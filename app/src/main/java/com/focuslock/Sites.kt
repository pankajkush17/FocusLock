package com.focuslock

object Sites {
    /** The site in an address, without "www.", or null if the text is a search or isn't a site. */
    fun hostOf(address: String?): String? {
        val text = address?.trim()?.lowercase().orEmpty()
        if (text.any { it.isWhitespace() }) return null
        return text.substringAfter("://")
            .substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(':')
            .removePrefix("www.")
            .takeIf { '.' in it && !it.startsWith('.') && !it.endsWith('.') }
    }
}
