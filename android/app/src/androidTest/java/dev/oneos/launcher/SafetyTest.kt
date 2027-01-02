package dev.oneos.launcher

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import dev.oneos.launcher.ui.people.PeopleScreen
import dev.oneos.launcher.ui.people.PeopleView
import dev.oneos.launcher.ui.rest.RestScreen
import dev.oneos.launcher.ui.type.TypeScreen
import dev.oneos.launcher.ui.waiting.WaitingScreen
import dev.oneos.launcher.domain.CalendarEvent
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Rule 2, N-12: a call or a text leaves only from a tap on a control that names it. Every other way of
 * touching each screen is tried on made-up people, and then the one tap that should do it.
 */
@OptIn(ExperimentalTestApi::class)
class SafetyTest {

    @get:Rule val ui = createComposeRule()
    private val phone = Phone()

    private fun swipeEverywhere() = repeat(2) {
        ui.onRoot().performTouchInput { swipeLeft() }
        ui.onRoot().performTouchInput { swipeRight() }
        ui.onRoot().performTouchInput { swipeUp() }
        ui.onRoot().performTouchInput { swipeDown() }
        ui.waitForIdle()
    }

    private fun swipeAndHold(text: String) {
        val node = ui.onAllNodesWithText(text).onFirst()
        node.performTouchInput { swipeRight() }
        ui.waitForIdle()
        ui.onAllNodesWithText(text).onFirst().performTouchInput { swipeLeft() }
        ui.waitForIdle()
        ui.onAllNodesWithText(text).onFirst().performTouchInput { longClick() }
        ui.waitForIdle()
    }

    private fun appears(text: String) = ui.waitUntil(5_000) { ui.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    @Test fun aPersonsPage() {
        val people = phone.people.apply { view.value = PeopleView.One(phone.ben) }
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        appears("Are we still on for Friday")
        swipeAndHold("Are we still on for Friday")
        swipeEverywhere()
        // The reply field takes several lines, so Enter in it is a new line and there is no key that sends.
        ui.onNode(hasSetTextAction()).performTextInput("On my way\n")
        assertTrue("typing sends nothing", phone.quiet)
        ui.onNodeWithText("Send to Ben").performClick()
        assertEquals(listOf("5550100002" to "On my way"), phone.sent)
        ui.onNodeWithText("Call Ben").performClick()
        assertEquals(listOf("5550100002"), phone.placed)
    }

    @Test fun theListOfPeople() {
        val people = phone.people
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        appears("Missed call")
        ui.onAllNodesWithText("Missed call").onFirst().performTouchInput { longClick() }
        ui.waitForIdle()
        swipeEverywhere()
        assertTrue(phone.quiet)
        assertTrue("a hold only shows what could be done", phone.shown.isNotEmpty())
        ui.onAllNodesWithText("Missed call").onFirst().performTouchInput { swipeRight() }
        ui.waitForIdle()
        assertTrue("a swipe only shows the buttons", phone.quiet)
    }

    @Test fun theDialPad() {
        val people = phone.people.apply { view.value = PeopleView.DialPad }
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        people.dialled.value = "5550100003"
        appears("Call 5550100003")
        swipeEverywhere()
        assertTrue(phone.quiet)
        ui.onNodeWithText("Call 5550100003").performClick()
        assertEquals(listOf("5550100003"), phone.placed)
    }

    @Test fun waiting() {
        val waiting = phone.waiting
        ui.setContent { phone.Themed { WaitingScreen(waiting, phone.systemApps, onOpenPerson = {}) } }
        appears("Lunch today?")
        ui.onAllNodesWithText("Asha Rao").onFirst().performTouchInput { longClick() }
        ui.onAllNodesWithText("Lunch today?").onFirst().performTouchInput { longClick() }
        for (row in listOf("Asha Rao", "Ben Okoro", "Lunch today?")) {
            ui.onAllNodesWithText(row).onFirst().performTouchInput { swipeRight() }
            ui.waitForIdle()
        }
        ui.waitForIdle()
        ui.onNode(hasSetTextAction()).performTextInput("Yes\n")
        swipeEverywhere()
        assertTrue("nothing is called, sent, replied or pressed", phone.quiet)
    }

    @Test fun waitingAnswersOnlyFromItsButtons() {
        val waiting = phone.waiting
        ui.setContent { phone.Themed { WaitingScreen(waiting, phone.systemApps, onOpenPerson = {}) } }
        appears("Call Asha")
        ui.onNodeWithText("Call Asha").performClick()
        assertEquals(listOf("5550100001"), phone.placed)
        ui.onNode(hasSetTextAction()).performTextInput("Yes")
        ui.onNodeWithText("Send to Ben").performClick()
        assertEquals(listOf("5550100002" to "Yes"), phone.sent)
        assertTrue(phone.replies.isEmpty() && phone.pressed.isEmpty())
    }

    @Test fun theRestingCard() {
        val rest = phone.rest
        ui.setContent {
            phone.Themed {
                RestScreen(LocalDateTime.of(2026, 11, 11, 12, 0), rest, true, {}, {}, {}, {}, {}, {})
            }
        }
        appears("Call Asha")
        swipeEverywhere()
        ui.onRoot().performTouchInput { longClick() }
        assertTrue(phone.quiet)
        ui.onNodeWithText("Call Asha").performClick()
        assertEquals(listOf("5550100001"), phone.placed)
    }

    // R-12: a reminder to call shows "Call Cy" and calls only from that tap.
    @Test fun aReminderToCallCallsOnlyFromItsButton() {
        phone.unanswered.value = emptyList()
        val start = System.currentTimeMillis() + 30 * 60_000
        phone.events.value = listOf(CalendarEvent(9, "Call Cy", start, start + 3_600_000, allDay = false))
        val rest = phone.rest
        ui.setContent { phone.Themed { RestScreen(LocalDateTime.of(2026, 11, 11, 12, 0), rest, true, {}, {}, {}, {}, {}, {}) } }
        appears("Call Cy")
        swipeEverywhere()
        assertTrue(phone.quiet)
        ui.onNodeWithText("Call Cy").performClick()
        assertEquals(listOf("5550100003"), phone.placed)
    }

    @Test fun enterOpensAPersonAndCopiesANumber() {
        val type = phone.type
        val opened = mutableListOf<String>()
        ui.setContent { phone.Themed { TypeScreen(type, active = true, onFocus = {}, onOpenPerson = { opened += it.name }, onOpenAppSettings = {}, onOpenSettings = {}) } }
        for (line in listOf("asha", "5550100003", "text ben")) {
            type.query.value = line
            // A busy emulator can take seconds over a line's first rows.
            ui.waitUntil(20_000) { type.results.value.line == line }
            ui.waitForIdle()
            ui.onNode(hasSetTextAction()).performImeAction()
            ui.waitForIdle()
        }
        assertEquals(listOf("Asha Rao", "Ben Okoro"), opened)
        assertTrue(phone.quiet)
    }

    @Test fun enterNeverRunsTheRowsOfAnotherLine() {
        val type = phone.type
        ui.setContent { phone.Themed { TypeScreen(type, active = true, onFocus = {}, onOpenPerson = {}, onOpenAppSettings = {}, onOpenSettings = {}) } }
        type.query.value = "call asha"
        ui.waitUntil(5_000) { type.results.value.line == "call asha" }
        ui.waitForIdle()
        // The line changes and Enter follows at once, before its own rows are there.
        ui.onNode(hasSetTextAction()).performTextInput("zzzz")
        ui.onNode(hasSetTextAction()).performImeAction()
        ui.waitForIdle()
        assertTrue(phone.placed.isEmpty())
    }
}
