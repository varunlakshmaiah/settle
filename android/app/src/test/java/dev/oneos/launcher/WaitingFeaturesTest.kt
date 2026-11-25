package dev.oneos.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.time.LocalDateTime
import dev.oneos.launcher.domain.Arrival
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.domain.Holding
import dev.oneos.launcher.domain.NoteButton
import dev.oneos.launcher.domain.NoteActions
import dev.oneos.launcher.domain.Leaving
import dev.oneos.launcher.domain.Undo
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** W-11 to W-15. */
class WaitingFeaturesTest {

    private val done = mutableListOf<String>()
    private fun item(id: String) = Leaving(id, "name $id") { done += id }

    @Test fun `nothing is dismissed until the wait is over`() = runBlocking {
        val undo = Undo(this, wait = 100, settle = 100)
        undo.dismiss(item("a"))
        assertEquals(setOf("a"), undo.hidden.value)
        assertEquals("name a", undo.last.value?.name)
        assertEquals(emptyList<String>(), done)
        delay(150)
        assertEquals(listOf("a"), done)
        assertNull("no undo once it is gone", undo.last.value)
        assertEquals("hidden until Android has taken it away", setOf("a"), undo.hidden.value)
        delay(150)
        assertEquals(emptySet<String>(), undo.hidden.value)
    }

    @Test fun `undo brings back the last one, then the one before`() = runBlocking {
        val undo = Undo(this, wait = 150, settle = 10)
        undo.dismiss(item("a"))
        undo.dismiss(item("b"))
        undo.undo()
        assertEquals(setOf("a"), undo.hidden.value)
        assertEquals("name a", undo.last.value?.name)
        undo.undo()
        assertEquals(emptySet<String>(), undo.hidden.value)
        undo.undo()
        delay(300)
        assertEquals(emptyList<String>(), done)
    }

    @Test fun `a second one starts the wait again for both`() = runBlocking {
        val undo = Undo(this, wait = 200, settle = 10)
        undo.dismiss(item("a"))
        delay(120)
        undo.dismiss(item("b"))
        delay(120)
        assertEquals(emptyList<String>(), done)
        delay(150)
        assertEquals(listOf("a", "b"), done)
    }

    @Test fun `an app's buttons are offered, but never one that calls or types`() {
        fun b(title: String, calls: Boolean = false, typed: Boolean = false) = NoteButton(title, calls, typed)
        val all = listOf(b("Reply", typed = true), b("Mark as read"), b("Call back"), b("Anrufen", calls = true), b(""), b("Archive"), b("Mute"), b("More"))
        assertEquals(listOf("Mark as read", "Archive", "Mute"), NoteActions.offered(all, "msg", appCanCall = false))
        assertEquals(emptyList<String>(), NoteActions.offered(listOf(b("Callback"), b("Redial")), null, appCanCall = false))
        assertEquals(emptyList<String>(), NoteActions.offered(all, "call", appCanCall = false))
        assertEquals(emptyList<String>(), NoteActions.offered(all, "missed_call", appCanCall = false))
        // In any other language, an app that can call is taken at its own word and no further.
        val german = listOf(b("Zurückrufen"), NoteButton("Als gelesen markieren", calls = false, typed = false, harmless = true), b("Archive"))
        assertEquals(listOf("Als gelesen markieren", "Archive"), NoteActions.offered(german, null, appCanCall = true))
    }

    @Test fun `a notification can be put off for an hour, to the evening or to the morning`() {
        fun at(day: Int, hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 11, day, hour, minute)
        assertEquals(listOf(at(25, 11, 20), at(25, 18), at(26, 9)), Holding.snoozeChoices(at(25, 10, 20)))
        assertEquals("too near the evening to offer it", listOf(at(25, 18, 5), at(26, 9)), Holding.snoozeChoices(at(25, 17, 5)))
        assertEquals(listOf(at(26, 0, 30), at(26, 9)), Holding.snoozeChoices(at(25, 23, 30)))
    }

    @Test fun `an app let through is not held`() {
        val promo = Arrival(category = "promo", ongoing = false, conversation = false, fromCoreApp = false)
        val now = LocalDateTime.of(2026, 11, 25, 10, 20)
        assertTrue(Holding.shouldHold(promo, HoldMode.Hourly, now))
        assertFalse(Holding.shouldHold(promo.copy(letThrough = true), HoldMode.Hourly, now))
    }

    @Test fun `leaving the screen dismisses at once, and only once`() = runBlocking {
        val undo = Undo(this, wait = 100, settle = 10)
        undo.dismiss(item("a"))
        undo.finish()
        assertEquals(listOf("a"), done)
        undo.finish()
        undo.undo()
        delay(200)
        assertEquals(listOf("a"), done)
    }
}
