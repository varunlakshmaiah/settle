package dev.oneos.launcher

import dev.oneos.launcher.domain.Answers
import dev.oneos.launcher.domain.Calculator
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
import dev.oneos.launcher.domain.Search
import dev.oneos.launcher.domain.Units
import dev.oneos.launcher.domain.durationText
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Faults found by the audit of 2026-11-25. Each failed before its fix. */
class AuditTest {

    private val now = ZonedDateTime.of(2026, 11, 25, 10, 0, 0, 0, ZoneId.of("Asia/Kolkata"))
    private fun parse(text: String) = CommandParser.parse(text, now)

    @Test fun `a letter that grows when lower-cased does not crash a label`() {
        assertEquals(Command.Timer(600, "İ"), parse("timer 10 İ"))
        assertEquals("İstanbul", (parse("event İstanbul tomorrow") as Command.NewEvent).title)
    }

    @Test fun `a timer in seconds or hours is never taken as minutes`() {
        assertEquals(Command.Timer(30), parse("timer 30 seconds"))
        assertEquals(Command.Timer(45, "Eggs"), parse("timer 45s Eggs"))
        assertEquals(Command.Timer(3600), parse("timer 1 hour"))
        assertEquals(Command.Timer(5400), parse("timer 1h30"))
        assertEquals(Command.Timer(4800, "tea"), parse("timer 1 hour 20 min tea"))
        assertEquals(Command.Timer(3600, "20 eggs"), parse("timer 1 hour 20 eggs"))
        assertEquals(Command.Timer(600, "soup"), parse("timer 10 soup"))
        assertEquals(Command.Timer(600, "home"), parse("timer 10 home"))
        assertNull(parse("timer 0"))
        assertNull(parse("timer 25 hours"))
    }

    @Test fun `a timer says its length`() {
        assertEquals("10 min", durationText(600))
        assertEquals("1 h 30 min", durationText(5400))
        assertEquals("45 s", durationText(45))
    }

    @Test fun `a word that only starts like a month is not a month`() {
        val event = parse("event buy 2 marbles") as Command.NewEvent
        assertEquals("buy 2 marbles", event.title)
        assertEquals(LocalDate.of(2026, 11, 25), event.date)
        assertNull(Answers.answer("days until 5 market", now))
        assertNotNull(Answers.answer("days until 5 march", now))
        assertNotNull(Answers.answer("days until 5 sept", now))
    }

    @Test fun `a whole-number answer is exact`() {
        assertEquals("121932631112635269", Calculator.evaluate("123456789*987654321"))
        assertEquals("18446744073709551616", Calculator.evaluate("2^64"))
        assertEquals("49382716054.5", Answers.answer("50% of 98765432109", now))
    }

    @Test fun `a percentage keeps its decimals`() {
        assertEquals("7.5", Answers.answer("15% of 50", now))
        assertEquals("57.5", Answers.answer("50 + 15%", now))
        assertEquals("7.5, total 57.5", Answers.answer("tip 15% 50", now))
    }

    @Test fun `a power past the range of an int has no answer`() = assertNull(Calculator.evaluate("2^4294967296"))

    @Test(timeout = 2000) fun `stacked powers do not hang`() { Calculator.evaluate("((((9^64)^64)^64)^64)^64") }

    @Test fun `a very deep sum has no answer and does not overflow the stack`() {
        assertNull(Calculator.evaluate("(".repeat(20_000) + "1+1"))
        assertNull(Calculator.evaluate("-".repeat(50_000) + "1"))
    }

    @Test fun `a number too large for the machine has no answer`() {
        assertNull(Units.convert("9".repeat(400) + " km in mi"))
        assertNull(Answers.answer("9".repeat(400) + " km in mi", now))
    }

    @Test fun `a converted whole number keeps its digits`() = assertEquals("1234567 m", Units.convert("1234567 m in m"))

    @Test fun `names are found without their accents`() {
        assertEquals(0, Search.score("zoe", "Zoë"))
        assertEquals(0, Search.score("zoë", "Zoe"))
        assertEquals(1, Search.score("ana", "María Aña"))
    }

    @Test fun `29 february is found in the next leap year`() =
        assertTrue(Answers.answer("days until 29 feb", now).orEmpty().contains("29 Feb 2028"))
}
