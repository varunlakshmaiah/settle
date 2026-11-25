package dev.oneos.launcher.domain

/** N-10: the main typed commands in Hindi, as the English ones the parser reads. Null when [text] is not one. Pure Kotlin. */
object HindiWords {

    private val words = mapOf(
        "टाइमर" to "timer", "अलार्म" to "alarm", "आज" to "today", "कल" to "tomorrow", "एजेंडा" to "agenda", "टॉर्च" to "torch",
        "फोटो" to "photos", "फ़ोटो" to "photos", "सेटिंग" to "settings", "सेटिंग्स" to "settings", "मदद" to "help", "रोको" to "pause", "चलाओ" to "play",
        "अगला" to "next", "पिछला" to "previous", "वाईफाई" to "wifi", "वाई-फ़ाई" to "wifi", "ब्लूटूथ" to "bluetooth", "बैटरी" to "battery", "कॉल" to "call",
        "संदेश" to "text", "नोट" to "note", "खोजो" to "search", "नक्शा" to "map", "सिक्का" to "coin", "पासा" to "dice",
    )
    private val units = mapOf("मिनट" to "min", "घंटे" to "h", "घंटा" to "h", "सेकंड" to "s")

    private val timer = Regex("""(\d{1,4}) (मिनट|घंटे|घंटा|सेकंड) (?:का|के लिए) टाइमर(?: लगाओ| लगा दो)?""")
    private val alarm = Regex("""(?:(सुबह|शाम|रात) )?(\d{1,2})(?:[:.](\d{2}))? (?:बजे )?(?:का|के लिए)? ?अलार्म(?: लगाओ| लगा दो)?""")
    private val wake = Regex("""(?:मुझे )?(?:(सुबह|शाम|रात) )?(\d{1,2})(?:[:.](\d{2}))? बजे (?:जगाओ|जगाना|जगा देना)""")
    private val toCall = Regex("""(.+) को (?:कॉल|फोन|फ़ोन)(?: करो| लगाओ| कर दो)?""")
    private val toText = Regex("""(.+) को (?:संदेश|मैसेज)(?: करो| भेजो)?""")

    fun command(text: String): String? {
        // Its own digits first: "१० मिनट" is ten minutes.
        val line = text.trim().replace(Regex("\\s+"), " ").map { c -> if (c in '०'..'९') '0' + (c - '०') else c }.joinToString("")
        if (line.none { it in '\u0900'..'\u097F' }) return null
        timer.matchEntire(line)?.let { m -> return "timer ${m.groupValues[1]}${units.getValue(m.groupValues[2])}" }
        (alarm.matchEntire(line) ?: wake.matchEntire(line))?.let { m ->
            val half = when (m.groupValues[1]) { "सुबह" -> "am"; "शाम", "रात" -> "pm"; else -> "" }
            return "alarm ${m.groupValues[2]}:${m.groupValues[3].ifEmpty { "00" }}$half"
        }
        toCall.matchEntire(line)?.let { return "call ${it.groupValues[1]}" }
        toText.matchEntire(line)?.let { return "text ${it.groupValues[1]}" }
        val first = words[line.substringBefore(' ')] ?: return null
        val rest = line.substringAfter(' ', "")
        // A timer's unit is said after its number, as in English.
        return (first + " " + units.entries.fold(rest) { r, (hindi, english) -> r.replace(" $hindi", english) }).trim()
    }
}
