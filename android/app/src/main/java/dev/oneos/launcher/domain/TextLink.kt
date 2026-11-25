package dev.oneos.launcher.domain

import java.net.URLDecoder

/** P-31: who a link such as "+15550100002?body=Hi" is for, and its words. Anyone can make one, so it is only ever a draft. Pure Kotlin. */
fun textLink(link: String, words: String? = null): Pair<List<String>, String>? {
    // "+" starts a number here. It is not a space.
    fun plain(text: String) = try { URLDecoder.decode(text.replace("+", "%2B"), "UTF-8") } catch (e: IllegalArgumentException) { text }
    val numbers = link.substringBefore('?').split(',', ';').map { plain(it).removePrefix("//").trim() }
        .filter { number -> number.any(Char::isDigit) && number.length < 40 }
    val body = words ?: link.substringAfter('?', "").split('&').firstOrNull { it.startsWith("body=") }?.let { plain(it.removePrefix("body=")) }.orEmpty()
    return if (numbers.isEmpty()) null else numbers to body.trim().take(2_000)
}
