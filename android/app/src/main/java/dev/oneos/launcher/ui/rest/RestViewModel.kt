package dev.oneos.launcher.ui.rest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.oneos.launcher.data.CallLogRepository
import dev.oneos.launcher.domain.Recent
import dev.oneos.launcher.domain.RestCard
import dev.oneos.launcher.domain.RestCardRanker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class RestViewModel(unanswered: Flow<List<Recent>>, private val callLog: CallLogRepository) : ViewModel() {

    // Kept only while the launcher process lives: "Not this" hides a card, it does not answer it.
    private val notThese = MutableStateFlow<Set<RestCard>>(emptySet())

    /** The one item for the resting card, or null for none (R-2). */
    val card: StateFlow<RestCard?> = combine(unanswered, notThese, RestCardRanker::pick)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** R-3: show the next candidate. */
    fun notThis(card: RestCard) = notThese.update { it + card }

    fun call(number: String) = callLog.placeCall(number)
}
