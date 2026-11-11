package dev.oneos.launcher.domain

/** A page of Android's own settings that a typed word can open. */
enum class SettingsPage { Wifi, Bluetooth, Battery, Display, Sound, Storage, Location, FlightMode, Apps, DateTime, Accessibility }

/** What a line typed into Type asks for, when it is a command and not a search (T-7, T-11 to T-14). */
sealed interface Command {
    data class Timer(val minutes: Int) : Command
    data class Alarm(val hour: Int, val minute: Int) : Command
    data class Call(val name: String) : Command
    data class Text(val name: String) : Command
    data object Torch : Command
    data object Alarms : Command
    data object Today : Command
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

    private val timer = Regex("""timer\s+(\d{1,4})\s*(?:m|min|mins|minutes?)?""")
    private val alarm = Regex("""alarm\s+(\d{1,2})(?:[:.]?(\d{2}))?\s*(am|pm)?""")
    private val person = Regex("""(call|text)\s+(\S.*)""")
    private val web = Regex("""(?:search|web|google)\s+(\S.*)""")
    private val map = Regex("""(?:map|navigate\s+to|navigate|directions\s+to)\s+(\S.*)""")
    private val session = Regex("""(\S.*?)\s+(\d{1,3})\s*(?:m|min|mins|minutes?)?""")

    private val words: kotlin.collections.Map<String, Command> = mapOf(
        "torch" to Command.Torch,
        "alarms" to Command.Alarms,
        "today" to Command.Today,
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
    )

    fun parse(text: String): Command? {
        val line = text.trim().lowercase()
        words[line]?.let { return it }
        timer.matchEntire(line)?.let { match ->
            val minutes = match.groupValues[1].toInt()
            return if (minutes in 1..24 * 60) Command.Timer(minutes) else null
        }
        alarm.matchEntire(line)?.let { match ->
            val (hourText, minuteText, half) = match.destructured
            val minute = minuteText.ifEmpty { "0" }.toInt()
            var hour = hourText.toInt()
            if (half.isNotEmpty()) {
                if (hour !in 1..12) return null
                hour = hour % 12 + if (half == "pm") 12 else 0
            }
            return if (hour in 0..23 && minute in 0..59) Command.Alarm(hour, minute) else null
        }
        person.matchEntire(line)?.let { match ->
            val name = match.groupValues[2].trim()
            return if (match.groupValues[1] == "call") Command.Call(name) else Command.Text(name)
        }
        web.matchEntire(line)?.let { return Command.WebSearch(it.groupValues[1].trim()) }
        map.matchEntire(line)?.let { return Command.Map(it.groupValues[1].trim()) }
        Calculator.evaluate(text)?.let { return Command.Calculate(text.trim(), it) }
        session.matchEntire(line)?.let { match ->
            val minutes = match.groupValues[2].toInt()
            // Up to three hours. "office 365" is a search, not a six-hour session.
            return if (minutes in 1..180) Command.Session(match.groupValues[1].trim(), minutes) else null
        }
        return null
    }
}
