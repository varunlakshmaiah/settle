package dev.oneos.launcher.domain

/** Finds a one-time code in a message, so it can be offered as "Copy 482913". Pure Kotlin. */
object Codes {

    private val keyword = Regex("""\b(otp|code|passcode|password|pin|verification|verify|login|log in|sign in|one[- ]time)\b""", RegexOption.IGNORE_CASE)
    // Four to eight digits, optionally split in two groups by a space or a dash.
    private val digits = Regex("""(?<![\d.,])(\d{3,4}[ -]\d{3,4}|\d{4,8})(?![\d]|[.,]\d)""")
    private val money = Regex("""(rs\.?|inr|usd|eur|gbp|₹|\$|€|£)\s*$""", RegexOption.IGNORE_CASE)

    /**
     * The code in [text] with its spaces and dashes removed, or null. A number counts only when
     * the message also uses a word such as "code" or "OTP", and is not an amount of money.
     * When there are several, the one nearest that word wins.
     */
    fun find(text: String): String? {
        val word = keyword.find(text) ?: return null
        return digits.findAll(text)
            .filter { match -> !money.containsMatchIn(text.substring(0, match.range.first)) }
            .minByOrNull { match ->
                // Prefer a number after the word; one before it counts as further away.
                if (match.range.first >= word.range.first) match.range.first - word.range.last
                else (word.range.first - match.range.last) + 1000
            }
            ?.value?.filter(Char::isDigit)
    }
}
