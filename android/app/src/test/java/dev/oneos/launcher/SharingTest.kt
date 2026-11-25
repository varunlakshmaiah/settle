package dev.oneos.launcher

import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withTimeout
import dev.oneos.launcher.data.Front
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.ui.type.TypeResult
import dev.oneos.launcher.ui.type.key
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SharingTest {

    @Test fun `every screen gets the one reading`() = runBlocking {
        val job = Job()
        var readings = 0
        val shared = Front(CoroutineScope(Dispatchers.Default + job)).share(flow { readings++; emit(readings) })
        List(5) { launch(Dispatchers.Default) { assertEquals(1, shared.first()) } }.forEach { it.join() }
        assertEquals(1, readings)
        job.cancel()
    }

    @Test fun `one activity replacing another leaves the launcher on screen`() = runBlocking {
        val front = Front(this)
        assertTrue(front.onStart())
        assertFalse("the second one is not the first on screen", front.onStart())
        assertFalse("the old one stopping leaves the new one", front.onStop())
        withTimeout(1_000) { front.awaitVisible() }
        assertTrue(front.onStop())
        assertNull(withTimeoutOrNull(100) { front.awaitVisible() })
    }

    @Test fun `two contacts with one name and number are two rows`() {
        // Two rows with one key crash the list, and with it the home screen.
        fun row(id: Long) = TypeResult.Contact(Person("Asha", listOf("5550100"), contactId = id))
        assertNotEquals(row(1).key(), row(2).key())
    }
}
