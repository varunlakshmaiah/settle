package dev.oneos.launcher.domain

/**
 * T-27: emoji by name, ":fire" for 🔥. The names are Unicode's own, which Java carries, so there is
 * no table to keep up to date.
 */
object Emoji {

    private val ranges = listOf(0x1F300..0x1F5FF, 0x1F600..0x1F64F, 0x1F680..0x1F6FF, 0x1F900..0x1F9FF, 0x1FA70..0x1FAFF, 0x2600..0x27BF)

    private val all: List<Pair<String, String>> by lazy {
        ranges.flatMap { it.toList() }.mapNotNull { point ->
            Character.getName(point)?.let { String(Character.toChars(point)) to it.lowercase() }
        }
    }

    /** Emoji whose name has every typed word at the start of one of its words, shortest name first. */
    fun find(words: String, limit: Int = 8): List<Pair<String, String>> {
        val typed = words.trim().lowercase().split(' ').filter { it.isNotEmpty() }
        if (typed.isEmpty()) return emptyList()
        return all.filter { (_, name) ->
            val parts = name.split(' ', '-')
            typed.all { t -> parts.any { it.startsWith(t) } }
        }.sortedBy { it.second.length }.take(limit)
    }
}
