package dev.oneos.launcher.domain

import java.text.Normalizer

/** T-36: the letters of the A to Z list, for the strip that jumps to one. */
object Letters {

    /** The upper-case base letter a name files under (`É` under E), or `#` for anything that is not A to Z. */
    fun of(name: String): Char {
        val first = Normalizer.normalize(name.take(1), Normalizer.Form.NFD).firstOrNull()?.uppercaseChar()
        return if (first != null && first in 'A'..'Z') first else '#'
    }

    /** Each letter once, in list order, with the position of the first name under it. */
    fun index(names: List<String>): List<Pair<Char, Int>> =
        names.withIndex().distinctBy { of(it.value) }.map { of(it.value) to it.index }
}
