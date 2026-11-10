package dev.oneos.launcher.ui.type

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.oneos.launcher.data.App
import dev.oneos.launcher.data.AppsRepository
import dev.oneos.launcher.domain.Search
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

class TypeViewModel(private val apps: AppsRepository) : ViewModel() {

    val query = MutableStateFlow("")

    /** Best match first. With an empty query, every app in alphabetical order (T-6). */
    val results: StateFlow<List<App>> = combine(apps.apps, query) { all, q -> Search.rank(q, all, App::name) }
        .flowOn(Dispatchers.Default)
        // Eagerly, so the list is ready before the first swipe up and stays current.
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    suspend fun icon(app: App): ImageBitmap? = apps.icon(app)

    fun open(app: App) = apps.launch(app)

    /** Enter runs the top result (T-5). Does nothing until something is typed. */
    fun openTop() {
        if (query.value.isNotBlank()) results.value.firstOrNull()?.let(::open)
    }
}
