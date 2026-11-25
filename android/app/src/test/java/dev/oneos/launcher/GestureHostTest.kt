package dev.oneos.launcher

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import dev.oneos.launcher.ui.Destination
import dev.oneos.launcher.ui.GestureHostState
import dev.oneos.launcher.ui.HoldMenu
import dev.oneos.launcher.ui.widgetSwipes
import dev.oneos.launcher.domain.WidgetColumn
import org.junit.Assert.assertEquals
import org.junit.Test

class GestureHostTest {

    private fun host() = GestureHostState().apply {
        resized(IntSize(900, 1800))
        flingSpeed = 100f
    }

    private fun GestureHostState.swipe(by: Offset, speed: Offset = Offset.Zero): Destination {
        dragBy(by)
        settle(speed)
        return destination
    }

    @Test fun aSlowDragNeedsAFifthOfTheWay() {
        assertEquals(Destination.Rest, host().swipe(Offset(0f, -300f)))
        assertEquals(Destination.Type, host().swipe(Offset(0f, -400f)))
        assertEquals(Destination.Waiting, host().swipe(Offset(0f, 400f)))
        assertEquals(Destination.Rest, host().swipe(Offset(150f, 0f)))
        assertEquals(Destination.People, host().swipe(Offset(200f, 0f)))
        assertEquals(Destination.Camera, host().swipe(Offset(-200f, 0f)))
    }

    @Test fun turningThePhoneKeepsAScreenWhereItIs() {
        val host = host().apply { swipe(Offset(0f, -1800f)) }
        host.resized(IntSize(1800, 900))
        assertEquals(Offset(0f, -900f), host.offset)
        host.resized(IntSize(900, 1800))
        assertEquals(Offset(0f, -1800f), host.offset)
    }

    @Test fun theTickComesWhereLettingGoWouldGo() {
        val host = host()
        host.dragBy(Offset(0f, -300f))
        assertEquals(false, host.crossed)
        host.dragBy(Offset(0f, -100f))
        assertEquals(true, host.crossed)
        host.dragBy(Offset(0f, 100f))
        assertEquals(false, host.crossed)
    }

    @Test fun backLeansAndNoMore() {
        val host = host().apply { swipe(Offset(0f, -1800f)) }
        host.lean(1f)
        assertEquals(Offset(0f, -1530f), host.offset)
        val rest = host()
        rest.lean(1f)
        assertEquals(Offset.Zero, rest.offset)
    }

    @Test fun comingBackNeedsAFifthOfTheWayToo() {
        fun inPeople() = host().apply { swipe(Offset(900f, 0f)) }
        assertEquals(Destination.People, inPeople().swipe(Offset(-150f, 0f)))
        assertEquals(Destination.Rest, inPeople().swipe(Offset(-200f, 0f)))
    }

    @Test fun aFlickDecidesByItsDirection() {
        assertEquals(Destination.Type, host().swipe(Offset(0f, -40f), speed = Offset(0f, -500f)))
        // Flicked back the way it came.
        assertEquals(Destination.Rest, host().swipe(Offset(0f, -700f), speed = Offset(0f, 500f)))
    }

    @Test fun aDragKeepsToTheAxisItStartedOn() {
        val host = host()
        host.dragBy(Offset(-30f, -200f))
        host.dragBy(Offset(500f, 0f))
        assertEquals(Offset(0f, -200f), host.offset)
    }

    @Test fun nothingMovesUnderSettingsOrAMenu() {
        val settings = host().apply { settingsOpen = true }
        assertEquals(Offset.Zero, settings.dragBy(Offset(0f, -700f)))
        val menu = host().apply { menu = HoldMenu("Made up", emptyList()) }
        assertEquals(Offset.Zero, menu.dragBy(Offset(0f, -700f)))
    }

    @Test fun aSwipeGivenWidgetsIsNotAnApp() {
        val swipes = mapOf("Camera" to WidgetColumn.SWIPE_VALUE, "Type" to "com.example/.Main")
        assertEquals(setOf(Destination.Camera), widgetSwipes(swipes))
    }
}
