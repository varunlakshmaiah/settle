package dev.oneos.launcher.domain

/**
 * One button an app put on its notification, as far as choosing which to offer goes (W-14). [harmless]
 * is the app's own word that it marks, files or mutes; [calls] is its word that it calls.
 */
data class NoteButton(val title: String, val calls: Boolean, val typed: Boolean, val harmless: Boolean = false)

object NoteActions {

    private val call = Regex("""call|dial""", RegexOption.IGNORE_CASE)
    private val known = setOf("mark as read", "mark read", "archive", "delete", "mute", "like")

    /**
     * The titles of up to three buttons to offer. Never one that calls, which rule 2 keeps for controls
     * that name the person, and not one that takes typing, which has its own reply field (W-9). Titles
     * come in any language, so from an app that could call ([appCanCall]) only buttons known to be
     * harmless are offered.
     */
    fun offered(buttons: List<NoteButton>, category: String?, appCanCall: Boolean): List<String> =
        if (category == "call" || category == "missed_call") emptyList()
        else buttons.filter { it.title.isNotBlank() && !it.calls && !it.typed && !call.containsMatchIn(it.title) }
            .filter { !appCanCall || it.harmless || it.title.trim().lowercase() in known }
            .map { it.title }.distinct().take(3)
}
