package dev.oneos.launcher.domain

/** R-8: the link to a meeting in an event's place or notes. Pure Kotlin. */
object Meetings {

    // The host is matched whole, so a page that only mentions a meeting service is not taken for one.
    private val link = Regex(
        """https://(?:meet\.google\.com|(?:[\w-]+\.)?zoom\.us/(?:j|my|w|s)|teams\.microsoft\.com/(?:l/meetup-join|meet)|teams\.live\.com/meet""" +
            """|(?:[\w-]+\.)?webex\.com|meet\.jit\.si)/[^\s<>"')\]]+""",
        RegexOption.IGNORE_CASE,
    )

    fun link(vararg texts: String?): String? =
        texts.firstNotNullOfOrNull { text -> text?.let(link::find)?.value?.trimEnd('.', ',', ';') }

    private const val BEFORE = 15L * 60 * 1000
    internal const val AFTER = 10L * 60 * 1000

    /** Whether [event] is about to start, or just has, and can be joined. */
    fun joinable(event: CalendarEvent, now: Long): Boolean = event.link != null && now in event.begin - BEFORE..event.begin + AFTER
}
