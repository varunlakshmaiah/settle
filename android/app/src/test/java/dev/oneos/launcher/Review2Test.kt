package dev.oneos.launcher

import java.time.LocalDateTime
import dev.oneos.launcher.ui.type.TypeList
import dev.oneos.launcher.domain.ProfileName
import dev.oneos.launcher.domain.Profile
import dev.oneos.launcher.domain.Hours
import dev.oneos.launcher.domain.Holding
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.data.withTheme
import dev.oneos.launcher.data.at
import dev.oneos.launcher.data.ThemeName
import android.content.ComponentName
import android.os.Parcel
import android.os.UserHandle
import dev.oneos.launcher.data.App
import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.SettingsFile
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.ui.type.Action
import dev.oneos.launcher.ui.type.TypeResult
import dev.oneos.launcher.ui.type.typeResults
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Faults an independent review found in features A to C. Each failed before its fix. */
class Review2Test {

    private val now = ZonedDateTime.of(2026, 11, 25, 10, 0, 0, 0, ZoneId.of("Asia/Kolkata"))
    private fun parse(text: String) = CommandParser.parse(text, now)
    private fun app(name: String) = App(name, ComponentName("made.up", name), UserHandle(null as Parcel?))
    private val apps = listOf("Camera", "Open Camera", "PhonePe", "Where is my Train", "Flashscore", "Torchlight").map(::app)
    private val people = listOf(Person("Peter Paul", listOf("1")), Person("Priya Sharma", listOf("2")), Person("Mum", listOf("3")))
    private fun rows(q: String) = typeResults(q, apps, emptyMap(), people, emptyList(), torchOn = false, now = now.toInstant().toEpochMilli())
    private fun draft(q: String) = rows(q).filterIsInstance<TypeResult.Run>().map { it.action }.filterIsInstance<Action.TextPerson>().first().words

    @Test fun `no list ever has one row twice`() {
        for (q in listOf("open cam", "open camera", "open", "camera", "launch camera", "call p", "phone pe")) {
            val keys = rows(q).filterIsInstance<TypeResult.Installed>().map { it.app.name to it.group }
            assertEquals(q, keys.size, keys.distinct().size)
        }
    }

    @Test fun `an app whose name was typed stays above a request`() {
        assertEquals("PhonePe", (rows("phone pe").first() as TypeResult.Installed).app.name)
        assertEquals("Where is my Train", (rows("where is my train").first() as TypeResult.Installed).app.name)
        assertEquals("Flashscore", (rows("flash").first() as TypeResult.Installed).app.name)
        assertEquals("a request that is no app's name is on top", Action.CallPerson(people[1]), (rows("phone priya").first() as TypeResult.Run).action)
    }

    @Test fun `a loose match is never called from plain words`() {
        assertTrue(rows("ring py").none { it is TypeResult.Run && it.action is Action.CallPerson })
        assertTrue(rows("ring pri").any { it is TypeResult.Run && it.action == Action.CallPerson(people[1]) })
    }

    @Test fun `off means off`() {
        fun first(q: String) = (rows(q).first() as TypeResult.Run).action
        assertEquals(Action.SetTorch(false), first("turn off the flashlight"))
        assertEquals(Action.SetTorch(true), first("turn on the flashlight"))
        assertEquals(Action.SetDnd(false), first("turn off do not disturb"))
        assertEquals(Action.SetDnd(true), first("turn on do not disturb"))
    }

    @Test fun `the calendar asked for in other words is still the calendar`() {
        assertEquals(Command.Today, parse("what's on today"))
        assertEquals(Command.Today, parse("आज"))
        assertTrue(TypeList("आज", emptyList(), parse("आज")).aboutEvents)
        assertTrue(TypeList("what's on today", emptyList(), parse("what's on today")).aboutEvents)
        assertTrue(!TypeList("priya", emptyList(), parse("priya")).aboutEvents)
    }

