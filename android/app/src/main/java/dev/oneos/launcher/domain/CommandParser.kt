package dev.oneos.launcher.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** A page of Android's own settings that a typed word can open. */
enum class SettingsPage {
    Wifi, Bluetooth, Battery, Display, Sound, Storage, Location, FlightMode, Apps, DateTime, Accessibility, Internet, Nfc, Volume,
    Hotspot, Vpn, Language, Keyboard, Sim, DataUsage, DefaultApps, Notifications, Security, Developer, About,
}

/** T-32: what a media key word asks the playing app to do. */
enum class MediaKey { Play, Pause, Next, Previous }

/** What a line typed into Type asks for, when it is a command and not a search (T-7, T-11 to T-14). */
sealed interface Command {
    /** [label] names the timer or alarm in the clock app (T-33). */
    data class Timer(val seconds: Int, val label: String = "") : Command
    data class Alarm(val hour: Int, val minute: Int, val label: String = "", val days: Set<DayOfWeek> = emptySet()) : Command

    /** T-33: the clock app's timers, where its stopwatch also is. */
    data object Timers : Command

    /** T-33: a new event for the calendar app to fill in. No [time] means all day. */
    data class NewEvent(val title: String, val date: LocalDate, val time: LocalTime?) : Command

    /** T-46 */
    data class Left(val chance: Chance) : Command
    data class Note(val words: String) : Command

    /** T-47: an app asked for by name. */
    data class Open(val app: String) : Command

    /** T-32 */
    data class Media(val key: MediaKey) : Command
    data class PlayFromSearch(val words: String) : Command

    /** T-31 */
    data object Dnd : Command
    data object Rotate : Command
    data class Brightness(val percent: Int) : Command

    /** T-27: emoji whose names start with these words. */
    data class Emoji(val words: String) : Command
    data class Call(val name: String) : Command
    /** [that]: "tell Priya that I am late" says "I am late". */
    data class Text(val name: String, val that: Boolean = false) : Command
    data object Torch : Command

    /** T-47: on or off as it was said, whatever it is now. */
    data class TorchTo(val on: Boolean) : Command
    data class DndTo(val on: Boolean) : Command
    data object Alarms : Command
    data object Today : Command

    /** T-40 */
    data object Tomorrow : Command
    data object Agenda : Command
    data object Photos : Command
    data object Settings : Command

    /** Lists the commands (T-16). */
    data object Help : Command

    /** A sum and its answer, such as "12*7" and "84". */
    data class Calculate(val sum: String, val answer: String) : Command

    data class Setting(val page: SettingsPage) : Command

    /** Words to hand to the phone's browser. The launcher itself never goes online. */
    data class WebSearch(val words: String) : Command

    /** A place to hand to the phone's maps app. */
    data class Map(val place: String) : Command

    /** "instagram 15": open the app whose name is [app] and start a timer for [minutes]. */
    data class Session(val app: String, val minutes: Int) : Command
}

/**
 * Turns typed text into a command, or null when it is not one. Pure Kotlin, no side effects:
 * nothing runs until the user chooses the row a command produces.
 *
 * A command is only recognised when it is complete. "tor" is a search; "torch" is the command.
 * Otherwise a half-typed app name could put a command on top, where Enter would run it.
 */
object CommandParser {

    // Hours (with minutes, "1h30" or "1 hour 20 min"), seconds, or minutes, which need no unit. Then a label.
    private const val LENGTH =
        """(?:(\d{1,2})\s*(?:h|hrs?|hours?)(?:(\d{1,2})|\s*(\d{1,2})\s*(?:m|mins?|minutes?))?""" +
            """|(\d{1,5})\s*(?:s|secs?|seconds?)|(\d{1,4})\s*(?:m|mins?|minutes?)?)(?:\s+(\S.*))?"""
    private val timer = Regex("timer\\s+$LENGTH")
    private val alarmIn = Regex("alarm\\s+in\\s+$LENGTH")
    private val alarm = Regex("""alarm\s+(\d{1,2})(?:[:.]?(\d{2}))?\s*(am|pm)?(?:\s+(\D.*))?""")
    private val person = Regex("""(call|text)\s+(\S.*)""")
    private val tell = Regex("""tell\s+(\S.* that \S.*)""")
    private val web = Regex("""(?:search|web|google)\s+(\S.*)""")
    private val map = Regex("""(?:map|navigate\s+to|navigate|directions\s+to)\s+(\S.*)""")
    private val event = Regex("""(?:event|add event|new event|meeting|remind me|reminder)\s+(\S.*)""")
    private val note = Regex("""note\s+(\S.*)""")
    private val open = Regex("""open\s+(\S.*)""")
    private val playSearch = Regex("""play\s+(\S.*)""")
    private val brightness = Regex("""brightness\s+(\d{1,3})\s*%?""")
    private val emoji = Regex("""(?::|emoji\s+)(\S.*)""")
    private val session = Regex("""(\S.*?)\s+(\d{1,3})\s*(?:m|min|mins|minutes?)?""")

