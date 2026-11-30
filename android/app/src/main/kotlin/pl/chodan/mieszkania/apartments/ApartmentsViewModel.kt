package pl.chodan.mieszkania.apartments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.form.FormSubmitController
import pl.chodan.mieszkania.ui.state.ActionReporter
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.ScreenLoader
import pl.chodan.mieszkania.ui.state.UserMessage

/** The apartments with their rooms and occupancy, from the apartments and contracts queries. */
fun interface LoadApartmentsOverview {
    suspend operator fun invoke(): ApiResult<List<ApartmentItem>>
}

/** Succeeds with the created apartment's id. */
fun interface CreateApartment {
    suspend operator fun invoke(name: String): ApiResult<Int>
}

@HiltViewModel
class ApartmentsViewModel @Inject constructor(
    loadApartmentsOverview: LoadApartmentsOverview,
    private val createApartment: CreateApartment,
    authRepository: AuthRepository,
) : ViewModel() {

    private val loader = ScreenLoader(
        scope = viewModelScope,
        onSessionExpired = authRepository::expireSession,
        isEmpty = List<ApartmentItem>::isEmpty,
        fetch = { loadApartmentsOverview() },
    )
    private val nameFormController =
        FormSubmitController<NameFormState, NameRequest>(onSessionExpired = authRepository::expireSession)
    private val actions = ActionReporter(authRepository::expireSession, loader::reloadSilently)
    private val mutableOpenApartment = Channel<Int>(Channel.BUFFERED)

    val state: StateFlow<LoadState<List<ApartmentItem>>> = loader.state
    val messages: Flow<UserMessage> = merge(loader.messages, actions.messages)
    val nameForm: StateFlow<NameFormState?> = nameFormController.state

    /** The id of a just-created apartment, whose detail the screen opens (web selects it). */
    val openApartment: Flow<Int> = mutableOpenApartment.receiveAsFlow()

    fun onVisible() = loader.onVisible()

    fun refresh() = loader.refresh()

    fun retry() = loader.retry()

    fun openCreateForm() = nameFormController.open(nameForm(NameFormTarget.NewApartment))

    fun onNameChange(value: String) = nameFormController.update { it.edit(value) }

    fun onNameBlur() = nameFormController.update { it.blur() }

    fun dismissNameForm() = nameFormController.dismiss()

    fun submitName() {
        val (_, name) = nameFormController.startSubmit() ?: return
        viewModelScope.launch {
            val result = createApartment(name)
            if (nameFormController.finish(result) && result is ApiResult.Success) {
                actions.succeeded(R.string.common_saved)
                mutableOpenApartment.send(result.data)
            }
        }
    }
}
