package dev.oneos.launcher

import dev.oneos.launcher.domain.Agenda
import dev.oneos.launcher.domain.CalendarEvent
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.data.Usage
import dev.oneos.launcher.domain.CommandParser
import dev.oneos.launcher.domain.Search
import dev.oneos.launcher.domain.SettingsPage
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CommandsTest {

    private fun parse(text: String) = CommandParser.parse(text)

    @Test fun timerTakesMinutes() {
        assertEquals(Command.Timer(600), parse("timer 10"))
        assertEquals(Command.Timer(300), parse("  Timer 5 min "))
        assertNull(parse("timer"))
        assertNull(parse("timer 0"))
        assertNull(parse("timer 5000"))
        assertNull(parse("timer ten"))
    }

    @Test fun alarmTakesATimeOfDay() {
        assertEquals(Command.Alarm(6, 30), parse("alarm 6:30"))
        assertEquals(Command.Alarm(6, 30), parse("alarm 6.30"))
        assertEquals(Command.Alarm(18, 5), parse("alarm 1805"))
        assertEquals(Command.Alarm(7, 0), parse("alarm 7"))
        assertEquals(Command.Alarm(18, 30), parse("alarm 6:30pm"))
        assertEquals(Command.Alarm(0, 15), parse("alarm 12:15 am"))
        assertEquals(Command.Alarm(12, 0), parse("alarm 12 pm"))
    }

    @Test fun impossibleTimesAreNotCommands() {
        assertNull(parse("alarm 25:00"))
        assertNull(parse("alarm 6:75"))
        assertNull(parse("alarm 13pm"))
    }

    @Test fun callAndTextTakeAName() {
        assertEquals(Command.Call("asha rao"), parse("call Asha Rao"))
        assertEquals(Command.Text("ben"), parse("text ben"))
        assertNull(parse("call"))
        assertNull(parse("call  "))
    }

    @Test fun helpListsTheCommands() {
        assertEquals(Command.Help, parse("help"))
        assertEquals(Command.Help, parse(" ? "))
        assertEquals(null, parse("hel"))
    }

    @Test fun oneWordCommandsMustBeWhole() {
        assertEquals(Command.Torch, parse("torch"))
        assertEquals(Command.Alarms, parse("ALARMS"))
        assertEquals(Command.Today, parse("today"))
        assertEquals(Command.Photos, parse("photos"))
        assertEquals(Command.Settings, parse("settings"))
        assertNull(parse("tor"))
        assertNull(parse("photo"))
    }

    @Test fun sumsSettingsAndHandOffs() {
        assertEquals(Command.Calculate("12*7", "84"), parse("12*7"))
        assertEquals(Command.Setting(SettingsPage.Wifi), parse("wifi"))
        assertEquals(Command.Setting(SettingsPage.FlightMode), parse("Flight mode"))
        assertEquals(Command.Setting(SettingsPage.Apps), parse("apps"))
        assertEquals(Command.WebSearch("train times to mysuru"), parse("search train times to Mysuru"))
        assertEquals(Command.Map("city market"), parse("map city market"))
        assertEquals(Command.Map("city market"), parse("navigate to city market"))
        assertNull(parse("search"))
        assertNull(parse("wif"))
    }

    @Test fun anAppNameAndMinutesIsATimedSession() {
        assertEquals(Command.Session("instagram", 15), parse("instagram 15"))
        assertEquals(Command.Session("you tube", 20), parse("you tube 20 min"))
        // Not sessions: too long, or one of the other commands.
        assertNull(parse("office 365"))
        assertEquals(Command.Timer(600), parse("timer 10"))
        assertEquals(Command.Alarm(7, 0), parse("alarm 7"))
        assertEquals(Command.Call("911"), parse("call 911"))
    }

    @Test fun usageCountsFadeAndFeedTheOftenOpenedList() {
        var counts = emptyMap<String, Int>()
        repeat(100) { counts = Usage.afterOpening(counts, "a") }
        counts = Usage.afterOpening(counts, "b")
        assertEquals(mapOf("a" to 100, "b" to 1), counts)
        // One more open of "a" passes the ceiling: everything halves, and "b" drops out.
        assertEquals(mapOf("a" to 50), Usage.afterOpening(counts, "a"))
        val opens = mapOf("mail" to 9, "maps" to 4, "clock" to 2, "music" to 3)
        assertEquals(listOf("mail", "maps", "music"), Usage.often(opens.keys.toList(), { opens.getValue(it) }))
    }

    @Test fun amongEqualMatchesTheMostOpenedComesFirst() {
        val apps = listOf("Calculator", "Calendar", "Camera", "Chrome")
        val opens = mapOf("Chrome" to 12, "Camera" to 3)
        assertEquals(listOf("Chrome", "Camera", "Calculator", "Calendar"), Search.rank("c", apps, { opens[it] ?: 0 }) { it })
        // With nothing typed the order stays alphabetical, whatever the counts.
        assertEquals(apps, Search.rank("", apps, { opens[it] ?: 0 }) { it })
    }

    @Test fun ordinarySearchesAreNotCommands() {
        assertNull(parse(""))
        assertNull(parse("calculator"))
        assertNull(parse("timer app"))
        assertNull(parse("alarmy"))
    }

    private val zone = ZoneId.of("Asia/Kolkata")
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        LocalDateTime.of(2026, 11, day, hour, minute).atZone(zone).toInstant().toEpochMilli()
    private fun allDay(id: Long, day: Int, days: Long = 1): CalendarEvent {
        val start = LocalDate.of(2026, 11, day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        return CalendarEvent(id, "all day $id", start, start + days * 24 * 60 * 60 * 1000, allDay = true)
    }
    private fun timed(id: Long, begin: Long, end: Long) = CalendarEvent(id, "event $id", begin, end, allDay = false)

    @Test fun todayHasAllDayFirstThenByStartAndNothingFromOtherDays() {
        val events = listOf(
            timed(1, at(11, 15), at(11, 16)),
            timed(2, at(11, 9), at(11, 10)),
            timed(3, at(12, 9), at(12, 10)),
            timed(4, at(10, 23), at(11, 1)), // runs past midnight into today
            allDay(5, 11),
            allDay(6, 12),
            allDay(7, 10, days = 2), // yesterday and today
        )
        assertEquals(listOf(7L, 5L, 4L, 2L, 1L), Agenda.today(events, at(11, 12), zone).map { it.id })
    }

    @Test fun nextEventIsTheSoonestTimedOneThatStartsWithinTheWindow() {
        val twoHours = 2L * 60 * 60 * 1000
        val events = listOf(allDay(1, 11), timed(2, at(11, 11), at(11, 13)), timed(3, at(11, 13, 30), at(11, 14)), timed(4, at(11, 13), at(11, 14)))
        assertEquals(4L, Agenda.next(events, at(11, 12), twoHours)?.id)
        assertNull(Agenda.next(events, at(11, 8), twoHours))
        assertNull(Agenda.next(emptyList(), at(11, 12), twoHours))
    }
}
