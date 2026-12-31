package dev.oneos.launcher.domain

import java.text.Normalizer

/** Local matching over names, tolerant of partial names and typos (T-3). Pure Kotlin. */
object Search {

    private val accents = Regex("[\\u0300-\\u036f]")
    private val wordBreak = Regex("[^\\p{L}\\p{N}]+")
    private val camelBreak = Regex("(?<=\\p{Ll})(?=\\p{Lu})")

    /** A name taken apart once, since every letter typed is matched against every name. */
    private class Name(val whole: String, val words: List<String>, val initials: String, val latin: Name? = null)

    // Every name is matched on every letter, always in the same order. Fewer places than names, and an LRU misses every
    // time: each name is taken apart and transliterated again on each letter. About 200 bytes a name.
    private const val MAX_CACHED_NAMES = 20_000

    // In memory only. Names change rarely; bounded LRU so renamed and removed ones do not pile up.
    private val names = object : LinkedHashMap<String, Name>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Name>?): Boolean = size > MAX_CACHED_NAMES
    }

    private fun prepared(text: String): Name {
        synchronized(names) { names[text] }?.let { return it }
        val plain = plain(text)
        val whole = plain.lowercase()
        // T-54: a name in another script is also found as it sounds in English letters.
        val sound = if (whole.all { it.code < 0x250 }) null else toLatin?.invoke(text)?.let { short(plain(it).lowercase()) }?.takeIf { s -> s.any { it in 'a'..'z' } }
        val latin = sound?.let { Name(it, it.split(wordBreak).filter { w -> w.isNotEmpty() }, "") }
        return Name(whole, whole.split(wordBreak).filter { it.isNotEmpty() }, initials(plain), latin).also {
            synchronized(names) { names[text] = it }
        }
    }

    /** Puts a name into English letters by its sound, where the phone can. Set once, when Settle starts. */
    @Volatile
    var toLatin: ((String) -> String)? = null

    // A long vowel is typed once or twice as people please: "maa" and "ma", "deepak" and "dipak".
    private fun short(text: String) = text.replace("aa", "a").replace("ee", "i").replace("oo", "u")

    /** How well [query] matches [name]. Lower is better, null is no match. */
    fun score(query: String, name: String): Int? = score(plain(query.trim()).lowercase(), prepared(name))

    private fun score(q: String, name: Name): Int? {
        val own = alone(q, name)
        val other = name.latin?.let { alone(short(q), it) }
        return if (own == null) other else if (other == null) own else minOf(own, other)
    }

    private fun alone(q: String, name: Name): Int? {
        if (q.isEmpty() || name.whole.startsWith(q)) return 0
        if (name.words.any { it.startsWith(q) }) return 1
        // T-17: initials, "gm" for Google Maps and "yt" for YouTube.
        if (q.length >= 2 && name.initials.startsWith(q)) return 1
        if (q in name.whole) return 2
        // Short text gets no typo allowance: one edit in three letters matches almost anything.
        val allowedTypos = when {
            q.length < 4 -> 0
            q.length < 7 -> 1
            else -> 2
        }
        if (allowedTypos > 0 && (name.words.any { closeToStart(q, it, allowedTypos) } || closeToStart(q, name.whole, allowedTypos))) return 3
        if (isSubsequence(q, name.whole)) return 4
        return null
    }

    /**
     * The items matching [query], best first. Among equally good matches, the one with the higher
     * [weight] comes first (T-9), then alphabetical order. An empty query gives everything in
     * alphabetical order, whatever the weights.
     */
    fun <T> rank(query: String, items: List<T>, weight: (T) -> Int = { 0 }, name: (T) -> String): List<T> {
        val weighted = query.isNotBlank()
        val q = plain(query.trim()).lowercase()
        return items.mapNotNull { item -> score(q, prepared(name(item)))?.let { it to item } }
            .sortedWith(compareBy({ it.first }, { if (weighted) -weight(it.second) else 0 }, { name(it.second).lowercase() }))
            .map { it.second }
    }

    /** Without its accents, so "zoe" finds Zoë. Only Latin-style marks go: the vowel signs of other scripts are letters. */
    internal fun plain(text: String): String =
        if (text.all { it.code < 0x80 }) text else Normalizer.normalize(text, Normalizer.Form.NFD).replace(accents, "")

    private fun initials(name: String): String =
        name.split(wordBreak).flatMap { it.split(camelBreak) }.filter { it.isNotEmpty() }.joinToString("") { it.take(1).lowercase() }

    private fun isSubsequence(q: String, n: String): Boolean {
        var i = 0
        for (c in n) if (i < q.length && c == q[i]) i++
        return i == q.length
    }

    /** Whether at most [allowed] edits (insert, delete, replace, swap neighbours) turn [q] into some start of [word]. */
    private fun closeToStart(q: String, word: String, allowed: Int): Boolean {
        val length = minOf(word.length, q.length + 2)
        var before = IntArray(length + 1)
        var last = IntArray(length + 1) { it }
        var row = IntArray(length + 1)
        for (i in 1..q.length) {
            row[0] = i
            var least = i
            for (j in 1..length) {
                val cost = if (q[i - 1] == word[j - 1]) 0 else 1
                var edits = minOf(last[j] + 1, row[j - 1] + 1, last[j - 1] + cost)
                if (i > 1 && j > 1 && q[i - 1] == word[j - 2] && q[i - 2] == word[j - 1]) edits = minOf(edits, before[j - 2] + 1)
                row[j] = edits
                least = minOf(least, edits)
            }
            // A later row can be one better than the row before last, through a swap, and no more.
            if (least > allowed && last.min() > allowed) return false
            val spare = before
            before = last
            last = row
            row = spare
        }
        return last.min() <= allowed
    }
}
