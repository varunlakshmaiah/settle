package dev.oneos.launcher.domain

import java.time.Period
import java.math.BigDecimal
import java.math.MathContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/**
 * Answers worked out from a typed line (T-22 to T-26): units, dates, time zones, percentages and
 * number forms. Pure Kotlin on Java's own tables, so nothing leaves the phone. Null when [text]
 * asks none of these.
 */
object Answers {

    fun answer(text: String, now: ZonedDateTime): String? {
        val line = text.trim().lowercase().replace(Regex("\\s+"), " ")
        return percent(line) ?: numberForm(line) ?: Units.convert(line) ?: date(line, now) ?: zone(line, now)
    }

    // ---- T-25: percentages ----

    private val percentOf = Regex("""($NUM) ?% of ($NUM)""")
    private val tip = Regex("""tip ($NUM) ?% (?:on |of )?($NUM)""")
    private val plusPercent = Regex("""($NUM) ?([+-]) ?($NUM) ?%""")
    private val whatPercent = Regex("""($NUM) is what ?% of ($NUM)""")

    private fun percent(line: String): String? {
        percentOf.matchEntire(line)?.let { m -> return show(hundredth(num(m, 1) * num(m, 2))) }
        tip.matchEntire(line)?.let { m ->
            val tip = hundredth(num(m, 1) * num(m, 2))
            return "${show(tip)}, total ${show(num(m, 2) + tip)}"
        }
        plusPercent.matchEntire(line)?.let { m ->
            val change = hundredth(num(m, 1) * num(m, 3))
            return show(if (m.groupValues[2] == "+") num(m, 1) + change else num(m, 1) - change)
        }
        whatPercent.matchEntire(line)?.let { m ->
            if (num(m, 2).signum() == 0) return null
            return show(num(m, 1).multiply(HUNDRED).divide(num(m, 2), MathContext.DECIMAL64)) + "%"
        }
        return null
    }

    // ---- T-26: number forms ----

    private val toForm = Regex("""(\d{1,15}) (?:in|to|as) (hex|hexadecimal|binary|bin|octal|oct|roman|words)""")
    private val fromForm = Regex("""0([xbo])([0-9a-f]+)""")

    private fun numberForm(line: String): String? {
        toForm.matchEntire(line)?.let { m ->
            val n = m.groupValues[1].toLong()
            return when (m.groupValues[2]) {
                "hex", "hexadecimal" -> "0x" + n.toString(16).uppercase()
                "binary", "bin" -> "0b" + n.toString(2)
                "octal", "oct" -> "0o" + n.toString(8)
                "roman" -> roman(n)
                else -> words(n)
            }
        }
        fromForm.matchEntire(line)?.let { m ->
            val radix = when (m.groupValues[1]) { "x" -> 16; "b" -> 2; else -> 8 }
            return m.groupValues[2].toLongOrNull(radix)?.toString()
        }
        return null
    }

    private fun roman(n: Long): String? {
        if (n !in 1..3999) return null
        val marks = listOf(1000 to "M", 900 to "CM", 500 to "D", 400 to "CD", 100 to "C", 90 to "XC", 50 to "L", 40 to "XL", 10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
        var left = n.toInt()
        return buildString { for ((value, mark) in marks) while (left >= value) { append(mark); left -= value } }
    }

    private val ones = "zero one two three four five six seven eight nine ten eleven twelve thirteen fourteen fifteen sixteen seventeen eighteen nineteen".split(" ")
    private val tens = "_ _ twenty thirty forty fifty sixty seventy eighty ninety".split(" ")
    private val scales = listOf(1_000_000_000_000L to "trillion", 1_000_000_000L to "billion", 1_000_000L to "million", 1_000L to "thousand")

    internal fun words(n: Long): String {
        if (n < 20) return ones[n.toInt()]
        if (n < 100) return tens[(n / 10).toInt()] + if (n % 10 > 0) "-" + ones[(n % 10).toInt()] else ""
        if (n < 1000) return ones[(n / 100).toInt()] + " hundred" + if (n % 100 > 0) " " + words(n % 100) else ""
        val (scale, name) = scales.first { n >= it.first }
        return words(n / scale) + " " + name + if (n % scale > 0) " " + words(n % scale) else ""
    }

    // ---- T-23: dates ----

    private val until = Regex("""days? (until|till|to|since) (.+)""")
    private val shift = Regex("""(.+?) ?([+-]) ?(\d{1,4}) ?(days?|weeks?|months?|years?)""")
    private val age = Regex("""age (?:of )?(.+)""")
    private val week = Regex("""week (\d{1,2})""")
    private val dayFormat = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)

