package dev.oneos.launcher.domain

/** Finds a one-time code in a message, so it can be offered as "Copy 482913". Pure Kotlin. */
object Codes {

    private const val WORD = """(?:otp|code|passcode|password|pin|verification|verify|one[- ]time)"""
    private val keyword = Regex("""\b$WORD\b""", RegexOption.IGNORE_CASE)

    // Four to eight digits, optionally split in two groups by a space or a dash. Not part of a sum, a date or a masked number.
    private const val DIGITS = """(?<![\d.,/])(?<!\d[-*])(?<!\*\*)(?:(?<![A-Za-z])|(?<=OTP)|(?<=otp))(\d{3,4}[ -]\d{3,4}|\d{4,8})(?!\d|\*\*|\*\d|[.,]\d|[-/]\d)"""
    private val digits = Regex(DIGITS)

    // "482913 is your OTP", as banks write it: whatever other numbers come after, but for one the word itself is followed by.
    private val said = Regex("""$DIGITS\*?\s+(?:is|as)\s+(?:[\w-]+\s+){0,4}?$WORD\b(?!\s*(?:is|:|-)?\s*\*?\d)""", RegexOption.IGNORE_CASE)
    private val after = Regex("""\b$WORD\b[^.]{0,60}? (?:is|:) ?\*?$DIGITS""", RegexOption.IGNORE_CASE)
    private val money = Regex("""(rs\.?|inr|usd|eur|gbp|₹|\$|€|£) {0,2}$""", RegexOption.IGNORE_CASE)
    private val ending = Regex("""\b(?:end(?:ing|s)(?: (?:in|with))?|card(?: (?:no\.?|number))?|account(?: (?:no\.?|number))?|a/c(?: no\.?)?|acct(?: no\.?)?) ?\*?$""", RegexOption.IGNORE_CASE)

    /**
     * The code in [text] with its spaces and dashes removed, or null. A number counts only when
     * the message also uses a word such as "code" or "OTP", and is not an amount of money or the end of a card.
     * When there are several, the one nearest that word wins.
     */
    fun find(text: String): String? {
        val word = keyword.find(text) ?: return null
        fun counts(at: Int) = text.substring(maxOf(0, at - 30), at).let { !money.containsMatchIn(it) && !ending.containsMatchIn(it) }
        said.find(text)?.let { m -> if (counts(m.range.first)) return m.groupValues[1].filter(Char::isDigit) }
        // "The OTP for card 4321 is 482913": what it is, and not what it is for.
        after.find(text)?.let { m -> return m.groupValues[1].filter(Char::isDigit) }
        return digits.findAll(text)
            .filter { counts(it.range.first) }
            .minByOrNull { match ->
                // Prefer a number after the word; one before it counts as further away.
                if (match.range.first >= word.range.first) match.range.first - word.range.last
                else (word.range.first - match.range.last) + 1000
            }
            ?.value?.filter(Char::isDigit)
    }
}
