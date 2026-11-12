package dev.oneos.launcher

import android.content.ComponentName
import android.os.Parcel
import android.os.UserHandle
import dev.oneos.launcher.data.App
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.ui.type.Action
import dev.oneos.launcher.ui.type.TypeExtras
import dev.oneos.launcher.ui.type.TypeResult
import dev.oneos.launcher.ui.type.typeResults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Made-up apps and people. Android's own classes are empty stand-ins here; only the names matter.
class TypeResultsTest {

    private fun app(name: String) = App(name, ComponentName("made.up", name), UserHandle(null as Parcel?))
    private val apps = listOf(app("Clock"), app("Mi 11"), app("Torchlight"), app("Asha Music"))
    private val people = listOf(Person("Asha Rao", listOf("5550100001")))

    private fun results(q: String, extras: TypeExtras = TypeExtras()) =
        typeResults(q, apps, emptyMap(), people, emptyList(), torchOn = false, now = 0, extras = extras)

    @Test fun aTypedNumberOffersCopyFirstSoEnterNeverCalls() {
        val rows = results("+91 98765-43210").filterIsInstance<TypeResult.Run>().map { it.action }
        assertEquals(Action.CopyNumber("+919876543210"), rows.first())
        assertTrue(Action.CallNumber("+919876543210") in rows)
        assertTrue(Action.TextNumber("+919876543210") in rows)
    }

    @Test fun anAliasPutsItsAppFirst() {
        val clock = apps.first { it.name == "Clock" }
        val rows = results("t", TypeExtras(aliases = mapOf("t" to clock.key)))
        assertEquals(clock, (rows.first() as TypeResult.Installed).app)
        assertEquals(1, rows.count { it is TypeResult.Installed && it.app == clock })
    }

    @Test fun aQuickLinkFillsInTheWordsAfterIt() {
        val rows = results("gh one os", TypeExtras(links = mapOf("gh" to "https://github.com/{query}")))
        assertEquals(Action.OpenLink("gh", "https://github.com/one%20os"), (rows.first() as TypeResult.Run).action)
    }

    @Test fun anAppNameThenWordsSearchesInsideTheApp() {
        val clock = apps.first { it.name == "Clock" }
        val rows = results("clock paris", TypeExtras(searchable = setOf(clock.component.packageName)))
        assertEquals(Action.SearchIn(clock, "paris"), (rows.first() as TypeResult.Run).action)
    }

    @Test fun aSnippetIsFoundByName() {
        val rows = results("addr", TypeExtras(snippets = mapOf("Address" to "1 Main St")))
        assertEquals(Action.CopySnippet("Address", "1 Main St"), (rows.first() as TypeResult.Run).action)
    }

    @Test fun peopleCalledMostComeFirstAmongEqualMatches() {
        val two = listOf(Person("Ana One", listOf("5550100011")), Person("Ana Two", listOf("5550100012")))
        val rows = typeResults("ana", apps, emptyMap(), two, emptyList(), torchOn = false, now = 0,
            extras = TypeExtras(contactWeight = mapOf("5550100012" to 3)))
        assertEquals("Ana Two", (rows.first() as TypeResult.Contact).person.name)
    }

    @Test fun aCommandComesBeforePeopleAndPeopleBeforeApps() {
        val torch = results("torch")
        assertEquals(TypeResult.Run(Action.SetTorch(true)), torch.first())
        assertTrue(torch.last() is TypeResult.Installed)

        val asha = results("asha")
        assertTrue(asha[0] is TypeResult.Contact)
        assertEquals("Asha Music", (asha[1] as TypeResult.Installed).app.name)
    }

    @Test fun anAppAndMinutesIsASessionOnlyWhenTheLineIsNotAnAppsName() {
        val session = results("clock 20").single() as TypeResult.Run
        assertEquals(20, (session.action as Action.OpenFor).minutes)

        // "Mi 11" is an app. It opens; it is not "Mi" for eleven minutes.
        assertEquals("Mi 11", (results("mi 11").single() as TypeResult.Installed).app.name)
    }

    @Test fun nothingTypedListsEveryAppAndNothingElse() {
        assertEquals(listOf("Asha Music", "Clock", "Mi 11", "Torchlight"), results("").map { (it as TypeResult.Installed).app.name })
    }
}
