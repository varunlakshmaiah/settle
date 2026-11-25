package dev.oneos.launcher

import android.content.ComponentName
import android.os.Parcel
import android.os.UserHandle
import dev.oneos.launcher.data.App
import dev.oneos.launcher.domain.*
import dev.oneos.launcher.ui.type.Action
import dev.oneos.launcher.ui.type.TypeResult
import dev.oneos.launcher.ui.type.typeResults
import java.time.LocalDate
import java.time.LocalTime
import java.time.MonthDay
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Faults a second audit found on the night of 2026-11-26. */
class NightAudit1Test {
    private val now = ZonedDateTime.of(2026, 11, 26, 14, 15, 0, 0, ZoneId.of("Asia/Kolkata"))
    private fun parse(t: String) = CommandParser.parse(t, now)
    private fun app(name: String) = App(name, ComponentName("made.up", name), UserHandle(null as Parcel?))
    private fun top(q: String) = typeResults(q, listOf("Google Pay", "Google Maps", "Web WhatsApp", "Notepad").map(::app), emptyMap(), emptyList(), emptyList(), false, now.toInstant().toEpochMilli()).first()

    @Test fun `an app whose name is the line comes before a search`() {
        for (q in listOf("google pay", "google maps", "web whatsapp")) assertTrue(q, top(q) is TypeResult.Installed)
        assertEquals(Action.SearchWeb("cats"), (top("google cats") as TypeResult.Run).action)
    }

    @Test fun `a length in two parts`() {
        assertEquals(Command.Timer(90), parse("timer 1 min 30 sec"))
        assertEquals(Command.Timer(5400), parse("timer 1 hour 30"))
        assertEquals(Command.Timer(5400), parse("timer 1h 30"))
        assertEquals(Command.Timer(5400), parse("timer 1 hour and 30 minutes"))
        assertEquals(Command.Timer(90), parse("टाइमर 1 मिनट 30 सेकंड"))
        assertEquals(Command.Timer(630), parse("set a timer for 10 min 30 sec"))
        assertEquals(Command.Timer(3930), parse("timer 1 hour 5 minutes 30 seconds"))
        assertEquals(Command.Timer(3930), parse("timer 1h 5m 30s"))
        assertEquals(Command.Timer(1200, "walk 2 hours 30"), parse("timer 20 walk 2 hours 30"))
        assertEquals(Command.Alarm(15, 20, "call"), parse("alarm in 1 hour and 5 minutes call"))
        assertEquals(Command.Timer(600, "eggs"), parse("timer 10 eggs"))
    }

    @Test fun `a per cent of what is before it`() {
        fun sum(t: String) = Calculator.evaluate(t)
        assertEquals("165", sum("100+50+10%"))
        assertEquals("165", sum("(100+50)+10%"))
        assertEquals("14160", sum("1000*12+18%"))
        assertEquals("2052", sum("2400-10%-5%"))
        assertEquals("36", sum("240*15%"))
    }

    @Test fun `a number with dashes is copied and not worked out`() {
        for (n in listOf("50000-12345", "1800-1500")) assertTrue(n, (top(n) as TypeResult.Run).action is Action.CopyAnswer)
        for (n in listOf("080-12345678", "022-2754-1234", "98765-43210", "1800-123-4567", "91-9876543210", "1860-2662666")) assertTrue(n, (top(n) as TypeResult.Run).action is Action.CopyNumber)
        assertTrue((top("500-200") as TypeResult.Run).action is Action.CopyAnswer)
    }

    private fun event(title: String, d: Int, h: Int? = null, m: Int = 0) = Command.NewEvent(title, LocalDate.of(2026, 11, d), h?.let { LocalTime.of(it, m) })

    @Test fun `the time a reminder was asked for`() {
        assertEquals(event("take medicine", 26, 14, 35), parse("remind me to take medicine in 20 minutes"))
        assertEquals(event("take medicine", 26, 14, 35), parse("remind me in 20 minutes to take medicine"))
        assertEquals(event("call mom", 26, 17), parse("remind me at 5pm to call mom"))
        assertEquals(event("call mom", 27), parse("remind me tomorrow to call mom"))
        assertEquals(event("meeting", 27, 17), parse("event meeting 5pm tomorrow"))
        assertEquals("already past today", event("call mom", 27, 9), parse("remind me to call mom at 9am"))
        assertEquals(event("gym", 27, 6), parse("event gym 6am"))
        assertEquals(event("leave", 26, 18, 45), parse("remind me at 6:45pm to leave"))
        assertEquals(event("call mom", 27, 17), parse("remind me at 5pm tomorrow to call mom"))
        assertEquals(event("call mom", 27, 17), parse("remind me at 5pm on friday to call mom"))
        assertEquals(event("lunch", 27, 13, 30), parse("event lunch at 13.30 tomorrow"))
        assertEquals("an amount is not a time", "pay 10.50", (parse("event pay 10.50 tomorrow") as Command.NewEvent).title)
        assertEquals("a day that was said is kept", event("gym", 26, 6), parse("event gym today 6am"))
    }

    @Test fun `the half of the day an alarm was asked for`() {
        assertEquals(Command.Alarm(19, 0), parse("alarm 7 p.m."))
        assertEquals(Command.Alarm(19, 0), parse("alarm 7 in the evening"))
        assertEquals(Command.Alarm(19, 0), parse("alarm 7 evening"))
        assertNull("it would ring today", parse("alarm 6 pm tomorrow"))
        assertNull(parse("alarm 3pm tomorrow gym"))
        assertNull(parse("alarm 7 tomorrow evening"))
        assertTrue(parse("alarm 7 sunset evening").let { it !is Command.Alarm || it.hour == 7 })
        assertEquals(Command.Alarm(19, 0, "", setOf(java.time.DayOfWeek.SATURDAY)), parse("alarm 7 sat evening"))
        assertEquals(Command.Alarm(6, 0), parse("alarm 6 am tomorrow"))
        assertEquals(Command.Alarm(5, 0), parse("wake me at 5 at night"))
        assertEquals(Command.Alarm(5, 0), parse("रात 5 बजे का अलार्म"))
    }

    @Test fun `a refused event makes room for the next`() {
        val a = CalendarEvent(1, "A", 1_000, 2_000, false)
        val b = CalendarEvent(2, "B", 1_500, 2_500, false)
        assertEquals(listOf(a, b), Agenda.upNext(listOf(b, a), 500, 10_000))
        assertEquals(RestCard.NextEvent(b), RestCardRanker.pick(emptyList(), listOf(a, b), null, setOf(RestCard.NextEvent(a))))
    }

    @Test fun `a birthday without its zeros`() {
        assertEquals(MonthDay.of(1, 5), Birthdays.day("1990-1-5"))
        assertTrue(Birthdays.isToday("1990-1-5", LocalDate.of(2026, 1, 5)))
        assertNull(Birthdays.day("26/11/1990"))
    }
}