    private fun date(line: String, now: ZonedDateTime): String? {
        val today = now.toLocalDate()
        until.matchEntire(line)?.let { m ->
            val since = m.groupValues[1] == "since"
            val day = Dates.parse(m.groupValues[2], today, future = !since) ?: return null
            val days = ChronoUnit.DAYS.between(today, day).let { if (since) -it else it }
            return "$days ${if (days == 1L || days == -1L) "day" else "days"} (${dayFormat.format(day)})"
        }
        age.matchEntire(line)?.let { m ->
            val born = Dates.parse(m.groupValues[1], today, future = false)?.takeIf { !it.isAfter(today) } ?: return null
            val age = Period.between(born, today)
            fun some(n: Int, unit: String) = "$n $unit" + if (n == 1) "" else "s"
            return listOf(some(age.years, "year"), some(age.months, "month"), some(age.days, "day")).joinToString()
        }
        shift.matchEntire(line)?.let { m ->
            val from = Dates.parse(m.groupValues[1], today, future = true) ?: return null
            val amount = m.groupValues[3].toLong().let { if (m.groupValues[2] == "-") -it else it }
            val unit = when (m.groupValues[4].trimEnd('s')) {
                "day" -> ChronoUnit.DAYS
                "week" -> ChronoUnit.WEEKS
                "month" -> ChronoUnit.MONTHS
                else -> ChronoUnit.YEARS
            }
            return dayFormat.format(from.plus(amount, unit))
        }
        if (line == "week" || line == "week number") return "Week ${today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"
        week.matchEntire(line)?.let { m ->
            val n = m.groupValues[1].toLong()
            val year = today.with(IsoFields.WEEK_OF_WEEK_BASED_YEAR, 1)
            if (n !in 1..year.range(IsoFields.WEEK_OF_WEEK_BASED_YEAR).maximum) return null
            val monday = year.with(IsoFields.WEEK_OF_WEEK_BASED_YEAR, n).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            val short = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
            return "${short.format(monday)} to ${dayFormat.format(monday.plusDays(6))}"
        }
        return null
    }

    // ---- T-24: time zones ----

    private val timeIn = Regex("""(?:time in|time at|what time is it in) (.+)|(.+) time""")
    private val convertTime = Regex("""(\d{1,2}(?:[:.]\d{2})? ?(?:am|pm)?) (.+?) (?:in|to) (.+)""")
    private val clock = DateTimeFormatter.ofPattern("h:mm a, EEE d MMM", Locale.ENGLISH)

    private fun zone(line: String, now: ZonedDateTime): String? {
        convertTime.matchEntire(line)?.let { m ->
            val time = Dates.time(m.groupValues[1]) ?: return null
            val from = Zones.find(m.groupValues[2], now.zone) ?: return null
            val to = Zones.find(m.groupValues[3], now.zone) ?: return null
            val there = ZonedDateTime.of(now.withZoneSameInstant(from).toLocalDate(), time, from).withZoneSameInstant(to)
            return clock.format(there)
        }
        timeIn.matchEntire(line)?.let { m ->
            val zone = Zones.find(m.groupValues[1].ifEmpty { m.groupValues[2] }, now.zone) ?: return null
            return clock.format(now.withZoneSameInstant(zone))
        }
        return null
    }

    private const val NUM = """-?\d[\d,]*(?:\.\d+)?"""
    private val HUNDRED = BigDecimal(100)

    // Not "/ 100": Kotlin's division keeps the scale of what it divides, so 750 / 100 would be 8.
    private fun hundredth(value: BigDecimal) = value.movePointLeft(2)

    private fun num(m: MatchResult, group: Int) = BigDecimal(m.groupValues[group].replace(",", ""))

    internal fun show(value: BigDecimal): String =
        Calculator.show(value, 10)
}

/** Days and times as people type them. Day first: "25/12" is the 25th of December. */
object Dates {

    private val months = Month.entries.map { it.name.lowercase() }
    private val dayMonth = Regex("""(\d{1,2})(?:st|nd|rd|th)? ([a-z]{3,9})\.?(?: (\d{4}))?""")
    private val monthDay = Regex("""([a-z]{3,9})\.? (\d{1,2})(?:st|nd|rd|th)?(?:,? (\d{4}))?""")
    private val numeric = Regex("""(\d{1,2})[/.-](\d{1,2})(?:[/.-](\d{4}))?""")
    private val iso = Regex("""(\d{4})-(\d{2})-(\d{2})""")
    private val clockTime = Regex("""(\d{1,2})(?:[:.](\d{2}))? ?(am|pm)?""")

