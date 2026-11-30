package pl.chodan.mieszkania.persons

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.form.FormSubmitController
import pl.chodan.mieszkania.ui.state.ActionReporter
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.ScreenLoader
import pl.chodan.mieszkania.ui.state.UserMessage

fun interface LoadPersons {
    suspend operator fun invoke(): ApiResult<List<PersonItem>>
}

fun interface CreatePerson {
    suspend operator fun invoke(values: PersonValues): ApiResult<Unit>
}

fun interface UpdatePerson {
    suspend operator fun invoke(personId: Int, values: PersonValues, status: String): ApiResult<Unit>
}

/** The list filters of web `PersonsPage`: the search box and "Tylko z aktywną umową", on by default. */
data class PersonsFilter(val search: String = "", val onlyResidents: Boolean = true) {
    private val needle: String get() = search.trim().lowercase()

    fun apply(persons: List<PersonItem>): List<PersonItem> = persons
        .filter { !onlyResidents || it.isResident }
        .filter { matches(it) }

    @get:StringRes
    val emptyText: Int get() = if (needle.isEmpty()) R.string.persons_empty else R.string.persons_empty_search

    private fun matches(person: PersonItem): Boolean = needle.isEmpty() ||
        person.fullName.lowercase().contains(needle) ||
        true == person.documentNumber?.lowercase()?.contains(needle)
}

@HiltViewModel
class PersonsViewModel @Inject constructor(
    loadPersons: LoadPersons,
    private val createPerson: CreatePerson,
    private val updatePerson: UpdatePerson,
    authRepository: AuthRepository,
) : ViewModel() {

    private val loader = ScreenLoader(
        scope = viewModelScope,
        onSessionExpired = authRepository::expireSession,
        fetch = { loadPersons() },
    )
    private val formController = FormSubmitController<PersonFormState, PersonRequest>(authRepository::expireSession)
    private val mutableFilter = MutableStateFlow(PersonsFilter())
    private val actions = ActionReporter(authRepository::expireSession, loader::reloadSilently)

    val filter: StateFlow<PersonsFilter> = mutableFilter.asStateFlow()

    /** The loaded persons after the filters; a filter that leaves nobody is the empty state. */
    val state: StateFlow<LoadState<List<PersonItem>>> = combine(loader.state, mutableFilter) { state, filter ->
        if (state is LoadState.Content) {
            val shown = filter.apply(state.data)
            if (shown.isEmpty()) LoadState.Empty(state.isRefreshing) else LoadState.Content(shown, state.isRefreshing)
        } else {
            state
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LoadState.Loading)

    val messages: Flow<UserMessage> = merge(loader.messages, actions.messages)
    val form: StateFlow<PersonFormState?> = formController.state

    fun onVisible() = loader.onVisible()

    fun refresh() = loader.refresh()

    fun retry() = loader.retry()

    fun onSearchChange(value: String) = mutableFilter.update { it.copy(search = value) }

    fun onOnlyResidentsChange(value: Boolean) = mutableFilter.update { it.copy(onlyResidents = value) }

    fun openCreateForm() = formController.open(personForm(PersonFormTarget.New))

    fun openEditForm(person: PersonItem) = formController.open(personForm(PersonFormTarget.Edit(person)))

    fun onFieldChange(field: PersonField, value: String) = formController.update { it.edit(field, value) }

    fun onFieldBlur(field: PersonField) = formController.update { it.blur(field) }

    fun dismissForm() = formController.dismiss()

    fun submitForm() {
        val request = formController.startSubmit() ?: return
        viewModelScope.launch {
            val result = when (request) {
                is PersonRequest.Create -> createPerson(request.values)
                is PersonRequest.Update -> updatePerson(request.personId, request.values, request.status)
            }
            if (!formController.finish(result)) return@launch
            val message = when (request) {
                is PersonRequest.Create -> {
                    // A new person has no contract yet, so "Tylko z aktywną umową" would hide them (as on web).
                    onOnlyResidentsChange(false)
                    R.string.persons_created
                }
                is PersonRequest.Update -> R.string.persons_updated
            }
            actions.succeeded(message)
        }
    }
}