    private val words: kotlin.collections.Map<String, Command> = mapOf(
        "torch" to Command.Torch,
        "torch on" to Command.TorchTo(true),
        "torch off" to Command.TorchTo(false),
        "dnd on" to Command.DndTo(true),
        "dnd off" to Command.DndTo(false),
        "alarms" to Command.Alarms,
        "today" to Command.Today,
        "tomorrow" to Command.Tomorrow,
        "agenda" to Command.Agenda,
        "photos" to Command.Photos,
        "settings" to Command.Settings,
        "help" to Command.Help,
        "?" to Command.Help,
        "commands" to Command.Help,
        "wifi" to Command.Setting(SettingsPage.Wifi),
        "wi-fi" to Command.Setting(SettingsPage.Wifi),
        "bluetooth" to Command.Setting(SettingsPage.Bluetooth),
        "battery" to Command.Setting(SettingsPage.Battery),
        "display" to Command.Setting(SettingsPage.Display),
        "brightness" to Command.Setting(SettingsPage.Display),
        "sound" to Command.Setting(SettingsPage.Sound),
        "storage" to Command.Setting(SettingsPage.Storage),
        "location" to Command.Setting(SettingsPage.Location),
        "gps" to Command.Setting(SettingsPage.Location),
        "flight mode" to Command.Setting(SettingsPage.FlightMode),
        "airplane mode" to Command.Setting(SettingsPage.FlightMode),
        "aeroplane mode" to Command.Setting(SettingsPage.FlightMode),
        "date" to Command.Setting(SettingsPage.DateTime),
        "accessibility" to Command.Setting(SettingsPage.Accessibility),
        "apps" to Command.Setting(SettingsPage.Apps),
        "internet" to Command.Setting(SettingsPage.Internet),
        "data" to Command.Setting(SettingsPage.Internet),
        "mobile data" to Command.Setting(SettingsPage.Internet),
        "nfc" to Command.Setting(SettingsPage.Nfc),
        "volume" to Command.Setting(SettingsPage.Volume),
        "hotspot" to Command.Setting(SettingsPage.Hotspot),
        "tethering" to Command.Setting(SettingsPage.Hotspot),
        "vpn" to Command.Setting(SettingsPage.Vpn),
        "language" to Command.Setting(SettingsPage.Language),
        "keyboard" to Command.Setting(SettingsPage.Keyboard),
        "sim" to Command.Setting(SettingsPage.Sim),
        "data usage" to Command.Setting(SettingsPage.DataUsage),
        "default apps" to Command.Setting(SettingsPage.DefaultApps),
        "notifications" to Command.Setting(SettingsPage.Notifications),
        "security" to Command.Setting(SettingsPage.Security),
        "developer" to Command.Setting(SettingsPage.Developer),
        "developer options" to Command.Setting(SettingsPage.Developer),
        "about" to Command.Setting(SettingsPage.About),
        "about phone" to Command.Setting(SettingsPage.About),
        "dnd" to Command.Dnd,
        "do not disturb" to Command.Dnd,
        "rotate" to Command.Rotate,
        "rotation" to Command.Rotate,
        "auto rotate" to Command.Rotate,
        "timers" to Command.Timers,
        "stopwatch" to Command.Timers,
        "play" to Command.Media(MediaKey.Play),
        "resume" to Command.Media(MediaKey.Play),
        "pause" to Command.Media(MediaKey.Pause),
        "stop music" to Command.Media(MediaKey.Pause),
        "next" to Command.Media(MediaKey.Next),
        "next song" to Command.Media(MediaKey.Next),
        "next track" to Command.Media(MediaKey.Next),
        "skip" to Command.Media(MediaKey.Next),
        "previous" to Command.Media(MediaKey.Previous),
        "prev" to Command.Media(MediaKey.Previous),
        "previous song" to Command.Media(MediaKey.Previous),
    )

    /** T-47: in plain words, or as a command. A request that means nothing as a command is an ordinary search. */
    fun parse(text: String, now: ZonedDateTime = ZonedDateTime.now()): Command? =
        (HindiWords.command(text) ?: PlainWords.command(text))?.let { exact(it, now) } ?: exact(text, now)

    /** [text] as a typed command, and not in plain words. */
    internal fun exact(text: String, now: ZonedDateTime): Command? = read(whole(text), now)

    private const val H = "(?:h|hrs?|hours?)"
    private const val M = "(?:m|mins?|minutes?)"
    private const val S = "(?:s|secs?|seconds?)"
    private const val OF = """\s*(timer|alarm\s+in)\s+"""
    private const val REST = """(\s+.*)?"""