    @Test fun `what a profile holds comes when the profile ends`() {
        val at = LocalDateTime.of(2026, 11, 25, 15, 30)
        assertEquals(at.withHour(17).withMinute(0), Holding.nextDelivery(HoldMode.ThreeHourly, at, null, until = at.withHour(17).withMinute(0)))
        assertEquals(at.withHour(18).withMinute(0), Holding.nextDelivery(HoldMode.ThreeHourly, at, null, until = at.withHour(20).withMinute(0)))
    }

    @Test fun `a theme chosen while a profile shows its own changes what is showing`() {
        val at = LocalDateTime.of(2026, 11, 25, 10, 0)
        val plain = Settings(theme = ThemeName.Serif)
        assertEquals(ThemeName.Ink, plain.withTheme(ThemeName.Ink, at).theme)
        val work = plain.copy(profiles = mapOf(ProfileName.Work to Profile(on = true, hours = Hours(9, 17), theme = "Mono")))
        val changed = work.withTheme(ThemeName.Ink, at)
        assertEquals(ThemeName.Ink, changed.at(at).theme)
        assertEquals(ThemeName.Serif, changed.theme)
    }

    @Test fun `a draft is the words that were typed`() {
        assertEquals("that is fine", draft("text Priya that is fine"))
        assertEquals("I hope that you are well", draft("text Mum I hope that you are well"))
        assertEquals("I hope that you are well", draft("tell Mum I hope that you are well"))
        assertEquals("are you coming?", draft("message Priya are you coming?"))
        assertEquals("happy birthday thank you", draft("message Mum happy birthday thank you"))
        assertEquals("I'm in Delhi.", draft("tell Priya that I'm in Delhi."))
        assertEquals("I’m late", draft("tell Priya that I’m late"))
        assertEquals("Yes please", draft("send a message to Mum saying Yes please"))
        assertEquals(Command.Note("say thanks"), parse("take a note say thanks"))
    }

    @Test fun `twelve at night is midnight, and two is early morning`() {
        assertEquals(Command.Alarm(0, 0), parse("wake me at 12 at night"))
        assertEquals(Command.Alarm(2, 0), parse("wake me at 2 at night"))
        assertEquals(Command.Alarm(0, 45), parse("wake me at quarter to one at night"))
        assertEquals(Command.Alarm(22, 0), parse("wake me at 10 at night"))
        assertEquals(Command.Alarm(0, 0), parse("रात 12 बजे का अलार्म"))
        assertEquals(Command.Alarm(2, 0), parse("रात 2 बजे का अलार्म"))
        assertEquals(Command.Alarm(21, 0), parse("रात 9 बजे का अलार्म"))
    }

    @Test fun `a number in a reminder is not always a time`() {
        val tomorrow = LocalDate.of(2026, 11, 26)
        assertEquals(Command.NewEvent("look at two houses", tomorrow, null), parse("remind me to look at two houses tomorrow"))
        assertEquals(Command.NewEvent("meet at 10 downing street", tomorrow, null), parse("remind me to meet at 10 downing street tomorrow"))
        assertEquals(Command.NewEvent("call the bank", tomorrow, LocalTime.of(17, 0)), parse("remind me to call the bank at five pm tomorrow"))
    }

    @Test fun `Hindi words after a command are left as they were typed`() {
        assertEquals(Command.Note("घर से 10 मिनट दूर"), parse("नोट घर से 10 मिनट दूर"))
        assertEquals(Command.WebSearch("2 घंटे का संगीत"), parse("खोजो 2 घंटे का संगीत"))
        assertEquals(Command.Note("१० रुपये"), parse("नोट १० रुपये"))
        assertEquals(Command.Timer(600), parse("टाइमर १० मिनट"))
    }

    @Test fun `every switch is in the settings file`() {
        val s = Settings(rotate = true, doubleTapLock = true)
        assertEquals(s, SettingsFile.read(SettingsFile.write(s), Settings()))
    }
}
