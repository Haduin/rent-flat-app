package pl.chodan.mieszkania.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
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
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.form.FormSubmitController
import pl.chodan.mieszkania.ui.state.ActionReporter
import pl.chodan.mieszkania.ui.state.KeyedScreenLoader
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.PendingConfirm
import pl.chodan.mieszkania.ui.state.UserMessage

fun interface LoadExpenses {
    suspend operator fun invoke(month: YearMonth): ApiResult<List<ExpenseItem>>
}

/** Creates the month's costs from the active templates. */
fun interface GenerateExpenses {
    suspend operator fun invoke(month: YearMonth): ApiResult<Unit>
}

fun interface CreateExpense {
    suspend operator fun invoke(values: ExpenseValues, scopeIds: CostScopeIds): ApiResult<Unit>
}

fun interface ConfirmExpense {
    suspend operator fun invoke(confirmation: ExpenseConfirmation): ApiResult<Unit>
}

fun interface UpdateExpense {
    suspend operator fun invoke(expenseId: Int, values: ExpenseValues): ApiResult<Unit>
}

fun interface DeleteExpense {
    suspend operator fun invoke(expenseId: Int): ApiResult<Unit>
}

@HiltViewModel
class ExpensesViewModel @Inject constructor(
    private val loadExpenses: LoadExpenses,
    private val generateExpenses: GenerateExpenses,
    private val createExpense: CreateExpense,
    private val confirmExpense: ConfirmExpense,
    private val updateExpense: UpdateExpense,
    private val deleteExpense: DeleteExpense,
    private val loadScopeApartments: LoadScopeApartments,
    private val authRepository: AuthRepository,
    private val clock: Clock,
) : ViewModel() {

    private val loader = KeyedScreenLoader(
        scope = viewModelScope,
        onSessionExpired = authRepository::expireSession,
        isEmpty = List<ExpenseItem>::isEmpty,
        fetch = loadExpenses::invoke,
    )
    private val formController = FormSubmitController<ExpenseFormState, ExpenseRequest>(authRepository::expireSession)
    private val confirmController =
        FormSubmitController<ExpenseConfirmFormState, ExpenseConfirmation>(authRepository::expireSession)
    private val actions = ActionReporter(authRepository::expireSession, loader::reloadSilently)
    private val mutableGenerating = MutableStateFlow(false)
    private val mutableDetails = MutableStateFlow<ExpenseItem?>(null)
    private val mutableDelete = MutableStateFlow<PendingConfirm<ExpenseItem>?>(null)
    private var apartmentsJob: Job? = null

    val state: StateFlow<LoadState<List<ExpenseItem>>> = loader.state
    val messages: Flow<UserMessage> = merge(loader.messages, actions.messages)
    val generating: StateFlow<Boolean> = mutableGenerating.asStateFlow()
    val form: StateFlow<ExpenseFormState?> = formController.state
    val confirmForm: StateFlow<ExpenseConfirmFormState?> = confirmController.state
    val details: StateFlow<ExpenseItem?> = mutableDetails.asStateFlow()
    val delete: StateFlow<PendingConfirm<ExpenseItem>?> = mutableDelete.asStateFlow()

    /** The single entry point: a new month loads with the Loading state, a resume in the same month reloads silently. */
    fun onVisible(month: YearMonth) = loader.onVisible(month)

    fun refresh() = loader.refresh()

    fun retry() = loader.retry()

    fun generate() {
        val shownMonth = loader.key ?: return
        if (mutableGenerating.value) return
        mutableGenerating.value = true
        viewModelScope.launch {
            val result = generateExpenses(shownMonth)
            mutableGenerating.value = false
            actions.report(result, success = R.string.expenses_generated, failure = R.string.expenses_generate_failed)
        }
    }

    fun openCreateForm() {
        val shownMonth = loader.key ?: return
        formController.open(expenseForm(ExpenseFormTarget.New(defaultDueDate(shownMonth, LocalDate.now(clock)))))
        loadApartments()
    }

    fun openEditForm(expense: ExpenseItem) {
        apartmentsJob?.cancel()
        formController.open(expenseForm(ExpenseFormTarget.Edit(expense)))
    }

    fun onCategorySelect(category: CostCategory) = formController.update { it.selectCategory(category) }

    fun onAmountChange(text: String) = formController.update { it.editAmount(text) }

    fun onDueDateChange(date: LocalDate) = formController.update { it.editDueDate(date) }

    fun onInvoiceChange(text: String) = formController.update { it.editInvoice(text) }

    fun onDescriptionChange(text: String) = formController.update { it.editDescription(text) }

    fun onScopeSelect(scope: CostScope) = formController.update { it.selectScope(scope) }

    fun onApartmentSelect(apartmentId: Int) = formController.update { it.selectApartment(apartmentId) }

    fun onRoomSelect(roomId: Int) = formController.update { it.selectRoom(roomId) }

    fun onFieldBlur(field: ExpenseField) = formController.update { it.blur(field) }

    fun dismissForm() {
        formController.dismiss()
        if (null == formController.state.value) apartmentsJob?.cancel()
    }

    fun submitForm() {
        val request = formController.startSubmit() ?: return
        viewModelScope.launch {
            val result = when (request) {
                is ExpenseRequest.Create -> createExpense(request.values, request.scopeIds)
                is ExpenseRequest.Update -> updateExpense(request.expenseId, request.values)
            }
            if (!formController.finish(result)) return@launch
            val message = when (request) {
                is ExpenseRequest.Create -> R.string.expenses_created
                is ExpenseRequest.Update -> R.string.expenses_updated
            }
            actions.succeeded(message)
        }
    }

    fun openConfirmForm(expense: ExpenseItem) = confirmController.open(expenseConfirmForm(expense, LocalDate.now(clock)))

    fun onConfirmDateChange(date: LocalDate) = confirmController.update { it.editDate(date) }

    fun onConfirmAmountChange(text: String) = confirmController.update { it.editAmount(text) }

    fun onConfirmFieldBlur(field: ExpenseConfirmField) = confirmController.update { it.blur(field) }

    fun dismissConfirm() = confirmController.dismiss()

    fun submitConfirm() {
        val confirmation = confirmController.startSubmit() ?: return
        viewModelScope.launch {
            if (confirmController.finish(confirmExpense(confirmation))) actions.succeeded(R.string.expenses_confirmed)
        }
    }

    fun showDetails(expense: ExpenseItem) {
        mutableDetails.value = expense
    }

    fun dismissDetails() {
        mutableDetails.value = null
    }

    fun askDelete(expense: ExpenseItem) {
        mutableDelete.value = PendingConfirm(expense)
    }

    fun dismissDelete() {
        if (true != mutableDelete.value?.inProgress) mutableDelete.value = null
    }

    // The confirm stays open with a spinner while the request runs, then closes on either outcome.
    fun confirmDelete() {
        val pending = mutableDelete.value?.takeUnless { it.inProgress } ?: return
        mutableDelete.value = pending.copy(inProgress = true)
        viewModelScope.launch {
            val result = deleteExpense(pending.item.id)
            mutableDelete.value = null
            actions.report(result, success = R.string.expenses_deleted, failure = R.string.expenses_delete_failed)
        }
    }

    // As on web, a failed apartments load leaves the selects empty; the form stays usable for Ogólny.
    private fun loadApartments() {
        apartmentsJob?.cancel()
        apartmentsJob = viewModelScope.launch {
            when (val result = loadScopeApartments()) {
                is ApiResult.Success -> formController.update { it.withApartments(result.data) }
                ApiResult.SessionExpired -> authRepository.expireSession()
                is ApiResult.Failure -> Unit
            }
        }
    }
}
