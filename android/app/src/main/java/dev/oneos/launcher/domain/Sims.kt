package dev.oneos.launcher.domain

/** One SIM in use: its place in the phone, counted from zero, and the name the phone gives it. */
data class Sim(val subscriptionId: Int, val slot: Int, val name: String)

/**
 * The SIMs in the phone and which one Android uses by default (P-15). Pure Kotlin.
 * Everything here answers null unless two or more SIMs are in use: with one SIM there is nothing to tell apart.
 */
data class Sims(
    val all: List<Sim> = emptyList(),
    /** Android's default for calls, or anything else when Android asks each time. */
    val callsOn: Int = NONE,
    val textsOn: Int = NONE,
    /** The phone has room for two SIMs, whether or not Settle may read them. */
    val twoSlots: Boolean = false,
    /** P-24: the SIM chosen for a contact, by the contact's id. */
    val chosen: Map<Long, Int> = emptyMap(),
) {
    val several: Boolean get() = all.size > 1

    /** The SIM a call placed now goes out on, or null when Android will ask. */
    val forCalls: Sim? get() = all.firstOrNull { it.subscriptionId == callsOn }.takeIf { several }
    val forTexts: Sim? get() = all.firstOrNull { it.subscriptionId == textsOn }.takeIf { several }

    /** The SIM chosen for [person], or null when none was or it is not in the phone now. */
    fun chosenFor(person: Person?): Sim? = all.firstOrNull { it.subscriptionId == chosen[person?.contactId] }.takeIf { several }

    /** The SIM a call to [person] goes out on: the one chosen for them, or Android's, or null when Android asks. */
    fun forCallsTo(person: Person?): Sim? = chosenFor(person) ?: forCalls
    fun forTextsTo(person: Person?): Sim? = chosenFor(person) ?: forTexts

    /** The SIM a past call used. Android records it as the subscription's number, as text. */
    fun ofCall(account: String?): Sim? = all.firstOrNull { it.subscriptionId.toString() == account }.takeIf { several }

    fun ofText(subscription: Int): Sim? = all.firstOrNull { it.subscriptionId == subscription }.takeIf { several }

    companion object {
        const val NONE = -1
    }
}