    // Each from the start, so that a label is left as it was typed.
    private val hoursMinutes = Regex("""$OF(\d{1,2})\s*$H\s*(?:and\s+)?(\d{1,2})\s*$M(?:\s*(?:and\s+)?(\d{1,2})\s*$S)?$REST""", RegexOption.IGNORE_CASE)
    private val hoursBare = Regex("""$OF(\d{1,2})\s*$H\s+(?:and\s+)?(\d{1,2})\s*""", RegexOption.IGNORE_CASE)
    private val minutesSeconds = Regex("""$OF(\d{1,4})\s*$M\s*(?:and\s+)?(\d{1,2})\s*$S$REST""", RegexOption.IGNORE_CASE)

    /** A timer's or an alarm's words as one: "1 hour and 30 minutes" is so many seconds, and "7 p.m." is "7 pm". */
    private fun whole(text: String): String {
        hoursMinutes.matchEntire(text)?.let { m -> val (of, h, min, sec, rest) = m.destructured; return "$of ${h.toInt() * 3600 + min.toInt() * 60 + (sec.toIntOrNull() ?: 0)}s$rest" }
        hoursBare.matchEntire(text)?.let { m -> val (of, h, min) = m.destructured; return "$of ${h.toInt() * 3600 + min.toInt() * 60}s" }
        minutesSeconds.matchEntire(text)?.let { m -> val (of, min, sec, rest) = m.destructured; return "$of ${min.toInt() * 60 + sec.toInt()}s$rest" }
        return if (text.trimStart().startsWith("alarm ", ignoreCase = true)) text.replace(Regex("""\b([ap])\.\s?m\.?""", RegexOption.IGNORE_CASE), "$1m") else text
    }

    private fun read(text: String, now: ZonedDateTime): Command? {
        // Letter by letter: "İ" lower-cased as a string becomes two, and then [label] would cut in the wrong place.
        val line = tidy(text).map(Char::lowercaseChar).joinToString("")
        words[line]?.let { return it }
        emoji.matchEntire(line)?.let { return Command.Emoji(it.groupValues[1]) }
        timer.matchEntire(line)?.let { match ->
            return seconds(match)?.let { Command.Timer(it, label(text, match.groups[6])) }
        }
        alarmIn.matchEntire(line)?.let { match ->
            // An alarm rings on a whole minute. Rounded up, so it is never sooner than asked.
            // A whole day away would ring today, since an alarm has no date.
            val at = now.plusSeconds((seconds(match)?.takeIf { it <= 24 * 3600 - 60 } ?: return null) + 59L)
            return Command.Alarm(at.hour, at.minute, label(text, match.groups[6]))
        }
        alarm.matchEntire(line)?.let { match ->
            val (hourText, minuteText, half) = match.destructured
            val (days, label) = days(label(text, match.groups[4]))
            val minute = minuteText.ifEmpty { "0" }.toInt()
            var hour = hourText.toInt()
            if (half.isNotEmpty()) {
                if (hour !in 1..12) return null
                hour = hour % 12 + if (half == "pm") 12 else 0
            }
            if (hour !in 0..23 || minute !in 0..59) return null
            // An alarm has no date: the clock rings it the next time it comes round.
            if (half.isEmpty() && label.lowercase().substringAfter("tomorrow ") in setOf("morning", "afternoon", "evening", "night")) return null
            if (label.substringBefore(' ').lowercase() == "tomorrow") return if (LocalTime.of(hour, minute) > now.toLocalTime()) null else Command.Alarm(hour, minute, label.substringAfter(' ', ""), days)
            return Command.Alarm(hour, minute, label, days)
        }
        person.matchEntire(line)?.let { match ->
            val name = match.groupValues[2].trim()
            return if (match.groupValues[1] == "call") Command.Call(name) else Command.Text(name)
        }
        tell.matchEntire(line)?.let { return Command.Text(it.groupValues[1].trim(), that = true) }
        web.matchEntire(line)?.let { return Command.WebSearch(it.groupValues[1].trim()) }
        map.matchEntire(line)?.let { return Command.Map(it.groupValues[1].trim()) }
        brightness.matchEntire(line)?.let { match ->
            val percent = match.groupValues[1].toInt()
            return if (percent in 0..100) Command.Brightness(percent) else null
        }
        open.matchEntire(line)?.let { return Command.Open(it.groupValues[1]) }
        Chance.parse(tidy(text))?.let { return Command.Left(it) }
        note.matchEntire(line)?.let { return Command.Note(label(text, it.groups[1])) }
        event.matchEntire(line)?.let { match -> return newEvent(label(text, match.groups[1]), now) }
        playSearch.matchEntire(line)?.let { return Command.PlayFromSearch(label(text, it.groups[1])) }
        // T-22 to T-26 before plain sums, so "2400 + 15%" adds fifteen per cent rather than 0.15.
        Answers.answer(text, now)?.let { return Command.Calculate(text.trim(), it) }
        Calculator.evaluate(text)?.let { return Command.Calculate(text.trim(), it) }
        session.matchEntire(line)?.let { match ->
            val minutes = match.groupValues[2].toInt()
            // Up to three hours. "office 365" is a search, not a six-hour session.
            return if (minutes in 1..180) Command.Session(match.groupValues[1].trim(), minutes) else null
        }
        return null
    }

