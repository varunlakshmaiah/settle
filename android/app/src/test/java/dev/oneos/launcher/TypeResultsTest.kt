package dev.oneos.launcher

import android.content.ComponentName
import android.os.Parcel
import android.os.UserHandle
import dev.oneos.launcher.data.App
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.ui.type.Action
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

    private fun results(q: String) = typeResults(q, apps, emptyMap(), people, emptyList(), torchOn = false, now = 0)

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
