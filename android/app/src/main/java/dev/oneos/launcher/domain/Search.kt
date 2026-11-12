package dev.oneos.launcher.domain

/** Local matching over names, tolerant of partial names and typos (T-3). Pure Kotlin. */
object Search {

    private val wordBreak = Regex("[^\\p{L}\\p{N}]+")
    private val camelBreak = Regex("(?<=\\p{Ll})(?=\\p{Lu})")

    /** How well [query] matches [name]. Lower is better, null is no match. */
    fun score(query: String, name: String): Int? {
        val q = query.trim().lowercase()
        val n = name.lowercase()
        if (q.isEmpty() || n.startsWith(q)) return 0
        val words = n.split(wordBreak).filter { it.isNotEmpty() }
        if (words.any { it.startsWith(q) }) return 1
        // T-17: initials, "gm" for Google Maps and "yt" for YouTube.
        if (q.length >= 2 && initials(name).startsWith(q)) return 1
        if (q in n) return 2
        // Short text gets no typo allowance: one edit in three letters matches almost anything.
        val allowedTypos = when {
            q.length < 4 -> 0
            q.length < 7 -> 1
            else -> 2
        }
        if (allowedTypos > 0 && (words + n).any { typosAgainstStart(q, it) <= allowedTypos }) return 3
        if (isSubsequence(q, n)) return 4
        return null
    }

    /**
     * The items matching [query], best first. Among equally good matches, the one with the higher
     * [weight] comes first (T-9), then alphabetical order. An empty query gives everything in
     * alphabetical order, whatever the weights.
     */
    fun <T> rank(query: String, items: List<T>, weight: (T) -> Int = { 0 }, name: (T) -> String): List<T> {
        val weighted = query.isNotBlank()
        return items.mapNotNull { item -> score(query, name(item))?.let { it to item } }
            .sortedWith(compareBy({ it.first }, { if (weighted) -weight(it.second) else 0 }, { name(it.second).lowercase() }))
            .map { it.second }
    }

    private fun initials(name: String): String =
        name.split(wordBreak).flatMap { it.split(camelBreak) }.filter { it.isNotEmpty() }.joinToString("") { it.take(1).lowercase() }

    private fun isSubsequence(q: String, n: String): Boolean {
        var i = 0
        for (c in n) if (i < q.length && c == q[i]) i++
        return i == q.length
    }

    /** Fewest edits (insert, delete, replace, swap neighbours) turning [q] into some start of [word]. */
    private fun typosAgainstStart(q: String, word: String): Int {
        val w = word.take(q.length + 2)
        val d = Array(q.length + 1) { IntArray(w.length + 1) }
        for (i in 0..q.length) d[i][0] = i
        for (j in 0..w.length) d[0][j] = j
        for (i in 1..q.length) for (j in 1..w.length) {
            val cost = if (q[i - 1] == w[j - 1]) 0 else 1
            d[i][j] = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
            if (i > 1 && j > 1 && q[i - 1] == w[j - 2] && q[i - 2] == w[j - 1]) {
                d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
            }
        }
        return d[q.length].min()
    }
}
