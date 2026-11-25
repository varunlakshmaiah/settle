package dev.oneos.launcher.domain

import java.util.Random

/** T-46: something left to chance. Worked out when its row is chosen, not while it is typed. Pure Kotlin. */
sealed interface Chance {
    data object Coin : Chance
    data class Roll(val count: Int, val sides: Int) : Chance
    data class Pick(val from: List<String>) : Chance
    data class Password(val length: Int) : Chance

    companion object {
        private val roll = Regex("""(?:roll|dice)\s+(\d{0,2})d(\d{1,3})""")
        private val password = Regex("""password(?:\s+(\d{1,2}))?""")
        private val pick = Regex("""pick\s+(\S.*)""", RegexOption.IGNORE_CASE)
        // No letters or digits that look alike, since a password is sometimes read and typed.
        private const val LETTERS = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789-_!@#%+="

        /** What [typed] asks for, or null. [typed] keeps its capitals, for the names to pick from. */
        fun parse(typed: String): Chance? {
            val line = typed.lowercase()
            if (line == "coin" || line == "flip a coin" || line == "toss a coin") return Coin
            if (line == "dice" || line == "roll" || line == "roll a die" || line == "roll a dice") return Roll(1, 6)
            roll.matchEntire(line)?.let { m ->
                val count = m.groupValues[1].ifEmpty { "1" }.toInt()
                val sides = m.groupValues[2].toInt()
                return if (count in 1..20 && sides in 2..100) Roll(count, sides) else null
            }
            password.matchEntire(line)?.let { m ->
                return Password(m.groupValues[1].ifEmpty { "16" }.toInt()).takeIf { it.length in 8..64 }
            }
            pick.matchEntire(typed)?.let { m ->
                val from = m.groupValues[1].split(Regex(""",|\s+or\s+""")).map(String::trim).filter(String::isNotEmpty)
                return if (from.size >= 2) Pick(from) else null
            }
            return null
        }

        /** The outcome in words. [random] is a secure one for a password. */
        fun happen(chance: Chance, random: Random, heads: String = "Heads", tails: String = "Tails"): String = when (chance) {
            Coin -> if (random.nextBoolean()) heads else tails
            is Roll -> List(chance.count) { random.nextInt(chance.sides) + 1 }
                .let { if (it.size == 1) it[0].toString() else it.joinToString(" + ") + " = " + it.sum() }
            is Pick -> chance.from[random.nextInt(chance.from.size)]
            is Password -> String(CharArray(chance.length) { LETTERS[random.nextInt(LETTERS.length)] })
        }
    }
}
