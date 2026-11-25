package dev.oneos.launcher.domain

/** P-32: what in a text can be used: a code to copy, web addresses to open, numbers to look at. Pure Kotlin. */
class InText(val code: String?, val links: List<String>, val numbers: List<String>) {

    companion object {
        // Only the web. Anything else in a text could make an app do something.
        private val link = Regex("""\b(?:https?://|www\.)[^\s<>"“”]+""", RegexOption.IGNORE_CASE)
        private val number = Regex("""(?<![\w.,/])\+?\d(?:[\d ()-]{6,16})\d(?![\w/])""")
        private val money = Regex("""(?:rs\.?|inr|usd|eur|gbp|₹|\$|€|£)\s*$""", RegexOption.IGNORE_CASE)

        fun find(text: String): InText {
            val links = link.findAll(text).map { it.value.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '\'', '"') }
                .map { if (it.startsWith("www", ignoreCase = true)) "https://$it" else it }
                .filter { '.' in it.substringAfter("//").substringBefore('/') }.distinct().take(3).toList()
            val code = Codes.find(text)
            val rest = link.replace(text, " ")
            val numbers = number.findAll(rest)
                .filter { m -> m.value.count(Char::isDigit) in 8..13 && m.value.filter(Char::isDigit) != code && !money.containsMatchIn(rest.substring(0, m.range.first)) }
                .map { it.value.trim() }.distinct().take(2).toList()
            return InText(code, links, numbers)
        }
    }
}
