package dev.oneos.launcher.ui.type

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.oneos.launcher.data.App
import dev.oneos.launcher.data.AppsRepository
import dev.oneos.launcher.data.ContactsRepository
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.domain.Search
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

sealed interface TypeResult {
    data class Contact(val person: Person) : TypeResult
    data class Installed(val app: App) : TypeResult
}

class TypeViewModel(private val apps: AppsRepository, contacts: ContactsRepository) : ViewModel() {

    val query = MutableStateFlow("")

    /**
     * People first, then apps (T-2), each best match first. With an empty query, every app in
     * alphabetical order and no people (T-6). People appear only once contacts may be read, which
     * is asked for in People, not here.
     */
    val results: StateFlow<List<TypeResult>> = combine(apps.apps, contacts.contacts, query) { allApps, people, q ->
        val matchingPeople = if (q.isBlank()) emptyList() else Search.rank(q, people, Person::name)
        matchingPeople.map(TypeResult::Contact) + Search.rank(q, allApps, App::name).map(TypeResult::Installed)
    }
        .flowOn(Dispatchers.Default)
        // Eagerly, so the list is ready before the first swipe up and stays current.
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    suspend fun icon(app: App): ImageBitmap? = apps.icon(app)

    fun open(app: App) = apps.launch(app)
}
