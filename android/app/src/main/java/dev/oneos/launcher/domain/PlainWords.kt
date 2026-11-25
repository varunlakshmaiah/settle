package dev.oneos.launcher.domain

/**
 * T-47: a request in plain words, as the typed command that means the same: "wake me at half past six"
 * is "alarm 6:30". Local patterns and no model. Null when nothing here knows the request, which leaves
 * the line an ordinary search. Pure Kotlin.
 */
object PlainWords {

    /** [asTyped] for one that carries the user's own words: not a letter of them is changed or taken off the end. */
    private class Form(pattern: String, val asTyped: Boolean = false, val command: (List<String>) -> String?) {
        val regex = Regex(pattern, RegexOption.IGNORE_CASE)
    }

    private val polite = Regex("""^(?:hey |ok |okay )?(?:settle,? )?(?:please |can you |could you |would you |will you |i want to |i'd like to |let's )*(?:please )?""", RegexOption.IGNORE_CASE)
    private val ending = Regex("""(?:,? please| for me| thanks| thank you)*[?.! ]*$""", RegexOption.IGNORE_CASE)

    private val forms = listOf(
        // Timers
        Form("""(?:set|start|make|put on|give me)(?: me)? an? (.+?)[ -]?(?:minute|min) timer(?: (?:called|named|for) (.+))?""") { (n, label) -> duration("$n minutes")?.let { "timer $it $label" } },
        Form("""(?:set|start|make|put on|give me)(?: me)?(?: a| the)? timer (?:for|of) (.+?)(?: (?:called|named|for) (.+))?""") { (d, label) -> duration(d)?.let { "timer $it $label" } },
        Form("""timer for (.+?)(?: (?:called|named|for) (.+))?""") { (d, label) -> duration(d)?.let { "timer $it $label" } },
        // Alarms
        Form("""(?:wake me(?: up)?|set(?: me)? an alarm|alarm) in (.+)""") { (d) -> duration(d)?.let { "alarm in $it" } },
        Form("""(?:wake me(?: up)?|set(?: me)? an alarm|make an alarm|alarm) (?:at|for|by) (.+)""") { (t) -> alarm(t) },
        Form("""alarm (\d[\d:.]*) (?:(tomorrow|(?:mon|tues?|wed(?:nes)?|thu(?:rs)?|fri|sat(?:ur)?|sun)(?:days?)?) )?(?:in the )?(morning|afternoon|evening)""") { (t, day, part) -> time("$t in the $part")?.let { "alarm $it $day" } },
        Form("""alarm (\d[\d:.]* (?:at night|tonight))""") { (t) -> alarm(t) },
        Form("""wake me(?: up)? (.+)""") { (t) -> alarm(t) },
        // Calendar
        Form("""remind me ((?:in|at|on|tomorrow|today) .+)""") { (rest) -> reminder(rest) },
        Form("""remind me (?:to|about|that) (.+)""") { (what) -> "event " + when0(what) },
        Form("""(?:add|put|create|schedule|make|book)(?: an?)? (?:event|meeting|appointment|reminder)(?: called| for| about| to)? (.+)""") { (what) -> "event " + when0(what) },
        Form("""(?:add|put|schedule) (.+?) (?:to|in|on) (?:my |the )?calendar(?: (?:for |on )?(.+))?""") { (what, time) -> "event " + when0("$what $time".trim()) },
        Form("""(?:what(?:'s| is| do i have)(?: on| happening)?(?: my)?(?: in my)?(?: calendar| schedule| agenda)?|show(?: me)?(?: my)?(?: events| calendar| agenda| schedule)?) ?(?:for |on )?(today|tomorrow|this week|the week)""") { (day) -> if ("week" in day.lowercase()) "agenda" else day.lowercase() },
        // Dates and clocks
        Form("""how (?:many days|long)(?: is it| are there| left)? (until|till|to|since) (.+)""") { (way, day) -> "days ${way.lowercase()} " + day0(day) },
        Form("""what(?:'s| is)? (?:the )?time(?: is it)? in (.+)""") { (place) -> "time in $place" },
        Form("""what time is it in (.+)""") { (place) -> "time in $place" },
        Form("""how old (?:is someone|am i if i was|would i be if)? ?born(?: on)? (.+)""") { (day) -> "age " + day0(day) },
        // Sums and units
        Form("""how many (.+?) (?:is|are|in|make) (?:an? )?(.+)""") { (unit, amount) -> number(amount).let { if (it.firstOrNull()?.isDigit() == true) "$it in $unit" else "1 $it in $unit" } },
        Form("""(?:convert|change) (.+?) (?:to|into|in) (.+)""") { (amount, unit) -> "${number(amount)} in $unit" },
        Form("""(?:what(?:'s| is)|how much is|calculate|work out) (.+)""") { (sum) -> sum(sum) },
        // People
        Form("""(?:phone|ring|dial) (.+)""") { (who) -> "call $who" },
        Form("""give (.+?) a (?:call|ring)""") { (who) -> "call $who" },
        Form("""(?:send (?:a )?(?:text|message|sms) to|tell) (.+ that .+)""", asTyped = true) { (line) -> "tell $line" },
        Form("""(?:send (?:a )?(?:text|message|sms) to|message|send) (.+)""", asTyped = true) { (line) -> "text $line" },
        // The phone
        Form("""(?:turn|switch) (on|off) (?:the )?(?:torch|flashlight|flash|light)""") { (to) -> "torch $to" },
        Form("""flashlight|flash""") { "torch" },
        Form("""(?:turn|switch) (on|off) (?:the )?(?:do not disturb|dnd|silent mode)""") { (to) -> "dnd $to" },
        Form("""do not disturb (on|off)""") { (to) -> "dnd $to" },
        Form("""(?:turn|switch) (?:on|off) (?:the )?(wi-?fi|bluetooth|nfc|location|hotspot|internet|mobile data)""") { (what) -> what.lowercase().replace("-", "") },
        Form("""(?:set|change|turn)(?: the)? brightness (?:to|up to|down to) (.+)""") { (n) -> "brightness " + number(n).removeSuffix("percent").trim() },
        Form("""(?:pause|stop)(?: the)? (?:music|song|playback)""") { "pause" },
        Form("""(?:next|skip)(?: the| this)? (?:song|track)""") { "next" },
        Form("""(?:previous|last)(?: song| track)""") { "previous" },
        Form("""(?:take|make|write)(?: me)?(?: down)? a note(?: that| saying| to)? (.+)""", asTyped = true) { (words) -> "note $words" },
        Form("""(?:take me|directions|navigate|how do i get) to (.+)""") { (place) -> "map $place" },
        Form("""where(?:'s| is) (.+)""") { (place) -> "map $place" },
        Form("""(?:search(?: the web)? for|look up|google) (.+)""") { (words) -> "search $words" },
        Form("""(?:open|launch|start|go to) (.+)""") { (app) -> "open $app" },
        Form("""(?:flip|toss) a coin""") { "coin" },
        Form("""(?:roll|throw)(?: a| the) (?:die|dice)""") { "dice" },
    )