    /**
     * A day from [text], seen from [today]. A day with no year, or a weekday, is the next one to come
     * when [future], otherwise the last one gone.
     */
    fun parse(text: String, today: LocalDate, future: Boolean = true): LocalDate? {
        val t = text.trim().lowercase()
        when (t) {
            "today", "now" -> return today
            "tomorrow" -> return today.plusDays(1)
            "yesterday" -> return today.minusDays(1)
        }
        DayOfWeek.entries.firstOrNull { t == it.name.lowercase() || t == it.name.lowercase().take(3) }?.let { day ->
            return if (future) today.with(TemporalAdjusters.next(day)) else today.with(TemporalAdjusters.previous(day))
        }
        iso.matchEntire(t)?.let { m -> return of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt()) }
        val (day, month, year) = dayMonth.matchEntire(t)?.let { m -> Triple(m.groupValues[1], month(m.groupValues[2]), m.groupValues[3]) }
            ?: monthDay.matchEntire(t)?.let { m -> Triple(m.groupValues[2], month(m.groupValues[1]), m.groupValues[3]) }
            ?: numeric.matchEntire(t)?.let { m -> Triple(m.groupValues[1], m.groupValues[2].toInt(), m.groupValues[3]) }
            ?: return null
        if (month == null) return null
        if (year.isNotEmpty()) return of(year.toInt(), month, day.toInt())
        // The nearest year that has the day: the 29th of February can be up to eight years away.
        return (if (future) 0..8 else 0 downTo -8).firstNotNullOfOrNull { years ->
            of(today.year + years, month, day.toInt())?.takeIf { if (future) !it.isBefore(today) else !it.isAfter(today) }
        }
    }

    /** "1pm", "13:00", "6.30 am". Null when it is not a time of day. */
    fun time(text: String): LocalTime? {
        val m = clockTime.matchEntire(text.trim().lowercase()) ?: return null
        var hour = m.groupValues[1].toInt()
        val minute = m.groupValues[2].ifEmpty { "0" }.toInt()
        val half = m.groupValues[3]
        if (half.isNotEmpty()) {
            if (hour !in 1..12) return null
            hour = hour % 12 + if (half == "pm") 12 else 0
        } else if (m.groupValues[2].isEmpty()) {
            return null // a bare number is not a time
        }
        return if (hour in 0..23 && minute in 0..59) LocalTime.of(hour, minute) else null
    }

    // "mar" and "march", but not "marbles".
    private fun month(name: String): Int? =
        months.indexOfFirst { it.startsWith(name) }.takeIf { it >= 0 }?.plus(1)

    private fun of(year: Int, month: Int, day: Int): LocalDate? = runCatching { LocalDate.of(year, month, day) }.getOrNull()
}

/** Places and zone names to time zones, from Java's own zone list and a few common names. */
object Zones {

    private val names = mapOf(
        "utc" to "UTC", "gmt" to "GMT",
        "india" to "Asia/Kolkata", "ist" to "Asia/Kolkata", "delhi" to "Asia/Kolkata", "new delhi" to "Asia/Kolkata",
        "mumbai" to "Asia/Kolkata", "bangalore" to "Asia/Kolkata", "bengaluru" to "Asia/Kolkata", "chennai" to "Asia/Kolkata",
        "hyderabad" to "Asia/Kolkata", "pune" to "Asia/Kolkata", "kolkata" to "Asia/Kolkata",
        "est" to "America/New_York", "edt" to "America/New_York", "eastern" to "America/New_York",
        "new york" to "America/New_York", "nyc" to "America/New_York", "ny" to "America/New_York", "boston" to "America/New_York",
        "pst" to "America/Los_Angeles", "pdt" to "America/Los_Angeles", "pacific" to "America/Los_Angeles",
        "sf" to "America/Los_Angeles", "san francisco" to "America/Los_Angeles", "seattle" to "America/Los_Angeles",
        "cst" to "America/Chicago", "central" to "America/Chicago", "mst" to "America/Denver",
        "uk" to "Europe/London", "england" to "Europe/London", "bst" to "Europe/London",
        "cet" to "Europe/Paris", "france" to "Europe/Paris", "germany" to "Europe/Berlin", "spain" to "Europe/Madrid",
        "italy" to "Europe/Rome", "netherlands" to "Europe/Amsterdam",
        "japan" to "Asia/Tokyo", "jst" to "Asia/Tokyo", "china" to "Asia/Shanghai", "beijing" to "Asia/Shanghai",
        "korea" to "Asia/Seoul", "uae" to "Asia/Dubai", "sgt" to "Asia/Singapore", "nepal" to "Asia/Kathmandu",
        "australia" to "Australia/Sydney", "aest" to "Australia/Sydney", "canada" to "America/Toronto",
        "brazil" to "America/Sao_Paulo", "russia" to "Europe/Moscow",
    )

    // Every zone by its city, "Asia/Ho_Chi_Minh" as "ho chi minh".
    private val cities: Map<String, String> by lazy {
        ZoneId.getAvailableZoneIds().filter { '/' in it && !it.startsWith("Etc/") && !it.startsWith("SystemV/") }
            .associateBy { it.substringAfterLast('/').replace('_', ' ').lowercase() }
    }

    fun find(place: String, here: ZoneId): ZoneId? {
        val p = place.trim().lowercase()
        if (p == "here" || p == "local") return here
        val id = names[p] ?: cities[p] ?: return null
        return ZoneId.of(id)
    }
}
