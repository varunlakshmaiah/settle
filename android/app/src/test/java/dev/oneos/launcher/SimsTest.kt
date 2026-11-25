package dev.oneos.launcher

import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Sim
import dev.oneos.launcher.domain.Sims
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SimsTest {

    private val first = Sim(subscriptionId = 4, slot = 0, name = "Made-up One")
    private val second = Sim(subscriptionId = 7, slot = 1, name = "Made-up Two")

    @Test fun withTwoSimsEachCallAndTextHasOne() {
        val sims = Sims(listOf(first, second), callsOn = 7, textsOn = 4)
        assertEquals(second, sims.forCalls)
        assertEquals(first, sims.forTexts)
        assertEquals(first, sims.ofCall("4"))
        assertEquals(second, sims.ofText(7))
        assertNull(sims.ofCall("89910000000000000000"))
        assertNull(sims.ofCall(null))
    }

    @Test fun whenAndroidAsksEachTimeNoSimIsNamed() {
        assertNull(Sims(listOf(first, second), callsOn = Sims.NONE).forCalls)
    }

    @Test fun withOneSimNothingIsShown() {
        val sims = Sims(listOf(first), callsOn = 4, textsOn = 4)
        assertNull(sims.forCalls)
        assertNull(sims.ofCall("4"))
        assertNull(sims.ofText(4))
    }

    @Test fun `a SIM chosen for someone is used for them and for no one else`() {
        val one = Sim(1, 0, "Home")
        val two = Sim(2, 1, "Work")
        val asha = Person("Asha", listOf("1"), contactId = 7)
        val ben = Person("Ben", listOf("2"), contactId = 8)
        val sims = Sims(listOf(one, two), callsOn = 1, textsOn = 1, chosen = mapOf(7L to 2))
        assertEquals(two, sims.forCallsTo(asha))
        assertEquals(two, sims.forTextsTo(asha))
        assertEquals(one, sims.forCallsTo(ben))
        assertEquals(one, sims.forCallsTo(null))
        assertEquals(null, sims.chosenFor(ben))
        assertEquals("one that was taken out of the phone", one, sims.copy(chosen = mapOf(7L to 9)).forCallsTo(asha))
        assertEquals("with one SIM there is nothing to choose", null, Sims(listOf(two), callsOn = 2, chosen = mapOf(7L to 2)).chosenFor(asha))
    }
}
