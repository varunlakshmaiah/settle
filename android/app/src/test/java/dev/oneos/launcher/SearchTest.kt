package dev.oneos.launcher

import dev.oneos.launcher.domain.Search
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SearchTest {

    private val apps = listOf("Settings", "Camera", "Calculator", "Google Maps", "Clock", "Calendar", "WhatsApp")

    private fun rank(query: String) = Search.rank(query, apps) { it }

    @Test fun emptyQueryListsEverythingAlphabetically() =
        assertEquals(apps.sortedBy { it.lowercase() }, rank(""))

    @Test fun partialNameMatchesFromTheStart() =
        assertEquals(listOf("Calculator", "Calendar"), rank("cal"))

    @Test fun shortTextGetsNoTypoAllowance() =
        assertEquals(listOf("Camera"), Search.rank("cam", listOf("Amazon", "Compass", "Game Center", "Camera")) { it })

    @Test fun startOfNameBeatsStartOfLaterWordBeatsMiddle() =
        assertEquals(listOf("map", "Google Maps", "Roadmap"), Search.rank("map", listOf("Roadmap", "Google Maps", "map")) { it })

    @Test fun caseAndSurroundingSpacesAreIgnored() =
        assertEquals("WhatsApp", rank("  WHATS ").first())

    @Test fun swappedLettersStillMatch() {
        assertEquals("Calculator", rank("clac").first())
        assertEquals("Camera", rank("cmaera").first())
    }

    @Test fun oneWrongLetterStillMatches() =
        assertEquals("Settings", rank("setings").first())

    @Test fun exactStartRanksAboveTypoMatch() =
        assertEquals("Clock", rank("clo").first())

    @Test fun unrelatedTextMatchesNothing() {
        assertEquals(emptyList<String>(), rank("zzz"))
        assertNull(Search.score("xq", "Camera"))
    }
}
