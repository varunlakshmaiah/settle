package dev.oneos.launcher

import dev.oneos.launcher.domain.Search
import dev.oneos.launcher.ui.type.LetterStrip
import androidx.compose.ui.test.then
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import dev.oneos.launcher.domain.Person
import androidx.compose.ui.test.assertIsFocused
import dev.oneos.launcher.ui.HoldAction
import dev.oneos.launcher.domain.SmsStatus
import dev.oneos.launcher.domain.Sms
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.click
import androidx.compose.ui.geometry.Offset
import android.text.SpannableString
import android.os.BadParcelableException
import android.content.Intent
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performTextInput
import dev.oneos.launcher.domain.Sim
import dev.oneos.launcher.domain.Sims
import dev.oneos.launcher.ui.people.PeopleView
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.percentOffset
import dev.oneos.launcher.data.Speech
import dev.oneos.launcher.ui.rest.RestScreen
import dev.oneos.launcher.ui.type.TypeScreen
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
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
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.Note
import dev.oneos.launcher.data.NoteKind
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
        find("Between these hours everything that can wait is held, and arrives when they end. Calls, messages and alarms still come through.")
        ui.onAllNodesWithText("On").onLast().performClick()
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
        // The stretch at the end of the list takes the first tap while it springs back.
        ui.waitForIdle()
        Thread.sleep(800)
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

    private fun openBen() {
        val people = phone.people.apply { view.value = PeopleView.One(phone.ben) }
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        appears("Are we still on for Friday")
    }

    @Test fun theSimAButtonNamesIsTheSimThatIsUsed() {
        phone.sims = Sims(listOf(Sim(1, 0, "Home"), Sim(2, 1, "Work")), callsOn = 1, textsOn = 1)
        openBen()
        ui.onNodeWithText("Call Ben · SIM 1").performClick()
        ui.onNodeWithText("Use SIM 2 (Work) for Ben").assertDoesNotExist()
        ui.onNodeWithText("More").performClick()
        ui.onNodeWithText("Use SIM 2 (Work) for Ben").performClick()
        ui.onNodeWithText("Call Ben · SIM 2").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Hi")
        ui.onNodeWithText("Send to Ben").performClick()
        assertEquals(listOf("5550100002", "5550100002@2"), phone.placed)
        assertEquals(listOf("5550100002@2" to "Hi"), phone.sent)
        ui.onNodeWithText("Let Android choose the SIM for Ben").performScrollTo().performClick()
        ui.onNodeWithText("Call Ben · SIM 1").assertExists()
    }

    @Test fun aTextIsDeletedByASecondTap() {
        phone.smsApp = true
        openBen()
        fun held(): List<HoldAction> {
            ui.onNodeWithText("Are we still on for Friday").performTouchInput { longClick() }
            ui.waitForIdle()
            return phone.shown.last().actions
        }
        assertEquals(listOf("Copy text", "Forward this text", "Delete this text", "Reply later"), held().map { it.label })
        ui.runOnIdle { phone.shown.last().actions.first { it.label == "Delete this text" }.run() }
        assertEquals("asked again, and not done", listOf("Delete this text for good"), phone.shown.last().actions.map { it.label })
        assertTrue(phone.deleted.isEmpty())
        ui.runOnIdle { phone.shown.last().actions.single().run() }
        ui.waitUntil(5_000) { phone.deleted == listOf("Are we still on for Friday") }
        assertTrue(phone.quiet)
    }

    @Test fun onlyTheDefaultSmsAppDeletes() {
        openBen()
        ui.onNodeWithText("Are we still on for Friday").performTouchInput { longClick() }
        ui.waitForIdle()
        assertEquals(listOf("Copy text", "Forward this text", "Reply later"), phone.shown.last().actions.map { it.label })
    }

    @Test fun aPictureMessageIsFetchedByATapAndAGroupIsNamed() {
        phone.smsApp = true
        phone.texts.value += Sms(phone.ben.numbers[0], 1_794_300_005_000L, "Picture message, not fetched yet", SmsStatus.Received, row = "content://mms/9", waiting = true, wordless = true)
        phone.texts.value += Sms(phone.ben.numbers[0], 1_794_300_004_000L, "To all of you", SmsStatus.Received, row = "content://mms/8", group = true, other = true)
        openBen()
        ui.onNodeWithText("Sent to a group. A reply goes to Ben only.").assertExists()
        ui.onNodeWithText("Holds something Settle cannot show").assertExists()
        ui.onNodeWithText("Get it").performClick()
        assertEquals(listOf("content://mms/9"), phone.fetched)
        assertTrue("opening someone marks theirs read", phone.ben.numbers[0] in phone.read)
        assertTrue(phone.quiet)
    }

    @Test fun aPictureCannotBeAddedUnlessSettleIsTheSmsApp() {
        openBen()
        ui.onNodeWithText("Add a picture").assertDoesNotExist()
    }

    @Test fun aPictureCanBeAddedAsTheSmsAppAndNothingIsSentByIt() {
        phone.smsApp = true
        openBen()
        ui.onNodeWithText("Add a picture").assertExists()
        ui.onNodeWithText("Send to Ben").assertDoesNotExist()
        assertTrue(phone.quiet)
    }

    @Test fun aFailedPictureMessageIsNotSentAgainAsWords() {
        phone.texts.value += Sms(phone.ben.numbers[0], 1_794_300_009_000L, "Picture", SmsStatus.Failed, row = "content://mms/7", pictures = listOf("content://mms/part/1"), wordless = true, group = true)
        openBen()
        ui.onNodeWithText("Not sent").assertExists()
        ui.onNodeWithText("Sent to a group").assertExists()
        ui.onNodeWithText("Send again to Ben").assertDoesNotExist()
        assertTrue(phone.quiet)
    }

    @Test fun whatChangesIsSaidBeforeTheRoleIsAsked() {
        var asked = 0
        ui.setContent {
            phone.Themed {
                SettingsScreen(Settings(), LocalDateTime.of(2026, 11, 11, 12, 0), true, phone.systemApps, emptyList(), emptyMap(), {}, {}, {}, {}, onBecomeSmsApp = { asked++ })
            }
        }
        ui.onNode(hasScrollAction()).performScrollToNode(hasText("Make Settle the default SMS app"))
        ui.onNode(hasText("RCS chats in Google Messages stop while", substring = true)).assertExists()
        assertEquals(0, asked)
        ui.onNodeWithText("Make Settle the default SMS app").performClick()
        assertEquals(1, asked)
    }

    @Test fun aDoubleTapDoesNotClearEverything() {
        val waiting = phone.waiting
        ui.setContent { phone.Themed { WaitingScreen(waiting, phone.systemApps, onOpenPerson = {}) } }
        appears("Clear all")
        ui.mainClock.autoAdvance = false
        val button = ui.onNodeWithText("Clear all")
        button.performClick()
        ui.mainClock.advanceTimeBy(150)
        ui.onNode(hasText("clear all", substring = true, ignoreCase = true)).performClick()
        ui.mainClock.advanceTimeBy(150)
        assertEquals(0, phone.cleared)
        ui.mainClock.advanceTimeBy(700)
        ui.onNode(hasText("clear all", substring = true, ignoreCase = true)).performClick()
        ui.mainClock.advanceTimeBy(150)
        assertEquals(1, phone.cleared)
    }

    @Test fun aReplyStaysPutWhenSomeoneElseArrives() {
        val waiting = phone.waiting
        ui.setContent { phone.Themed { WaitingScreen(waiting, phone.systemApps, onOpenPerson = {}) } }
        appears("Asha Rao")
        val field = ui.onAllNodes(hasSetTextAction()).onFirst()
        field.performTextInput("Half a rep")
        ui.waitForIdle()
        val at = field.fetchSemanticsNode().boundsInRoot.top
        ui.runOnIdle { phone.someoneElse() }
        ui.waitForIdle()
        ui.onNode(hasSetTextAction() and hasText("Half a rep")).assertIsFocused()
        assertEquals(at, ui.onNode(hasSetTextAction() and hasText("Half a rep")).fetchSemanticsNode().boundsInRoot.top, 2f)
    }

    @Test fun aSenderWithANameIsNeitherCalledNorAnswered() {
        val bank = Person("AX-HDFCBK", listOf("AX-HDFCBK"))
        phone.texts.value += Sms("AX-HDFCBK", 1_794_300_009_000L, "Your code is 482913", SmsStatus.Received, row = "content://sms/3")
        val people = phone.people.apply { view.value = PeopleView.One(bank) }
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        appears("Your code is 482913")
        ui.onNodeWithText("AX-HDFCBK takes no calls or replies.").assertExists()
        ui.onNode(hasText("Call", substring = true)).assertDoesNotExist()
        ui.onNode(hasSetTextAction()).assertDoesNotExist()
    }

    private fun hasActions() = SemanticsMatcher("has custom actions") { it.config.getOrNull(SemanticsActions.CustomActions)?.isNotEmpty() == true }

    @Test fun whatASwipeShowsIsOnTheRowItself() {
        val people = phone.people
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        appears("Missed call")
        ui.onAllNodes(hasClickAction() and hasText("Missed call") and hasActions()).onFirst().assertExists()
        ui.runOnIdle { people.open(phone.ben) }
        appears("Are we still on for Friday")
        ui.onNode(hasText("Are we still on for Friday") and hasActions()).assertExists()
    }

    // R-11
    @Test fun aChosenPersonsChatTakesTheCardAndOnlyOpens() {
        phone.unanswered.value = emptyList()
        phone.moreNotes.value = listOf(
            Note("k3", "Madeup Chat", "Cy Lin", "Running late", 1_794_300_006_000L, clearable = true, kind = NoteKind.Other, canReply = true, packageName = "made.up.chat", chat = "Cy Lin"),
        )
        val rest = phone.rest
        ui.setContent { phone.Themed { RestScreen(LocalDateTime.of(2026, 11, 11, 12, 0), rest, false, {}, {}, {}, {}, {}, {}) } }
        ui.waitForIdle()
        ui.onNodeWithText("Open in Madeup Chat").assertDoesNotExist()
        phone.settings.set(Settings(chatsOnRest = setOf(3L)))
        appears("Open in Madeup Chat")
        ui.onNodeWithText("Running late", substring = true).assertExists()
        ui.onNodeWithText("Open in Madeup Chat").performClick()
        assertEquals(listOf("k3"), phone.openedNotes)
        assertTrue(phone.quiet)
    }

    // R-13
    @Test fun aTextCanBeKeptToReplyToLater() {
        openBen()
        ui.onNodeWithText("Are we still on for Friday").performTouchInput { longClick() }
        ui.waitForIdle()
        ui.runOnIdle { phone.shown.last().actions.first { it.label == "Reply later" }.run() }
        assertEquals(setOf(2L), phone.settings.settings.value?.replyLater?.keys)
        assertTrue(phone.quiet)
    }

    @Test fun aTextToReplyToLaterStaysOnTheCardUntilNotThis() {
        phone.settings.set(Settings(replyLater = mapOf(2L to 0L)))
        // Read, it is no longer an unread text, and still on the card.
        phone.unanswered.value = emptyList()
        val rest = phone.rest
        ui.setContent { phone.Themed { RestScreen(LocalDateTime.of(2026, 11, 11, 12, 0), rest, false, {}, {}, {}, {}, {}, {}) } }
        appears("Reply to Ben")
        ui.onNodeWithText("Not this").performClick()
        ui.waitUntil(5_000) { phone.settings.settings.value?.replyLater.isNullOrEmpty() }
        assertTrue(phone.quiet)
    }

    @Test fun theClockOffersWhatTheGesturesDo() {
        val rest = phone.rest
        ui.setContent { phone.Themed { RestScreen(LocalDateTime.of(2026, 11, 11, 12, 0), rest, false, {}, {}, {}, {}, {}, {}) } }
        ui.onAllNodes(hasClickAction() and hasActions()).onFirst().assertExists()
    }

    @Test fun everyLetterIsWholeAndWhereItIsTapped() {
        var jumped = -1
        ui.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(400.dp, 470.dp)) then DeviceConfigurationOverride.FontScale(2f)) {
                phone.Themed(ThemeName.Clear) { LetterStrip(('A'..'Z').mapIndexed { i, c -> c to i }, { jumped = it }) }
            }
        }
        for (i in listOf(0, 12, 25)) {
            val letter = ui.onNodeWithContentDescription("Jump to ${'A' + i}").assertIsDisplayed()
            assertEquals(letter.getUnclippedBoundsInRoot(), letter.getBoundsInRoot())
            letter.performClick()
            assertEquals(i, jumped)
        }
    }

    @Test fun servicesAreApartAndSearchable() {
        phone.texts.value += Sms("AX-HDFCBK", 1_794_300_009_000L, "Your code is 482913", SmsStatus.Received, unread = true, row = "content://sms/3")
        val people = phone.people
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        appears("Services")
        ui.onNodeWithText("AX-HDFCBK").assertDoesNotExist()
        ui.onNodeWithText("Services").performClick()
        appears("AX-HDFCBK")
        ui.onNodeWithText("Cy Lin").assertDoesNotExist()
        ui.runOnIdle { people.close(); people.query.value = "hdfc" }
        appears("AX-HDFCBK")
        ui.runOnIdle { people.query.value = "98765 40000" }
        ui.waitUntil(5_000) { people.found.value.any { it.numbers == listOf("98765 40000") } }
        assertTrue(phone.quiet)
    }

    @Test fun whatIsInATextIsOfferedByAHold() {
        phone.texts.value += Sms(phone.ben.numbers[0], 1_794_300_009_000L, "Code 482913, https://track.example.com/a", SmsStatus.Received, row = "content://sms/4")
        val people = phone.people.apply { view.value = PeopleView.One(phone.ben) }
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        appears("Code 482913, https://track.example.com/a")
        ui.onNodeWithText("Code 482913, https://track.example.com/a").performTouchInput { longClick() }
        ui.waitForIdle()
        val actions = phone.shown.last().actions
        assertEquals(listOf("Copy 482913", "Open track.example.com\nhttps://track.example.com/a", "Copy text", "Forward this text", "Reply later"), actions.map { it.label })
        ui.runOnIdle { actions.first { it.label == "Forward this text" }.run() }
        appears("Who is it for?")
        assertTrue(phone.quiet)
    }

    @Test fun anAddedShortcutIsFoundByItsNameAndTakenBack() {
        val type = phone.type.apply { query.value = "trai" }
        ui.setContent { phone.Themed { TypeScreen(type, active = false, onFocus = {}, onOpenPerson = {}, onOpenAppSettings = {}, onOpenSettings = {}) } }
        appears("Trains")
        ui.onNodeWithText("Trains").performTouchInput { longClick() }
        ui.waitForIdle()
        assertEquals(listOf("Remove Trains from Type"), phone.shown.last().actions.map { it.label })
        ui.runOnIdle { phone.shown.last().actions.single().run() }
        assertEquals(listOf("Trains"), phone.unpinned)
        ui.onNodeWithText("Trains").performClick()
        assertEquals(listOf("Trains"), phone.opened)
    }

    @Test fun aHindiNameIsFoundInEnglishLetters() {
        for ((typed, name) in listOf("priya" to "प्रिया शर्मा", "maa" to "माँ", "amit" to "अमित", "deepak" to "दीपक", "sharma" to "प्रिया शर्मा", "krishna" to "कृष्णा")) {
            assertTrue("$typed $name", (Search.score(typed, name) ?: 9) <= 1)
        }
        assertTrue("a vowel nobody says", (Search.score("chopra", "चोपड़ा") ?: 9) <= 3)
        assertNull(Search.score("rahul", "अमित"))
    }

    @Test fun blockingAndDeletingTakeASecondTap() {
        phone.smsApp = true
        phone.texts.value += Sms("5550100077", 1_794_300_009_000L, "Stranger text", SmsStatus.Received, row = "content://sms/5")
        val people = phone.people
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        appears("Are we still on for Friday")
        fun run(label: String, row: String = "Are we still on for Friday") {
            ui.onNodeWithText(row).performTouchInput { longClick() }
            ui.waitForIdle()
            val before = phone.shown.size
            ui.runOnIdle { phone.shown.last().actions.first { it.label == label }.run() }
            ui.waitUntil(5_000) { phone.shown.size > before }
        }
        run("Block 5550100077", "Stranger text")
        assertTrue(phone.blocked.isEmpty())
        ui.runOnIdle { phone.shown.last().actions.single().run() }
        ui.waitUntil(5_000) { phone.blocked == listOf("5550100077") }
        run("Delete all texts with Ben")
        assertEquals("Delete 1 text for good", phone.shown.last().actions.single().label)
        ui.runOnIdle { phone.shown.last().actions.single().run() }
        ui.waitUntil(5_000) { phone.texts.value.none { it.address == "5550100002" } }
        assertEquals("no one else's", 2, phone.texts.value.size)
        assertTrue(phone.quiet)
    }

    @Test fun aRefusedReplyIsSaidWhereItWasWritten() {
        phone.sendWorks = false
        val waiting = phone.waiting
        ui.setContent { phone.Themed { WaitingScreen(waiting, phone.systemApps, onOpenPerson = {}) } }
        appears("Ben Okoro")
        ui.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Hello")
        ui.onNodeWithText("Send to Ben").performScrollTo().performClick()
        ui.waitForIdle()
        ui.onNodeWithText(InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.send_failed)).assertExists()
        assertEquals("Hello", phone.drafts[phone.ben])
    }

    @Test fun aLongTextSaysHowManyItIs() {
        phone.drafts[phone.ben] = "नमस्ते ".repeat(12)
        openBen()
        appears("Sends as 2 texts")
        ui.runOnIdle { phone.drafts[phone.ben] = "Short" }
        ui.waitForIdle()
        ui.onNodeWithText("Sends as 2 texts").assertDoesNotExist()
        ui.onNodeWithText("Send to Ben").assertIsDisplayed()
    }

    @Test fun sharedTextIsADraftAndIsNotSent() {
        val people = phone.people
        people.sharing.value = "A link to read"
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        appears("Who is it for?")
        ui.onAllNodesWithText("Missed call").onFirst().performClick()
        appears("A link to read")
        assertTrue(phone.quiet)
        assertEquals("A link to read", phone.drafts[phone.asha])
        assertNull(people.sharing.value)
        ui.onNodeWithText("Send to Asha").performClick()
        assertEquals(1, phone.sent.size)
    }

    @Test fun sharedTextGoesAfterWhatWasHalfWritten() {
        phone.drafts[phone.ben] = "Hello"
        val people = phone.people
        people.sharing.value = "and this"
        people.open(phone.ben)
        assertEquals("Hello\nand this", phone.drafts[phone.ben])
    }

    @Test fun detailsAreShownWhenAskedFor() {
        openBen()
        ui.onNodeWithText("Email asha@example.com").assertDoesNotExist()
        ui.onNodeWithText("More").performClick()
        ui.onNodeWithText("Email asha@example.com").assertExists()
        ui.onNodeWithText("Birthday on 12 March").assertExists()
        assertTrue(phone.quiet)
    }

    private class FakeSpeech(override val onThisPhone: Boolean = true) : Speech {
        var words: (String) -> Unit = {}
        var end: (Boolean) -> Unit = {}
        var listening = false
        var handed = 0
        var cannot: () -> Unit = {}
        override fun listen(onWords: (String) -> Unit, onEnd: (Boolean) -> Unit, onCannot: () -> Unit): Boolean { words = onWords; end = onEnd; cannot = onCannot; listening = true; return true }
        override fun stop() { listening = false }
        override fun handOver(): Boolean { handed++; return true }
    }

    @Test fun whatIsSpokenIsTypedAndNothingRuns() {
        val speech = FakeSpeech()
        val type = phone.type
        ui.setContent { phone.Themed { TypeScreen(type, active = true, onFocus = {}, onOpenPerson = {}, speech = speech, onOpenAppSettings = {}, onOpenSettings = {}) } }
        ui.onNodeWithContentDescription("Speak").performClick()
        ui.onNodeWithContentDescription("Stop listening").assertExists()
        ui.runOnIdle { speech.words("call"); speech.words("call asha"); speech.end(true) }
        appears("Call Asha Rao")
        assertEquals("call asha", type.query.value)
        assertTrue("it is a row to choose, not a call", phone.quiet)
        ui.onNodeWithContentDescription("Clear text").performClick()
        ui.onNodeWithContentDescription("Speak").performClick()
        ui.onNodeWithContentDescription("Stop listening").performClick()
        assertFalse(speech.listening)
    }

    @Test fun aPhoneThatCannotListenHandsOver() {
        val speech = FakeSpeech(onThisPhone = false)
        ui.setContent { phone.Themed { TypeScreen(phone.type, active = true, onFocus = {}, onOpenPerson = {}, speech = speech, onOpenAppSettings = {}, onOpenSettings = {}) } }
        ui.onNodeWithContentDescription("Speak").performClick()
        assertEquals(1, speech.handed)
        assertFalse(speech.listening)
    }

    @Test fun aPhoneWithNoModelForItsLanguageHandsOver() {
        val speech = FakeSpeech()
        val type = phone.type
        ui.setContent { phone.Themed { TypeScreen(type, active = true, onFocus = {}, onOpenPerson = {}, speech = speech, onOpenAppSettings = {}, onOpenSettings = {}) } }
        ui.onNodeWithContentDescription("Speak").performClick()
        ui.runOnIdle { speech.cannot() }
        assertEquals(1, speech.handed)
        ui.onNodeWithContentDescription("Speak").assertExists()
    }

    @Test fun aSwipeUpOverTheSliderChangesNothing() {
        var level by mutableStateOf(60)
        ui.setContent { phone.Themed { Slider(level, "Brightness", Glyph.Sun) { level = it } } }
        val slider = ui.onNodeWithContentDescription("Brightness")
        slider.performTouchInput { swipe(Offset(width * 0.1f, height * 0.9f), Offset(width * 0.1f + 12f, -600f), 200) }
        assertEquals(60, level)
        slider.performTouchInput { click(Offset(width * 0.25f, height / 2f)) }
        assertEquals(25, level)
    }

    @Test fun backFromTheDialPadKeepsWhatIsBeingShared() {
        val people = phone.people
        people.sharing.value = "A link to read"
        people.view.value = PeopleView.DialPad
        ui.setContent { phone.Themed { PeopleScreen(people, phone.systemApps) } }
        ui.onNodeWithContentDescription("Back to people").performClick()
        appears("Who is it for?")
        assertEquals("A link to read", people.sharing.value)
        people.leave()
        assertNull(people.sharing.value)
    }

    @Test fun theHoldMenuChangesWithThePause() {
        val type = phone.type.apply { query.value = "madeup" }
        ui.setContent { phone.Themed { TypeScreen(type, active = false, onFocus = {}, onOpenPerson = {}, onOpenAppSettings = {}, onOpenSettings = {}) } }
        appears("Madeup Game")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        fun held(): List<String> {
            ui.onNodeWithText("Madeup Game").performTouchInput { longClick() }
            ui.waitForIdle()
            return phone.shown.last().actions.map { it.label }
        }
        assertTrue(context.getString(R.string.pause_add) in held())
        ui.runOnIdle { type.setPaused(phone.app, true) }
        assertTrue(context.getString(R.string.pause_remove) in held())
    }

    @Test fun onAShortScreenTheReplyAndSendAreWhole() {
        phone.sims = Sims(listOf(Sim(1, 0, "Home"), Sim(2, 1, "Work")), callsOn = 1, textsOn = 1)
        val people = phone.people.apply { view.value = PeopleView.One(phone.ben) }
        // A phone on its side, with and without the keyboard.
        var height by mutableStateOf(330.dp)
        ui.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(860.dp, height))) {
                phone.Themed { PeopleScreen(people, phone.systemApps) }
            }
        }
        // Set and not typed: the emulator's own keyboard would cover the whole of the forced size.
        people.setDraft(phone.ben, "Hi")
        appears("Send to Ben")
        // The emulator's system bars take about 125 dp of it, since the forced size shrinks everything else.
        for (h in listOf(330.dp, 260.dp)) {
            height = h
            ui.waitForIdle()
            val send = ui.onNodeWithText("Send to Ben").assertIsDisplayed()
            send.assertHeightIsAtLeast(40.dp)
            // What is drawn is all of it.
            assertEquals("$h", send.getUnclippedBoundsInRoot(), send.getBoundsInRoot())
        }
        // Everything above the reply is reached by scrolling.
        ui.onNodeWithText("Send to Ben").performClick()
        assertEquals(1, phone.sent.size)
    }

    @Test fun sharedWordsAreReadWhateverSendsThem() {
        assertEquals("Styled words", sharedText(Intent().putExtra(Intent.EXTRA_TEXT, SpannableString(" Styled words "))))
        assertEquals("Plain", sharedText(Intent().putExtra(Intent.EXTRA_TEXT, "Plain")))
        assertNull(sharedText(Intent()))
        assertNull(sharedText(Intent().putExtra(Intent.EXTRA_TEXT, "  ")))
        val broken = object : Intent() {
            override fun getCharSequenceExtra(name: String?): CharSequence? = throw BadParcelableException("made up")
            override fun getStringExtra(name: String?): String? = throw BadParcelableException("made up")
        }
        assertNull(sharedText(broken))
    }

    @Test fun twoTapsLockOnlyWhenAsked() {
        var locked = 0
        var on by mutableStateOf(false)
        val rest = phone.rest
        ui.setContent {
            phone.Themed { RestScreen(LocalDateTime.of(2026, 11, 11, 12, 0), rest, true, {}, {}, {}, {}, {}, {}, onLock = if (on) ({ locked++ }) else null) }
        }
        ui.onRoot().performTouchInput { doubleClick(percentOffset(0.9f, 0.75f)) }
        assertEquals(0, locked)
        on = true
        ui.waitForIdle()
        ui.onRoot().performTouchInput { doubleClick(percentOffset(0.9f, 0.75f)) }
        ui.waitForIdle()
        assertEquals(1, locked)
        assertTrue(phone.quiet)
    }

    @Test fun aWideRestKeepsEverythingInEveryTheme() {
        var theme by mutableStateOf(ThemeName.Serif)
        val rest = phone.rest
        ui.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(900.dp, 400.dp))) {
                phone.Themed(theme) { RestScreen(LocalDateTime.of(2026, 11, 11, 15, 6), rest, true, {}, {}, {}, {}, {}, {}) }
            }
        }
        appears("Call Asha")
        for (name in ThemeName.entries) {
            theme = name
            ui.waitForIdle()
            for (text in listOf("Call Asha", "Not this", "Type", "Waiting", "People")) ui.onNodeWithText(text).assertIsDisplayed()
        }
    }

    @Test fun onAWideScreenAPersonIsBesideTheList() {
        val people = phone.people
        ui.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(1000.dp, 700.dp))) {
                phone.Themed { PeopleScreen(people, phone.systemApps) }
            }
        }
        appears("Missed call")
        ui.onNodeWithText("Choose someone to see your texts and calls with them.").assertIsDisplayed()
        ui.onAllNodesWithText("Are we still on for Friday").onFirst().performClick()
        appears("Call Ben")
        ui.onNodeWithText("People").assertIsDisplayed()
        ui.onNodeWithText("Dial pad").performClick()
        appears("Enter a number to call")
        ui.onNodeWithText("People").assertIsDisplayed()
        assertTrue(phone.quiet)
    }
}
