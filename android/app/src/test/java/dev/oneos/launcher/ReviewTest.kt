package dev.oneos.launcher

import dev.oneos.launcher.domain.SmsStatus
import dev.oneos.launcher.domain.Sms
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Event
import dev.oneos.launcher.domain.CallType
import dev.oneos.launcher.domain.Call
import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.SettingsFile
import dev.oneos.launcher.domain.Calculator
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Faults an independent review found in 0.8.0. Each failed before its fix. */
class ReviewTest {

    private val now = ZonedDateTime.of(2026, 11, 25, 10, 0, 30, 0, ZoneId.of("Asia/Kolkata"))
    private fun parse(text: String) = CommandParser.parse(text, now)

    @Test fun `every day, weekday and weekend repeat`() {
        assertEquals(Command.Alarm(6, 30, "", DayOfWeek.entries.toSet()), parse("alarm 6:30 every day"))
        assertEquals(Command.Alarm(6, 30, "Gym", DayOfWeek.entries.take(5).toSet()), parse("alarm 6:30 every weekday Gym"))
        assertEquals(Command.Alarm(8, 0, "", DayOfWeek.entries.drop(5).toSet()), parse("alarm 8 every weekend"))
        assertEquals("a day on its own is a label", Command.Alarm(8, 0, "day trip"), parse("alarm 8 day trip"))
    }

    @Test fun `an alarm a whole day away is not set, since it would ring today`() {
        assertNull((parse("alarm in 24h") as? Command.Alarm))
        assertNotNull(parse("alarm in 23h"))
    }

    @Test(timeout = 4000) fun `powers that hide their size behind a division have no answer`() {
        assertNull(Calculator.evaluate("((((10^64/1)^64/1)^64/1)^64/1)^64"))
        assertNull(Calculator.evaluate("((0.1^64)^64)^64"))
        assertEquals("1" + "0".repeat(64), Calculator.evaluate("10^64"))
        assertEquals("0.000001", Calculator.evaluate("0.1^6"))
    }

    @Test fun `a person's page uses a number of theirs and no one else's`() {
        val ben = Person("Ben", listOf("5550100002", "5550100003"))
        val ashas = listOf(Event.Text(Sms("5550100001", 5, "hello", SmsStatus.Received)))
        assertEquals("5550100002", People.lastUsed(ben, ashas))
        assertEquals("5550100002", People.lastUsed(ben, emptyList()))
        val bens = listOf(Event.Rang(Call("+91 55501 00003", 1, CallType.Incoming, 0)), ashas[0])
        assertEquals("as the contact has it", "5550100003", People.lastUsed(ben, bens))
    }

    @Test fun `reading a file keeps the text that is here`() {
        val file = SettingsFile.write(Settings(snippets = mapOf("Address" to "old", "Other" to "new"), links = mapOf("gh" to "old"), aliases = mapOf("t" to "old")))
        val after = SettingsFile.read(file, Settings(snippets = mapOf("Address" to "mine"), links = mapOf("gh" to "mine"), aliases = mapOf("t" to "mine")))!!
        assertEquals(mapOf("Address" to "mine", "Other" to "new"), after.snippets)
        assertEquals("mine", after.links["gh"])
        assertEquals("mine", after.aliases["t"])
    }

    @Test fun `a file cannot give rest itself an app`() {
        val after = SettingsFile.read("settle=1\nswipe.Rest=a/b\\#0\nswipe.Camera=a/b\\#0", Settings())!!
        assertEquals(setOf("Camera"), after.swipeApps.keys)
    }
}
