package dev.oneos.launcher

import dev.oneos.launcher.domain.Arrival
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.domain.Holding
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HoldingTest {

    private fun at(hour: Int, minute: Int) = LocalDateTime.of(2026, 11, 11, hour, minute)
    private val promo = Arrival(category = "promo", ongoing = false, conversation = false, fromCoreApp = false)
    private fun held(arrival: Arrival, mode: HoldMode = HoldMode.Hourly, now: LocalDateTime = at(10, 20)) =
        Holding.shouldHold(arrival, mode, now)

    @Test fun nothingIsHeldWhenHoldingIsOff() = assertFalse(held(promo, HoldMode.Off))

    @Test fun ordinaryNotificationsAreHeld() {
        assertTrue(held(promo))
        assertTrue(held(promo.copy(category = null)))
        assertTrue(held(promo.copy(category = "social")))
        assertTrue(held(promo.copy(category = "email")))
    }

    @Test fun peopleAndUrgentThingsAlwaysComeThrough() {
        for (category in listOf("call", "msg", "alarm", "reminder", "event", "navigation", "transport", "missed_call", "sys", "err")) {
            assertFalse(category, held(promo.copy(category = category)))
        }
        assertFalse(held(promo.copy(conversation = true)))
        assertFalse(held(promo.copy(ongoing = true)))
        assertFalse(held(promo.copy(fromCoreApp = true)))
    }

    @Test fun theFirstTwoMinutesAfterADeliveryTimeLetEverythingThrough() {
        assertFalse(held(promo, now = at(11, 0)))
        assertFalse(held(promo, now = at(11, 1)))
        assertTrue(held(promo, now = at(11, 2)))
        // Three-hourly only opens at its own hours.
        assertTrue(held(promo, HoldMode.ThreeHourly, at(11, 0)))
        assertFalse(held(promo, HoldMode.ThreeHourly, at(12, 1)))
    }

    @Test fun nextDeliveryTimes() {
        assertEquals(at(11, 0), Holding.nextDelivery(HoldMode.Hourly, at(10, 20)))
        assertEquals(at(11, 0), Holding.nextDelivery(HoldMode.Hourly, at(10, 59)))
        assertEquals(at(12, 0), Holding.nextDelivery(HoldMode.ThreeHourly, at(10, 20)))
        assertEquals(at(21, 0), Holding.nextDelivery(HoldMode.ThreeHourly, at(18, 0)))
        // After the last one of the day, the next is nine the next morning.
        assertEquals(LocalDateTime.of(2026, 11, 12, 9, 0), Holding.nextDelivery(HoldMode.ThreeHourly, at(21, 30)))
        assertEquals(at(9, 0), Holding.nextDelivery(HoldMode.ThreeHourly, at(2, 0)))
    }
}
