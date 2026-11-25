package dev.oneos.launcher.domain

/** One button an app put on its notification, as far as choosing which to offer goes (W-14). */
data class NoteButton(val title: String, val calls: Boolean, val typed: Boolean)

object NoteActions {

    private val call = Regex("""\bcalls?\b""", RegexOption.IGNORE_CASE)

    /**
     * The titles of up to three buttons to offer. Never one that calls, which rule 2 keeps for controls
     * that name the person, and not one that takes typing, which has its own reply field (W-9).
     */
    fun offered(buttons: List<NoteButton>, category: String?): List<String> =
        if (category == "call" || category == "missed_call") emptyList()
        else buttons.filter { it.title.isNotBlank() && !it.calls && !it.typed && !call.containsMatchIn(it.title) }
            .map { it.title }.distinct().take(3)
}
