package dev.oneos.launcher

import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
import dev.oneos.launcher.domain.MediaKey
import dev.oneos.launcher.domain.PlainWords
import dev.oneos.launcher.domain.SettingsPage
import dev.oneos.launcher.ui.type.Action
import dev.oneos.launcher.ui.type.TypeResult
import dev.oneos.launcher.ui.type.typeResults
import dev.oneos.launcher.domain.Person
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-47. Wednesday 25 November 2026, ten in the morning. */
class PlainWordsTest {

    private val now = ZonedDateTime.of(2026, 11, 25, 10, 0, 0, 0, ZoneId.of("Asia/Kolkata"))
    private fun parse(text: String) = CommandParser.parse(text, now)

    @Test fun timers() {
        assertEquals(Command.Timer(600), parse("Set a timer for ten minutes"))
        assertEquals(Command.Timer(600), parse("please set a 10 minute timer"))
        assertEquals(Command.Timer(1500), parse("start a twenty five minute timer"))
        assertEquals(Command.Timer(1800), parse("set a timer for half an hour"))
        assertEquals(Command.Timer(5400), parse("timer for an hour and a half"))
        assertEquals(Command.Timer(4800), parse("set a timer for 1 hour and 20 minutes"))
        assertEquals(Command.Timer(90), parse("can you set a timer for 90 seconds please?"))
        assertEquals(Command.Timer(300, "eggs"), parse("set a timer for five minutes called eggs"))
    }

    @Test fun alarms() {
        assertEquals(Command.Alarm(6, 30), parse("Wake me at half past six"))
        assertEquals(Command.Alarm(6, 45), parse("wake me up at quarter to seven"))
        assertEquals(Command.Alarm(18, 15), parse("set an alarm for quarter past six in the evening"))
        assertEquals(Command.Alarm(6, 30), parse("set an alarm for six thirty"))
        assertEquals(Command.Alarm(7, 0), parse("wake me up at 7 o'clock"))
        assertEquals(Command.Alarm(0, 0), parse("set an alarm for midnight"))
        assertEquals(Command.Alarm(6, 0, "", DayOfWeek.entries.take(5).toSet()), parse("wake me at six am every weekday"))
        assertEquals(Command.Alarm(10, 20), parse("wake me in twenty minutes"))
    }

    @Test fun calendar() {
        assertEquals(Command.NewEvent("call the bank", LocalDate.of(2026, 11, 26), LocalTime.of(17, 0)), parse("remind me to call the bank tomorrow at 5pm"))
        assertEquals(Command.NewEvent("call the bank", LocalDate.of(2026, 11, 26), LocalTime.of(17, 0)), parse("remind me to call the bank at five pm tomorrow"))
        assertEquals(Command.NewEvent("dentist", LocalDate.of(2026, 11, 27), LocalTime.of(15, 0)), parse("put dentist in my calendar friday at 3"))
        assertEquals(Command.Tomorrow, parse("what do I have tomorrow?"))
        assertEquals(Command.Today, parse("what's on today"))
        assertEquals(Command.Agenda, parse("show me my calendar for this week"))
    }

    private fun answer(text: String) = (parse(text) as Command.Calculate).answer

    @Test fun answers() {
        assertEquals("30 days (Fri 25 Dec 2026)", answer("how many days until Christmas?"))
        assertEquals("1:30 PM, Wed 25 Nov", answer("what time is it in Tokyo"))
        assertEquals("36", answer("what is fifteen percent of 240"))
        assertEquals("84", answer("what's twelve times seven"))
        assertEquals("3.10686 miles", answer("convert 5 km to miles"))
        assertEquals("1.60934 km", answer("how many km in a mile"))
        assertEquals("4", answer("what is the square root of 16"))
    }

    @Test fun theRest() {
        assertEquals(Command.Call("priya"), parse("phone Priya"))
        assertEquals(Command.Call("priya"), parse("give Priya a ring"))
        assertEquals(Command.TorchTo(true), parse("turn on the flashlight"))
        assertEquals(Command.DndTo(true), parse("turn on do not disturb"))
        assertEquals(Command.Setting(SettingsPage.Wifi), parse("switch off the Wi-Fi"))
        assertEquals(Command.Brightness(30), parse("set brightness to thirty percent"))
        assertEquals(Command.Media(MediaKey.Pause), parse("stop the music"))
        assertEquals(Command.Note("the code is 12"), parse("take a note that the code is 12"))
        assertEquals(Command.Map("city market"), parse("take me to city market"))
        assertEquals(Command.WebSearch("train times"), parse("search for train times"))
        assertEquals(Command.Open("camera"), parse("open camera"))
    }

    @Test fun whatIsNotARequestIsASearch() {
        for (line in listOf("what is love", "set", "wake", "timer for the oven", "remind", "open", "youtube", "how many", "tell", "convert", "Alarm Clock Xtreme")) {
            val command = parse(line)
            assertTrue("$line gave $command", command == null || command is Command.Session)
        }
        assertNull(PlainWords.command("what is love"))
    }

    @Test fun numbersInWords() {
        assertEquals("25 minutes", PlainWords.number("twenty five minutes"))
        assertEquals("25", PlainWords.number("twenty-five"))
        assertEquals("6 30", PlainWords.number("six thirty"))
        assertEquals("200", PlainWords.number("two hundred"))
    }

    private val people = listOf(Person("Priya Sharma", listOf("1")), Person("Ben", listOf("2")))
    private fun rows(q: String) = typeResults(q, emptyList(), emptyMap(), people, emptyList(), torchOn = false, now = now.toInstant().toEpochMilli())

    @Test fun wordsAfterANameAreADraftAndNothingIsSent() {
        assertEquals(Action.TextPerson(people[0], "I am late"), (rows("text Priya I am late").first() as TypeResult.Run).action)
        assertEquals(Action.TextPerson(people[0], "I'm late"), (rows("tell priya that I'm late").first() as TypeResult.Run).action)
        assertEquals(Action.TextPerson(people[1], "yes"), (rows("send a message to Ben saying yes").first() as TypeResult.Run).action)
        assertEquals(Action.TextPerson(people[0]), (rows("text priya").first() as TypeResult.Run).action)
    }
}
