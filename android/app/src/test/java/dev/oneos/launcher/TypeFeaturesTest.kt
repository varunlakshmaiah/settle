package dev.oneos.launcher

import org.junit.Assert.assertTrue
import dev.oneos.launcher.ui.type.typeResults
import dev.oneos.launcher.ui.type.key
import dev.oneos.launcher.ui.type.TypeResult
import dev.oneos.launcher.ui.type.TypeExtras
import dev.oneos.launcher.ui.type.AppGroup
import dev.oneos.launcher.ui.type.Action
import android.os.UserHandle
import android.os.Parcel
import android.content.ComponentName
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.data.App
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.CalendarEvent
import dev.oneos.launcher.domain.daysText
import java.time.LocalDateTime
import java.time.DayOfWeek
import dev.oneos.launcher.domain.Answers
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

/** T-37 to T-43. */
class TypeFeaturesTest {

    private val now = ZonedDateTime.of(2026, 11, 25, 10, 0, 40, 0, ZoneId.of("Asia/Kolkata"))
    private fun parse(text: String) = CommandParser.parse(text, now)
    private fun answer(text: String) = Answers.answer(text, now)

    @Test fun `an alarm some time from now is never sooner`() {
        assertEquals(Command.Alarm(10, 21), parse("alarm in 20 min"))
        assertEquals(Command.Alarm(11, 31, "Bus"), parse("alarm in 1h30 Bus"))
        assertEquals(Command.Alarm(0, 1), parse("alarm in 14 hours"))
    }