    fun command(text: String): String? {
        val typed = text.trim().replace(Regex("\\s+"), " ")
        val plain = typed.replace('\u2019', '\'')
        val skip = polite.find(plain)?.value?.length ?: 0
        val line = plain.drop(skip).replace(ending, "")
        for (form in forms) {
            val match = form.regex.matchEntire(if (form.asTyped) typed.drop(skip) else line) ?: continue
            // A form whose words do not make sense leaves the line to the next one.
            form.command(match.groupValues.drop(1).map(String::trim))?.let { return it.trim() }
        }
        return null
    }

    // ---- numbers ----

    private val ones = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve",
        "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen").withIndex().associate { it.value to it.index }
    private val tens = listOf("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety").withIndex().associate { it.value to (it.index + 2) * 10 }

    /** [text] with its numbers in digits: "twenty five" is 25, and "six thirty" stays two numbers. */
    internal fun number(text: String): String {
        val out = mutableListOf<String>()
        var ten: Int? = null
        fun flush() { ten?.let { out += it.toString() }; ten = null }
        for (word in text.replace(Regex("(?<=ty)-(?=[a-z])"), " ").split(' ')) {
            val w = word.lowercase()
            val unit = ones[w]
            when {
                tens[w] != null -> { flush(); ten = tens[w] }
                unit != null && ten != null && unit in 1..9 -> { out += (ten!! + unit).toString(); ten = null }
                unit != null -> { flush(); out += unit.toString() }
                w == "hundred" && out.lastOrNull()?.toIntOrNull() != null -> out += (out.removeAt(out.lastIndex).toInt() * 100).toString()
                else -> { flush(); out += word }
            }
        }
        flush()
        return out.joinToString(" ")
    }

    /** A length as `timer` takes it: "half an hour" is "30 min". Null when it is not one. */
    internal fun duration(text: String): String? {
        val t = number(text.lowercase()).replace("a couple of", "2").replace("a few", "3").trim()
        when (t) {
            "half an hour", "half hour", "a half hour" -> return "30 min"
            "a quarter of an hour", "quarter of an hour", "quarter hour" -> return "15 min"
            "three quarters of an hour", "3 quarters of an hour" -> return "45 min"
            "an hour", "1 hour", "hour" -> return "1h"
            "a minute", "1 minute" -> return "1 min"
            "an hour and a half", "1 and a half hours", "1 hour and a half", "a 1 and a half hours" -> return "1h30"
        }
        Regex("""(\d{1,2}) and a half hours?""").matchEntire(t)?.let { return it.groupValues[1] + "h30" }
        Regex("""(\d{1,2}) and a half (?:minutes?|mins?)""").matchEntire(t)?.let { return (it.groupValues[1].toInt() * 60 + 30).toString() + "s" }
        Regex("""(?:an|(\d{1,2})) ?(?:hours?|hrs?|h),?(?: and)? (\d{1,2}) ?(?:minutes?|mins?|m)""").matchEntire(t)
            ?.let { return it.groupValues[1].ifEmpty { "1" } + "h" + it.groupValues[2].padStart(2, '0') }
        Regex("""(\d{1,3}) ?(?:minutes?|mins?|m),?(?: and)? (\d{1,2}) ?(?:seconds?|secs?|s)""").matchEntire(t)
            ?.let { return (it.groupValues[1].toInt() * 60 + it.groupValues[2].toInt()).toString() + "s" }
        Regex("""(\d{1,2}) ?(?:hours?|hrs?|h)""").matchEntire(t)?.let { return it.groupValues[1] + "h" }
        Regex("""(\d{1,4}) ?(?:minutes?|mins?|m)""").matchEntire(t)?.let { return it.groupValues[1] + " min" }
        Regex("""(\d{1,5}) ?(?:seconds?|secs?|s)""").matchEntire(t)?.let { return it.groupValues[1] + "s" }
        return null
    }

    private val half = Regex("""(.+?) (?:in the (morning|afternoon|evening)|(at night|tonight))""")
    private val past = Regex("""(half|quarter|a quarter|\d{1,2})(?: minutes?)? (past|to|after|before) (\d{1,2})""")
    private val clock = Regex("""(\d{1,2})(?:(?:[:. ]| oh )(\d{1,2}))?(?: o'?clock)? ?(am|pm|a\.m\.|p\.m\.)?""")

    /** A time of day as `alarm` takes it: "quarter to seven in the evening" is "6:45 pm". */
    internal fun time(text: String): String? {
        var t = number(text.lowercase()).trim()
        when (t) { "noon", "midday" -> return "12:00"; "midnight" -> return "0:00" }
        var part = ""
        var night = false
        half.matchEntire(t)?.let { m ->
            part = if (m.groupValues[2] == "morning") " am" else " pm"
            night = m.groupValues[3].isNotEmpty()
            t = m.groupValues[1]
        }
        // At night, twelve is midnight and one to five are the small hours.
        fun half(hour: Int) = if (night && (hour == 12 || hour in 1..5)) " am" else part
        past.matchEntire(t)?.let { m ->
            val minutes = when (m.groupValues[1]) { "half" -> 30; "quarter", "a quarter" -> 15; else -> m.groupValues[1].toInt() }
            val hour = m.groupValues[3].toInt()
            if (hour !in 1..12 && part.isNotEmpty() || hour > 23 || minutes !in 1..59) return null
            val after = m.groupValues[2] == "past" || m.groupValues[2] == "after"
            val h = if (after) hour else if (hour == 1 && part.isNotEmpty()) 12 else (hour + 23) % 24
            return "$h:" + (if (after) minutes else 60 - minutes).toString().padStart(2, '0') + half(h)
        }
        val m = clock.matchEntire(t) ?: return null
        val minute = m.groupValues[2].ifEmpty { "0" }.toInt()
        if (minute > 59 || m.groupValues[1].toInt() > 23) return null
        val said = m.groupValues[3].replace(".", "")
        return m.groupValues[1] + ":" + minute.toString().padStart(2, '0') + if (said.isNotEmpty()) " $said" else half(m.groupValues[1].toInt())
    }

    private val days = Regex("""(.+?) (?:on )?((?:every ?day|daily|every weekday|weekdays|weekends|every weekend|(?:every )?(?:mon|tues?|wed(?:nes)?|thu(?:rs)?|fri|sat(?:ur)?|sun)(?:days?)?).*)""")

    private fun alarm(text: String): String? {
        val t = text.lowercase()
        days.matchEntire(t)?.let { m -> time(m.groupValues[1])?.let { return "alarm $it ${m.groupValues[2]}" } }
        return time(t)?.let { "alarm $it" }
    }

    // ---- dates ----

    private val named = mapOf("christmas" to "25 dec", "christmas eve" to "24 dec", "new year" to "1 jan", "new year's" to "1 jan", "new years" to "1 jan",
        "new year's eve" to "31 dec", "halloween" to "31 oct", "valentine's day" to "14 feb", "the weekend" to "saturday")

    private fun day0(text: String): String = text.lowercase().removePrefix("the ").let { named[it] ?: named["the $it"] ?: Regex("""(\d{1,2}(?:st|nd|rd|th)?) of ([a-z]+)""").replace(number(it), "$1 $2") }

    private val soon = Regex("""in \d{1,3} ?(?:m|mins?|minutes?|h|hrs?|hours?)""", RegexOption.IGNORE_CASE)

    /** "at 5pm to call mom", "tomorrow to pay": when, then what. Null unless what comes before a "to" is a time or a day. */
    private fun reminder(rest: String): String? {
        for (found in Regex(" (?:to|about|that) ").findAll(rest)) {
            val said = rest.take(found.range.first)
            val what = rest.drop(found.range.last + 1)
            if (soon.matches(said)) return "event $what $said"
            val day = Regex("""(?:on )?(today|tomorrow|[a-z0-9 ]+?)(?: at (.+))?""", RegexOption.IGNORE_CASE).matchEntire(said)?.takeIf { !said.startsWith("at ", ignoreCase = true) }
            if (day != null && Dates.parse(day.groupValues[1], LEAP) != null && (day.groupValues[2].isEmpty() || time(day.groupValues[2]) != null)) return "event " + when0("$what $said")
            val both = Regex("""at (.+?) (?:on )?(today|tomorrow|[a-z]+|\d{1,2} [a-z]+)""", RegexOption.IGNORE_CASE).matchEntire(said)
            if (both != null && time(both.groupValues[1]) != null && Dates.parse(both.groupValues[2], LEAP) != null) return "event " + when0("$what $said")
            if (said.startsWith("at ", ignoreCase = true) && time(said.drop(3)) != null) return "event " + when0("$what $said")
        }
        return null
    }

    private val at = Regex(" (?:at|by) ", RegexOption.IGNORE_CASE)
    private val sure = Regex("(?:am|pm|a\\.m\\.|p\\.m\\.|o'?clock|noon|midday|midnight|morning|afternoon|evening|night|tonight)$", RegexOption.IGNORE_CASE)

    /** What an event line takes: "to call the bank tomorrow at five pm" ends in a day and a time it knows. */
    private fun when0(text: String): String {
        // The last "at" that is about a time. "at two houses" and "at 10 downing street" are not.
        for (found in at.findAll(text).toList().asReversed()) {
            val parts = text.drop(found.range.last + 1).split(' ')
            // "... at five pm tomorrow" and "... tomorrow at five pm" are the same.
            for (n in parts.size downTo 1) {
                val said = parts.take(n).joinToString(" ")
                val time = time(said) ?: continue
                val day = parts.drop(n).joinToString(" ").removePrefix("on ")
                // A bare number is a time only when nothing but a day comes after it.
                if (day.isNotEmpty() && !sure.containsMatchIn(said) && Dates.parse(day, LEAP) == null) continue
                // A bare "at 5" is taken as the afternoon for 1 to 7, and as the morning otherwise.
                val (h, min) = time.substringBefore(' ').split(':')
                val half = time.substringAfter(' ', "").ifEmpty { if (h.toInt() in 1..7) "pm" else if (h.toInt() in 8..11) "am" else "" }
                return (text.take(found.range.first) + " " + day + " " + "$h:$min$half").replace(Regex(" +"), " ")
            }
        }
        return text
    }

    // Any day in a leap year: only whether words are a date is asked, and 29 February is one.
    private val LEAP = java.time.LocalDate.of(2024, 1, 1)

    // ---- sums ----

    private fun sum(text: String): String? {
        val t = number(text.lowercase())
            .replace(Regex(" (?:percent|per cent)"), "%").replace(" plus ", "+").replace(" minus ", "-")
            .replace(Regex(" (?:times|multiplied by|x) "), "*").replace(Regex(" (?:divided by|over) "), "/")
            .replace(Regex("(?:the )?square root of (\\S+)"), "sqrt($1)").replace(Regex(" squared"), "^2").replace(Regex(" cubed"), "^3")
        // Only something that can be worked out. "what is love" is a search.
        return t.takeIf { it.any(Char::isDigit) }
    }
}
