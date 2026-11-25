package dev.oneos.launcher

import dev.oneos.launcher.domain.Calculator
import dev.oneos.launcher.domain.Call
import dev.oneos.launcher.domain.CallType
import dev.oneos.launcher.domain.Chance
import dev.oneos.launcher.domain.Command
import dev.oneos.launcher.domain.CommandParser
import dev.oneos.launcher.domain.People
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.SettingsPage
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-46, P-21. */
class FeaturesATest {

    @Test fun `what is left to chance is read from the line`() {
        assertEquals(Command.Left(Chance.Coin), CommandParser.parse("Flip a coin"))
        assertEquals(Command.Left(Chance.Roll(1, 6)), CommandParser.parse("dice"))
        assertEquals(Command.Left(Chance.Roll(2, 20)), CommandParser.parse("roll 2d20"))
        assertEquals(Command.Left(Chance.Pick(listOf("Tea", "Coffee", "Water"))), CommandParser.parse("pick Tea, Coffee or Water"))
        assertEquals(Command.Left(Chance.Password(24)), CommandParser.parse("password 24"))
        assertNull(Chance.parse("pick tea"))
        assertNull(Chance.parse("password 4"))
        assertNull(Chance.parse("roll 99d6"))
        assertNull(Chance.parse("roll 2d1"))
    }

    @Test fun `what happens is one of the things that can`() {
        val random = Random(1)
        repeat(200) {
            assertTrue(Chance.happen(Chance.Coin, random) in setOf("Heads", "Tails"))
            assertTrue(Chance.happen(Chance.Roll(1, 6), random).toInt() in 1..6)
            assertTrue(Chance.happen(Chance.Roll(3, 6), random).substringAfter("= ").toInt() in 3..18)
            assertTrue(Chance.happen(Chance.Pick(listOf("a", "b")), random) in setOf("a", "b"))
        }
        val words = List(50) { Chance.happen(Chance.Password(16), random) }
        assertTrue(words.all { it.length == 16 } && words.distinct().size == 50)
        assertTrue("no look-alikes", words.none { word -> word.any { it in "lIO01o" && it != 'o' } })
    }

    @Test fun `roots and pi`() {
        assertEquals("1.41421356237", Calculator.evaluate("sqrt(2)"))
        assertEquals("4", Calculator.evaluate("sqrt 16"))
        assertEquals("6.28318530718", Calculator.evaluate("2*pi"))
        assertEquals("5", Calculator.evaluate("√(9+16)"))
        assertNull(Calculator.evaluate("sqrt(0-4)"))
        assertNull("a lone pi is a search", Calculator.evaluate("pi"))
        assertNull(Calculator.evaluate("pizza+1"))
    }

    @Test fun `more settings words, and a note keeps its capitals`() {
        assertEquals(Command.Setting(SettingsPage.Hotspot), CommandParser.parse("hotspot"))
        assertEquals(Command.Setting(SettingsPage.DataUsage), CommandParser.parse("Data usage"))
        assertEquals(Command.Note("Buy Milk"), CommandParser.parse("note Buy Milk"))
    }

    @Test fun `favourites chosen in Settle come first, in their order`() {
        fun p(name: String, id: Long, starred: Boolean = false) = Person(name, listOf("55501000$id$id"), starred, id)
        val all = listOf(p("Asha", 11, starred = true), p("Ben", 22), p("Cy", 33), p("Dana", 44))
        val calls = listOf(Call(all[1].numbers[0], 1, CallType.Outgoing, 1))
        assertEquals(listOf("Asha", "Ben"), People.favourites(all, calls, emptyList()).map { it.name })
        assertEquals(listOf("Dana", "Cy", "Asha", "Ben"), People.favourites(all, calls, emptyList(), chosen = listOf(44, 33)).map { it.name })
        assertEquals("one who is gone is skipped", listOf("Cy", "Asha", "Ben"), People.favourites(all, calls, emptyList(), chosen = listOf(99, 33)).map { it.name })
    }
}