    @Test fun `an alarm repeats on the days it names`() {
        assertEquals(Command.Alarm(6, 30, "", DayOfWeek.entries.take(5).toSet()), parse("alarm 6:30 weekdays"))
        assertEquals(Command.Alarm(6, 30, "Gym", setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)), parse("alarm 6:30 mon, wed Gym"))
        assertEquals(Command.Alarm(18, 0, "", setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY)), parse("alarm 6pm every tuesday and fri"))
        assertEquals(Command.Alarm(7, 0, "on the dot"), parse("alarm 7 on the dot"))
        assertEquals(Command.Alarm(7, 0, "monkey"), parse("alarm 7 monkey"))
        assertEquals("every day", daysText(DayOfWeek.entries.toSet()))
        assertEquals("Mon, Wed", daysText(setOf(DayOfWeek.WEDNESDAY, DayOfWeek.MONDAY)))
    }

    @Test fun `more units`() {
        assertEquals("29.0075 psi", answer("2 bar in psi"))
        assertEquals("836.8 kj", answer("200 kcal in kj"))
        assertEquals("180 deg", answer("3.14159265 rad in deg"))
        assertEquals("12.7543 kmpl", answer("30 mpg in kmpl"))
        assertEquals("5 l/100km", answer("20 kmpl in l/100km"))
    }

    @Test fun `an age is counted from a birthday`() {
        assertEquals("36 years, 8 months, 13 days", answer("age 12 mar 1990"))
        assertEquals("1 year, 0 months, 1 day", answer("age 24 nov 2025"))
        assertEquals(null, answer("age 12 mar 2030"))
    }

    private fun app(name: String, installed: Long = 0) = App(name, ComponentName("made.up", name), UserHandle(null as Parcel?), installed)
    private val people = listOf(Person("Asha Rao", listOf("+91 55501 00001")), Person("Ben", listOf("5550100002")))
    private val zone = ZoneId.systemDefault()
    private fun at(day: Int, hour: Int) = LocalDateTime.of(2026, 11, day, hour, 0).atZone(zone).toInstant().toEpochMilli()

    private fun results(q: String, apps: List<App> = emptyList(), events: List<CalendarEvent> = emptyList(), extras: TypeExtras = TypeExtras(), counts: Map<String, Int> = emptyMap()) =
        typeResults(q, apps, counts, people, events, torchOn = false, now = at(25, 10), extras = extras)

    @Test fun `typed digits find whose number it is, under the rows that copy, call and text`() {
        val rows = results("00001")
        assertEquals(Action.CopyNumber("00001"), (rows.first() as TypeResult.Run).action)
        assertEquals(listOf("Asha Rao"), rows.filterIsInstance<TypeResult.Contact>().map { it.person.name })
    }

    @Test fun `calling someone with several numbers offers each, the one used most first`() {
        val two = Person("Dana", listOf("5550100021", "5550100022"))
        fun calls(extras: TypeExtras) = typeResults("call dana", emptyList(), emptyMap(), listOf(two), emptyList(), torchOn = false, now = 0, extras = extras)
            .filterIsInstance<TypeResult.Run>().map { (it.action as Action.CallPerson).number }
        assertEquals(listOf("5550100021", "5550100022"), calls(TypeExtras()))
        assertEquals(listOf("5550100022", "5550100021"), calls(TypeExtras(contactWeight = mapOf("5550100022" to 2))))
    }

    @Test fun `tomorrow and the agenda list the right days`() {
        val events = listOf(
            CalendarEvent(1, "Today", at(25, 15), at(25, 16), false),
            CalendarEvent(2, "Tomorrow", at(26, 9), at(26, 10), false),
            CalendarEvent(3, "Both", at(25, 23), at(26, 1), false),
            CalendarEvent(4, "Too far", at(2 + 30 - 2, 9) + 5L * 24 * 3600 * 1000, at(30, 10) + 5L * 24 * 3600 * 1000, false),
        )
        fun ids(q: String) = results(q, events = events).filterIsInstance<TypeResult.Happening>().map { it.event.id }
        assertEquals(listOf(3L, 2L), ids("tomorrow"))
        assertEquals(listOf(1L, 3L, 3L, 2L), ids("agenda"))
        val rows = results("agenda", events = events)
        assertEquals("one event on two days is two rows", rows.size, rows.map { it.key() }.distinct().size)
    }

    @Test fun `a new app shows first until it is opened or a day old`() {
        val apps = listOf(app("Aa"), app("New", at(25, 9)), app("Old", at(23, 9)))
        val rows = results("", apps)
        assertEquals("New" to AppGroup.New, (rows.first() as TypeResult.Installed).let { it.app.name to it.group })
        assertEquals(listOf("Aa", "New", "Old"), rows.filterIsInstance<TypeResult.Installed>().filter { it.group == AppGroup.All }.map { it.app.name })
        assertEquals(1, rows.count { (it as TypeResult.Installed).group == AppGroup.New })
        assertTrue(results("", apps, counts = mapOf(apps[1].key to 1)).none { (it as TypeResult.Installed).group == AppGroup.New })
    }

    @Test fun `a hidden app is out of the list and still found by name`() {
        val apps = listOf(app("Secret"))
        val extras = TypeExtras(hidden = setOf(apps[0].key))
        assertTrue(results("", apps, extras = extras).isEmpty())
        assertEquals("Secret", (results("secr", apps, extras = extras).first() as TypeResult.Installed).app.name)
    }

    @Test fun `a theme's name offers to switch, after an app of that name`() {
        assertEquals(Action.SetTheme(ThemeName.Mono), (results("mono").first() as TypeResult.Run).action)
        val rows = results("clear", listOf(app("Clear Sky")))
        assertEquals("Clear Sky", (rows.first() as TypeResult.Installed).app.name)
        assertEquals(Action.SetTheme(ThemeName.Clear), (rows.last() as TypeResult.Run).action)
        assertTrue(results("mon").none { it is TypeResult.Run })
        // "clear" is in Calendar, letter by letter. A loose match does not go in front of the exact name.
        assertEquals(Action.SetTheme(ThemeName.Clear), (results("clear", listOf(app("Calendar"))).first() as TypeResult.Run).action)
    }
}