    /** The length [LENGTH] matched, up to a day, or null. */
    private fun seconds(match: MatchResult): Int? {
        fun number(group: Int) = match.groupValues[group].toIntOrNull() ?: 0
        return (number(1) * 3600 + (number(2) + number(3) + number(5)) * 60 + number(4)).takeIf { it in 1..24 * 3600 }
    }

    /** T-37: the days an alarm's words start with, and the words left over for its label. */
    private fun days(words: String): Pair<Set<DayOfWeek>, String> {
        val days = sortedSetOf<DayOfWeek>()
        val parts = words.split(' ', ',').filter { it.isNotEmpty() }
        var every = false
        val rest = parts.dropWhile { part ->
            val word = part.lowercase()
            val named = when (if (every) "every $word" else word) {
                "daily", "everyday", "every day" -> DayOfWeek.entries
                "weekdays", "every weekday" -> DayOfWeek.entries.take(5)
                "weekends", "every weekend" -> DayOfWeek.entries.drop(5)
                else -> DayOfWeek.entries.filter { day ->
                    val name = day.name.lowercase()
                    word == name || word == name.take(3) || word == name + "s"
                }
            }
            days += named
            every = word == "every"
            named.isNotEmpty() || word in setOf("on", "every", "and")
        }
        // "alarm 6:30 on the dot" names no day, so its words are all label.
        return if (days.isEmpty()) emptySet<DayOfWeek>() to words else days to rest.joinToString(" ")
    }

    private fun tidy(text: String) = text.trim().replace(Regex("\\s+"), " ")

    // The words as typed, not lower-cased: a label or a title keeps its capitals.
    private fun label(text: String, group: MatchGroup?): String {
        if (group == null) return ""
        return tidy(text).substring(group.range).trim()
    }

    private val later = Regex("""(.+?) in (\d{1,3}) ?(m|mins?|minutes?|h|hrs?|hours?)""", RegexOption.IGNORE_CASE)

    /** "lunch fri 1pm": the time and day come off the end, in either order, and the rest is the title. */
    private fun newEvent(words: String, now: ZonedDateTime): Command? {
        later.matchEntire(words)?.let { m ->
            val n = m.groupValues[2].toLong()
            val at = (if (m.groupValues[3].startsWith("h", ignoreCase = true)) now.plusHours(n) else now.plusMinutes(n)).truncatedTo(java.time.temporal.ChronoUnit.MINUTES)
            return Command.NewEvent(m.groupValues[1].trim(), at.toLocalDate(), at.toLocalTime())
        }
        val today = now.toLocalDate()
        var parts = words.split(' ')
        fun tryEnd(n: Int, read: (String) -> Boolean): Boolean {
            if (parts.size <= n) return false
            if (!read(parts.takeLast(n).joinToString(" "))) return false
            parts = parts.dropLast(n)
            return true
        }
        var time: LocalTime? = null
        fun timeOff(sure: Boolean = false) {
            // "10.50" beside a day is an amount as often as a time.
            fun read(t: String) = Dates.time(t)?.takeIf { !sure || ':' in t || parts.getOrNull(parts.size - 2)?.lowercase() == "at" || t.lowercase().trim().let { w -> w.endsWith("am") || w.endsWith("pm") } }
            tryEnd(2) { t -> read(t)?.also { time = it } != null } || tryEnd(1) { t -> read(t)?.also { time = it } != null }
            if (parts.lastOrNull()?.lowercase() == "at") parts = parts.dropLast(1)
        }
        timeOff()
        var date: LocalDate? = null
        for (n in 3 downTo 1) if (tryEnd(n) { t -> Dates.parse(t, today)?.also { date = it } != null }) break
        if (parts.lastOrNull()?.lowercase() in setOf("on", "at")) parts = parts.dropLast(1)
        if (time == null && date != null) timeOff(sure = true)
        val title = parts.joinToString(" ").trim()
        // Nobody asks to be reminded of what has been.
        val day = date ?: if (time?.let { it <= now.toLocalTime() } == true) today.plusDays(1) else today
        return if (title.isEmpty()) null else Command.NewEvent(title, day, time)
    }
}
