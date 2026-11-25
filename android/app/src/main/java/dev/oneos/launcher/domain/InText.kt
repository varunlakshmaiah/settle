package dev.oneos.launcher.domain

import java.net.IDN

/** P-32: what in a text can be used: a code to copy, web addresses to open, numbers to look at. Pure Kotlin. */
class InText(val code: String?, val links: List<String>, val numbers: List<String>) {

    companion object {
        // Only the web. Anything else in a text could make an app do something.
        private val link = Regex("""\b(?:https?://|www\.)[^\s<>"“”]+""", RegexOption.IGNORE_CASE)
        private val number = Regex("""(?<![\w.,])\+?\d(?:[\d ()-]{6,18})\d(?!\w)""")
        private val money = Regex("""(?:rs\.?|inr|usd|eur|gbp|₹|\$|€|£)\s*$""", RegexOption.IGNORE_CASE)
        private const val ENDINGS = ".,;:!?)]}'\"।…。，！？；："

        fun find(text: String): InText {
            val links = link.findAll(text).map { it.value.trimEnd { c -> c in ENDINGS } }
                .map { if (it.startsWith("www", ignoreCase = true)) "https://$it" else it.substringBefore("://").lowercase() + "://" + it.substringAfter("://") }
                .filter(::honest).distinct().take(3).toList()
            val code = Codes.find(text)
            val rest = link.replace(text, " ")
            val numbers = number.findAll(rest)
                .filter { m -> !money.containsMatchIn(rest.substring(0, m.range.first)) }
                .map { alone(it.value) }
                .filter { n -> n.count(Char::isDigit) in 8..13 && n.filter(Char::isDigit) != code }
                .distinct().take(2).toList()
            return InText(code, links, numbers)
        }

        /** Where [link] leads, with letters that only look like others written out. */
        fun host(link: String): String = authority(link).substringBefore(':').let { runCatching { IDN.toASCII(it) }.getOrDefault(it) }

        private fun authority(link: String) = link.substringAfter("://").takeWhile { it != '/' && it != '?' && it != '#' && it != '\\' }

        // Nothing hidden or turned round in it, and no name before the real one.
        private fun honest(link: String) = '@' !in authority(link) && '.' in authority(link) &&
            link.none { Character.getType(it) == Character.FORMAT.toInt() || it.isISOControl() }

        /** Without a time or a count beside it: "98765 43210 10 am" is ten digits. */
        private fun alone(found: String): String {
            var parts = found.trim().split(Regex("[ -]+")).filter { it.isNotEmpty() }
            fun digits(p: List<String>) = p.sumOf { it.count(Char::isDigit) }
            // Only of a run too long to be one number. Some are written in pairs, and those are whole.
            val most = if (found.trim().startsWith("+")) 13 else 10
            while (parts.size > 1 && digits(parts) > most && parts.last().count(Char::isDigit) <= 2 && digits(parts.dropLast(1)) >= 8) parts = parts.dropLast(1)
            while (parts.size > 1 && digits(parts) > most && !parts.first().startsWith("+") && parts.first().count(Char::isDigit) <= 2 && digits(parts.drop(1)) >= 8) parts = parts.drop(1)
            val start = found.indexOf(parts.first())
            // As it was written, between the parts that are left.
            var at = start
            for (p in parts) at = found.indexOf(p, at) + p.length
            return found.substring(start, at)
        }
    }
}
