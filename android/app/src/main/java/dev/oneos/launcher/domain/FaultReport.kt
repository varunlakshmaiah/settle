package dev.oneos.launcher.domain

/**
 * U-2: what a crash leaves for the user to share by hand. Only the kind of each error and the places in the code, never
 * an error's message, which can hold a typed word, a name or a number (rule 3). Pure Kotlin.
 */
object FaultReport {

    private const val MOST_CAUSES = 4
    private const val MOST_PLACES = 25

    fun of(error: Throwable, about: String): String = buildString {
        appendLine(about)
        var at: Throwable? = error
        var causes = 0
        val seen = mutableSetOf<Throwable>()
        while (at != null && causes < MOST_CAUSES && seen.add(at)) {
            appendLine((if (causes == 0) "" else "Caused by ") + at.javaClass.name)
            at.stackTrace.take(MOST_PLACES).forEach { appendLine("  at ${it.className}.${it.methodName}(${it.fileName ?: "?"}:${it.lineNumber})") }
            at = at.cause
            causes++
        }
    }.trimEnd()
}
