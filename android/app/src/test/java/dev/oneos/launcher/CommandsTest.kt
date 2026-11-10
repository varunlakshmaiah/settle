package dev.oneos.launcher

import dev.oneos.launcher.domain.Agenda
import dev.oneos.launcher.domain.CalendarEvent
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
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
        assertEquals(Command.Timer(10), parse("timer 10"))
        assertEquals(Command.Timer(5), parse("  Timer 5 min "))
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

    @Test fun oneWordCommandsMustBeWhole() {
        assertEquals(Command.Torch, parse("torch"))
        assertEquals(Command.Alarms, parse("ALARMS"))
        assertEquals(Command.Today, parse("today"))
        assertEquals(Command.Photos, parse("photos"))
        assertEquals(Command.Settings, parse("settings"))
        assertNull(parse("tor"))
        assertNull(parse("photo"))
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
