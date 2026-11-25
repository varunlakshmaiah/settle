package dev.oneos.launcher

import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.SettingsFile
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.data.at
import dev.oneos.launcher.domain.Arrival
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.domain.Holding
import dev.oneos.launcher.domain.Hours
import dev.oneos.launcher.domain.Profile
import dev.oneos.launcher.domain.ProfileName
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** W-16, N-9. 25 November 2026 is a Wednesday. */
class HoursTest {

    private fun at(day: Int, hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 11, day, hour, minute)
    private val night = Hours(22, 7)
    private val promo = Arrival("promo", ongoing = false, conversation = false, fromCoreApp = false)

    @Test fun `hours may pass midnight`() {
        assertTrue(night.has(at(25, 22)) && night.has(at(25, 3)) && night.has(at(25, 6, 59)))
        assertFalse(night.has(at(25, 7)) || night.has(at(25, 21, 59)))
        assertTrue(Hours(9, 17).has(at(25, 9)) && !Hours(9, 17).has(at(25, 17)))
        assertFalse("from and until the same is never", Hours(5, 5).has(at(25, 5)))
        assertEquals(at(26, 7), night.end(at(25, 23)))
        assertEquals(at(25, 7), night.end(at(25, 3)))
    }

    @Test fun `quiet hours hold with holding on or off, and let the same things through`() {
        assertTrue(Holding.shouldHold(promo, HoldMode.Off, at(25, 23), night))
        assertFalse(Holding.shouldHold(promo, HoldMode.Off, at(25, 12), night))
        assertTrue("not let out on the hour", Holding.shouldHold(promo, HoldMode.Hourly, at(25, 23, 1), night))
        assertFalse(Holding.shouldHold(promo.copy(category = "msg"), HoldMode.Off, at(25, 23), night))
        assertFalse(Holding.shouldHold(promo.copy(category = "alarm"), HoldMode.Off, at(25, 23), night))
        assertFalse(Holding.shouldHold(promo.copy(conversation = true), HoldMode.Off, at(25, 23), night))
        assertFalse(Holding.shouldHold(promo.copy(letThrough = true), HoldMode.Off, at(25, 23), night))
    }

    @Test fun `what is held at night comes in the morning`() {
        assertEquals(at(26, 7), Holding.nextDelivery(HoldMode.Off, at(25, 23), night))
        assertEquals(at(26, 7), Holding.nextDelivery(HoldMode.Hourly, at(25, 23), night))
        assertEquals("a delivery due in the quiet hours waits", at(26, 7), Holding.nextDelivery(HoldMode.Hourly, at(25, 21, 30), night))
        assertEquals(at(25, 11), Holding.nextDelivery(HoldMode.Hourly, at(25, 10, 20), night))
        assertEquals(at(25, 11), Holding.nextDelivery(HoldMode.Hourly, at(25, 10, 20)))
    }

    private val work = Profile(on = true, hours = Hours(9, 17), weekdays = true, theme = "Mono", hold = HoldMode.Hourly, hidden = setOf("game"))

    @Test fun `a profile takes over in its hours and only then`() {
        val base = Settings(theme = ThemeName.Serif, darkTheme = ThemeName.Ink, hidden = setOf("x"), profiles = mapOf(ProfileName.Work to work))
        val on = base.at(at(25, 10))
        assertEquals(ThemeName.Mono, on.theme)
        assertNull("its theme is its theme, in the dark too", on.darkTheme)
        assertEquals(HoldMode.Hourly, on.hold)
        assertEquals(setOf("x", "game"), on.hidden)
        assertEquals(base, base.at(at(25, 18)))
        assertEquals("Saturday", base, base.at(at(28, 10)))
        assertEquals(base.copy(profiles = emptyMap()), base.copy(profiles = emptyMap()).at(at(25, 10)))
    }

    @Test fun `one that passes midnight belongs to the day it began`() {
        val late = work.copy(hours = Hours(21, 2))
        assertTrue("Friday night", late.active(at(27, 23)))
        assertTrue("early on Saturday", late.active(at(28, 1)))
        assertFalse("Saturday night", late.active(at(28, 22)))
        assertFalse("early on Monday began on Sunday", late.active(at(30, 1)))
    }

    @Test fun `a profile with no theme keeps the one in use`() {
        val base = Settings(theme = ThemeName.Bloom, darkTheme = ThemeName.Ink, profiles = mapOf(ProfileName.Work to work.copy(theme = null)))
        assertEquals(ThemeName.Bloom to ThemeName.Ink, base.at(at(25, 10)).let { it.theme to it.darkTheme })
    }

    @Test fun `what is stored comes back, and anything else is nothing`() {
        assertEquals(work.copy(hidden = setOf("a/b#0", "c/d#0")), Profile.decode(work.copy(hidden = setOf("a/b#0", "c/d#0")).encode()))
        assertEquals(work.copy(theme = null, hidden = emptySet()), Profile.decode(work.copy(theme = null, hidden = emptySet()).encode()))
        assertNull(Profile.decode(null))
        assertNull(Profile.decode("true|9-99|false||Off|"))
        assertNull(Profile.decode("nonsense"))
        assertEquals(night, Hours.parse("22-7"))
        assertNull(Hours.parse("22"))
        val s = Settings(quiet = night, profiles = mapOf(ProfileName.Work to work), paused = setOf("p"))
        assertEquals(s, SettingsFile.read(SettingsFile.write(s), Settings()))
    }
}
