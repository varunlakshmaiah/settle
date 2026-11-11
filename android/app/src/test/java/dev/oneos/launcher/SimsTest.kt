package dev.oneos.launcher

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
}
