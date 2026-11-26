package pl.chodan.mieszkania.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.expenses.CostCategory
import pl.chodan.mieszkania.expenses.CostScope
import pl.chodan.mieszkania.expenses.LoadScopeApartments
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.form.FormSubmitController
import pl.chodan.mieszkania.ui.state.ActionReporter
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.PendingConfirm
import pl.chodan.mieszkania.ui.state.ScreenLoader
import pl.chodan.mieszkania.ui.state.UserMessage

fun interface LoadTemplates {
    suspend operator fun invoke(): ApiResult<List<TemplateItem>>
}

fun interface CreateTemplate {
    suspend operator fun invoke(values: TemplateValues): ApiResult<Unit>
}

fun interface UpdateTemplate {
    suspend operator fun invoke(templateId: Int, values: TemplateValues): ApiResult<Unit>
}

/** The backend keeps a removed template (its generated costs point at it) and only deactivates it. */
fun interface DisableTemplate {
    suspend operator fun invoke(templateId: Int): ApiResult<Unit>
}

@HiltViewModel
class TemplatesViewModel @Inject constructor(
    loadTemplates: LoadTemplates,
    private val createTemplate: CreateTemplate,
    private val updateTemplate: UpdateTemplate,
    private val disableTemplate: DisableTemplate,
    private val loadScopeApartments: LoadScopeApartments,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val loader = ScreenLoader(
        scope = viewModelScope,
        onSessionExpired = authRepository::expireSession,
        isEmpty = List<TemplateItem>::isEmpty,
        fetch = { loadTemplates() },
    )
    private val formController = FormSubmitController<TemplateFormState, TemplateRequest>(authRepository::expireSession)
    private val actions = ActionReporter(authRepository::expireSession, loader::reloadSilently)
    private val mutableDisable = MutableStateFlow<PendingConfirm<TemplateItem>?>(null)
    private var apartmentsJob: Job? = null

    val state: StateFlow<LoadState<List<TemplateItem>>> = loader.state
    val messages: Flow<UserMessage> = merge(loader.messages, actions.messages)
    val form: StateFlow<TemplateFormState?> = formController.state
    val disable: StateFlow<PendingConfirm<TemplateItem>?> = mutableDisable.asStateFlow()

    fun onVisible() = loader.onVisible()

    fun refresh() = loader.refresh()

    fun retry() = loader.retry()

    fun openCreateForm() = openForm(TemplateFormTarget.New)

    fun openEditForm(template: TemplateItem) = openForm(TemplateFormTarget.Edit(template))

    fun onCategorySelect(category: CostCategory) = formController.update { it.selectCategory(category) }

    fun onAmountChange(text: String) = formController.update { it.editAmount(text) }

    fun onDayChange(text: String) = formController.update { it.editDay(text) }

    fun onScopeSelect(scope: CostScope) = formController.update { it.selectScope(scope) }

    fun onApartmentSelect(apartmentId: Int) = formController.update { it.selectApartment(apartmentId) }

    fun onRoomSelect(roomId: Int) = formController.update { it.selectRoom(roomId) }

    fun onFieldBlur(field: TemplateField) = formController.update { it.blur(field) }

    fun dismissForm() {
        formController.dismiss()
        if (null == formController.state.value) apartmentsJob?.cancel()
    }

    fun submitForm() {
        val request = formController.startSubmit() ?: return
        viewModelScope.launch {
            val result = when (request) {
                is TemplateRequest.Create -> createTemplate(request.values)
                is TemplateRequest.Update -> updateTemplate(request.templateId, request.values)
            }
            if (!formController.finish(result)) return@launch
            val message = when (request) {
                is TemplateRequest.Create -> R.string.templates_created
                is TemplateRequest.Update -> R.string.templates_updated
            }
            actions.succeeded(message)
        }
    }

    fun askDisable(template: TemplateItem) {
        mutableDisable.value = PendingConfirm(template)
    }

    fun dismissDisable() {
        if (true != mutableDisable.value?.inProgress) mutableDisable.value = null
    }

    // The confirm stays open with a spinner while the request runs, then closes on either outcome.
    fun confirmDisable() {
        val pending = mutableDisable.value?.takeUnless { it.inProgress } ?: return
        mutableDisable.value = pending.copy(inProgress = true)
        viewModelScope.launch {
            val result = disableTemplate(pending.item.id)
            mutableDisable.value = null
            actions.report(result, success = R.string.templates_disabled, failure = R.string.templates_disable_failed)
        }
    }

    // As on web, a failed apartments load leaves the selects empty; the form stays usable for Ogólny.
    private fun openForm(target: TemplateFormTarget) {
        apartmentsJob?.cancel()
        formController.open(templateForm(target))
        apartmentsJob = viewModelScope.launch {
            when (val result = loadScopeApartments()) {
                is ApiResult.Success -> formController.update { it.withApartments(result.data) }
                ApiResult.SessionExpired -> authRepository.expireSession()
                is ApiResult.Failure -> Unit
            }
        }
    }
}
