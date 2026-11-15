package dev.oneos.launcher

import dev.oneos.launcher.domain.Letters
import org.junit.Assert.assertEquals
import org.junit.Test

class LettersTest {

    @Test fun baseLetterOrHash() {
        assertEquals('E', Letters.of("Éclair"))
        assertEquals('G', Letters.of("gmail"))
        assertEquals('#', Letters.of("1Password"))
        assertEquals('#', Letters.of("微信"))
        assertEquals('#', Letters.of(""))
    }

    @Test fun firstPositionOfEachLetterOnly() {
        assertEquals(
            listOf('#' to 0, 'A' to 1, 'C' to 3),
            Letters.index(listOf("1Password", "Asha", "Atlas", "Calendar", "Camera")),
        )
    }
}
