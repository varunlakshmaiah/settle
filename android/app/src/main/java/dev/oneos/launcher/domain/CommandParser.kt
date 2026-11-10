package dev.oneos.launcher.domain

/** What a line typed into Type asks for, when it is a command and not a search (T-7). */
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

    fun parse(text: String): Command? {
        val line = text.trim().lowercase()
        when (line) {
            "torch" -> return Command.Torch
            "alarms" -> return Command.Alarms
            "today" -> return Command.Today
            "photos" -> return Command.Photos
            "settings" -> return Command.Settings
        }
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
        return null
    }
}
