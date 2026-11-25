package dev.oneos.launcher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.ThemeName
import dev.oneos.launcher.domain.HoldMode
import dev.oneos.launcher.domain.Hours
import dev.oneos.launcher.domain.ProfileName
import dev.oneos.launcher.ui.Glyph
import dev.oneos.launcher.ui.Slider
import dev.oneos.launcher.ui.people.PeopleScreen
import dev.oneos.launcher.ui.settings.SettingsScreen
import dev.oneos.launcher.ui.type.PauseScreen
import dev.oneos.launcher.ui.type.Pausing
import dev.oneos.launcher.ui.waiting.WaitingScreen
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Features of 2026-11-25, on made-up data. */
class FeatureTest {

    @get:Rule val ui = createComposeRule()
    private val phone = Phone()

    private fun appears(text: String) = ui.waitUntil(5_000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private var stored by mutableStateOf(Settings(theme = ThemeName.Mono, hold = HoldMode.Hourly, hidden = setOf("game")))

    private fun settings() = ui.setContent {
        phone.Themed {
            SettingsScreen(stored, LocalDateTime.of(2026, 11, 25, 12, 0), true, phone.systemApps, emptyList(), mapOf(1L to "Asha Rao"), { stored = it }, {}, {}, {})
        }
    }

    private fun find(text: String) = ui.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText(text))

    @Test fun quietHoursAreSetByTapping() {
        settings()
        find("Quiet hours")
        ui.onNodeWithText("Quiet hours").performClick()
        find("On")
        ui.onNodeWithText("On").performClick()
        assertEquals(Hours(22, 7), stored.quiet)
        find("From")
        ui.onNodeWithText("From").performClick()
        ui.onNodeWithText("Until").performClick()
        ui.onNodeWithText("Until").performClick()
        assertEquals(Hours(23, 9), stored.quiet)
    }

    @Test fun aProfileTakesWhatIsSet() {
        settings()
        find("Evening")
        ui.onNodeWithText("Evening").performClick()
        find("Take what is set now")
        ui.onNodeWithText("Take what is set now").performClick()
        val evening = stored.profiles.getValue(ProfileName.Evening)
        assertTrue(evening.on)
        assertEquals("Mono", evening.theme)
        assertEquals(HoldMode.Hourly, evening.hold)
        assertEquals(setOf("game"), evening.hidden)
        assertFalse(ProfileName.Work in stored.profiles)
    }

    @Test fun someoneNeverHeldIsNamedAndRemoved() {
        stored = stored.copy(peopleThrough = setOf(1))
        settings()
        find("Asha Rao is never held")
        ui.onNodeWithText("Remove Asha Rao").performClick()
        assertTrue(stored.peopleThrough.isEmpty())
    }

    @Test fun aDismissedNotificationIsListedAndOpensAgain() {
        val waiting = phone.waiting
        ui.setContent { phone.Themed { WaitingScreen(waiting, phone.systemApps, onOpenPerson = {}) } }
        appears("Lunch today?")
        ui.runOnIdle { phone.notifications.dismiss(phone.notes[0]) }
        find("Recently dismissed (1)")
        ui.onNodeWithText("Recently dismissed (1)").performClick()
        // To the very end, past the one still waiting under the same name.
        repeat(3) { ui.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeUp() } }
        ui.waitForIdle()
        ui.onAllNodesWithText("Lunch today?").apply { get(fetchSemanticsNodes().lastIndex).performClick() }
        assertEquals(listOf("Priya"), phone.reopened)
    }

    @Test fun anAppThatPausesCannotBeOpenedEarly() {
        var opened = 0
        var done = 0
        ui.mainClock.autoAdvance = false
        ui.setContent { phone.Themed { PauseScreen(Pausing("Madeup Game", 3) { opened++ }) { done++ } } }
        ui.mainClock.advanceTimeByFrame()
        ui.onNodeWithText("Opened 3 times today.").assertExists()
        ui.onNodeWithText("Wait 5").assertIsNotEnabled().performClick()
        assertEquals(0, opened)
        repeat(6) { ui.mainClock.advanceTimeBy(1_000) }
        ui.onNodeWithText("Open Madeup Game").assertIsEnabled().performClick()
        assertEquals(1 to 1, opened to done)
    }

    @Test fun aPausedAppAsksFirst() {
        val type = phone.type
        val app = phone.app
        ui.runOnIdle { type.open(app) }
        assertEquals(listOf("Madeup Game"), phone.opened)
        ui.runOnIdle { type.setPaused(app, true); type.open(app) }
        assertEquals("it waits", 1, phone.opened.size)
        ui.runOnIdle { type.setPaused(app, false); type.open(app) }
        assertEquals(2, phone.opened.size)
    }

    @Test fun aFavouriteIsChosenFromTheMenu() {
        val people = phone.people
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        appears("Missed call")
        assertEquals("starred first", "Asha", people.favourites.value.first().name.substringBefore(' '))
        ui.runOnIdle { people.choose(phone.cy, first = true) }
        ui.waitUntil(5_000) { people.favourites.value.first() == phone.cy }
        ui.runOnIdle { people.unchoose(phone.cy) }
        ui.waitUntil(5_000) { people.favourites.value.first() == phone.asha }
    }

    @Test fun aSliderIsDraggedAndCanBeSetByTalkBack() {
        var level by mutableStateOf(10)
        ui.setContent { phone.Themed { Slider(level, "Brightness", Glyph.Sun) { level = it } } }
        ui.onNodeWithContentDescription("Brightness").performTouchInput { swipeRight() }
        assertTrue("$level", level > 90)
        ui.onNodeWithContentDescription("Brightness").performSemanticsAction(SemanticsActions.SetProgress) { it(40f) }
        assertEquals(40, level)
        assertNull(stored.quiet)
    }
}
