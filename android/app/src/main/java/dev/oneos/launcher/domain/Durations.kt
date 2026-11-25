package dev.oneos.launcher.domain

/** A length of time as a timer row says it: "10 min", "1 h 30 min", "45 s" (K-1). */
fun durationText(seconds: Int): String = listOf(seconds / 3600 to "h", seconds % 3600 / 60 to "min", seconds % 60 to "s")
    .filter { it.first > 0 }.joinToString(" ") { "${it.first} ${it.second}" }
