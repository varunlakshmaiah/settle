package dev.oneos.launcher

import dev.oneos.launcher.domain.PlacedWidget
import dev.oneos.launcher.domain.WidgetColumn
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetsTest {

    private val a = PlacedWidget(12, 180)
    private val b = PlacedWidget(7, 110)

    @Test fun roundTrip() = assertEquals(listOf(a, b), WidgetColumn.decode(WidgetColumn.encode(listOf(a, b))))

    @Test fun badEntriesAreDropped() {
        assertEquals(emptyList<PlacedWidget>(), WidgetColumn.decode(null))
        assertEquals(emptyList<PlacedWidget>(), WidgetColumn.decode(""))
        assertEquals(listOf(a), WidgetColumn.decode("x:y,5,12:180,:"))
    }

    @Test fun moveStaysInBounds() {
        assertEquals(listOf(b, a), WidgetColumn.move(listOf(a, b), 12, +1))
        assertEquals(listOf(a, b), WidgetColumn.move(listOf(a, b), 12, -1))
    }

    @Test fun resizeAndRemove() {
        assertEquals(listOf(PlacedWidget(12, 240), b), WidgetColumn.resize(listOf(a, b), 12, 240))
        assertEquals(listOf(b), WidgetColumn.remove(listOf(a, b), 12))
    }
}
