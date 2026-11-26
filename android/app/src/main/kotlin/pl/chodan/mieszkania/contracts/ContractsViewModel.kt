package pl.chodan.mieszkania.contracts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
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

fun interface LoadContracts {
    suspend operator fun invoke(): ApiResult<List<ContractItem>>
}

/** The persons without an active contract: the possible tenants of a new one. */
fun interface LoadNonResidents {
    suspend operator fun invoke(): ApiResult<List<TenantOption>>
}

/** The rooms with no active contract during [period]. */
fun interface LoadFreeRooms {
    suspend operator fun invoke(period: ContractPeriod): ApiResult<List<ContractRoom>>
}

fun interface CreateContract {
    suspend operator fun invoke(personId: Int, terms: ContractTerms): ApiResult<Unit>
}

fun interface UpdateContract {
    suspend operator fun invoke(contractId: Int, terms: ContractTerms): ApiResult<Unit>
}

fun interface TerminateContract {
    suspend operator fun invoke(termination: ContractTermination): ApiResult<Unit>
}

@HiltViewModel
class ContractsViewModel @Inject constructor(
    loadContracts: LoadContracts,
    private val loadNonResidents: LoadNonResidents,
    private val loadFreeRooms: LoadFreeRooms,
    private val createContract: CreateContract,
    private val updateContract: UpdateContract,
    private val terminateContract: TerminateContract,
    private val authRepository: AuthRepository,
    private val clock: Clock,
) : ViewModel() {

    private val loader = ScreenLoader(
        scope = viewModelScope,
        onSessionExpired = authRepository::expireSession,
        fetch = { loadContracts() },
    )
    private val formController = FormSubmitController<ContractFormState, ContractRequest>(authRepository::expireSession)
    private val terminateController =
        FormSubmitController<ContractTerminateFormState, ContractTermination>(authRepository::expireSession)
    private val mutableFilter = MutableStateFlow(ContractsFilter())
    private val mutableDetails = MutableStateFlow<ContractItem?>(null)
    private val actions = ActionReporter(authRepository::expireSession, loader::reloadSilently)
    private var freeRoomsJob: Job? = null
    private var tenantsJob: Job? = null

    val filter: StateFlow<ContractsFilter> = mutableFilter.asStateFlow()

    /** The loaded contracts after the segment, sort and search; a filter that leaves none is the empty state. */
    val state: StateFlow<LoadState<List<ContractItem>>> = combine(loader.state, mutableFilter) { state, filter ->
        if (state is LoadState.Content) {
            val shown = filter.apply(state.data)
            if (shown.isEmpty()) LoadState.Empty(state.isRefreshing) else LoadState.Content(shown, state.isRefreshing)
        } else {
            state
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LoadState.Loading)

    val messages: Flow<UserMessage> = merge(loader.messages, actions.messages)
    val form: StateFlow<ContractFormState?> = formController.state
    val terminateForm: StateFlow<ContractTerminateFormState?> = terminateController.state
    val details: StateFlow<ContractItem?> = mutableDetails.asStateFlow()

    fun onVisible() = loader.onVisible()

    fun refresh() = loader.refresh()

    fun retry() = loader.retry()

    fun onSearchChange(value: String) = mutableFilter.update { it.copy(search = value) }

    fun onSegmentSelect(segment: ContractSegment) = mutableFilter.update { it.copy(segment = segment) }

    fun openCreateForm() {
        formController.open(contractForm(ContractFormTarget.New))
        freeRoomsJob?.cancel()
        loadTenants()
    }

    fun openEditForm(contract: ContractItem) {
        if (!contract.isActive) return
        tenantsJob?.cancel()
        formController.open(contractForm(ContractFormTarget.Edit(contract)))
        reloadFreeRooms()
    }

    fun onTenantSelect(personId: Int) = formController.update { it.selectTenant(personId) }

    fun onStartChange(date: LocalDate) = changePeriod { it.editStart(date) }

    fun onEndChange(date: LocalDate) = changePeriod { it.editEnd(date) }

    fun onRoomSelect(roomId: Int) = formController.update { it.selectRoom(roomId) }

    fun onRentChange(text: String) = formController.update { it.editRent(text) }

    fun onDepositChange(text: String) = formController.update { it.editDeposit(text) }

    fun onPayDayChange(text: String) = formController.update { it.editPayDay(text) }

    fun onFieldBlur(field: ContractField) = formController.update { it.blur(field) }

    fun dismissForm() {
        formController.dismiss()
        if (null == formController.state.value) {
            freeRoomsJob?.cancel()
            tenantsJob?.cancel()
        }
    }

    fun submitForm() {
        val request = formController.startSubmit() ?: return
        viewModelScope.launch {
            val result = when (request) {
                is ContractRequest.Create -> createContract(request.personId, request.terms)
                is ContractRequest.Update -> updateContract(request.contractId, request.terms)
            }
            if (!formController.finish(result)) return@launch
            freeRoomsJob?.cancel()
            actions.succeeded(
                when (request) {
                    is ContractRequest.Create -> R.string.contracts_created
                    is ContractRequest.Update -> R.string.contracts_updated
                },
            )
        }
    }

    fun openTerminateForm(contract: ContractItem) {
        if (contract.isActive) terminateController.open(terminateForm(contract, LocalDate.now(clock)))
    }

    fun onTerminateDateChange(date: LocalDate) = terminateController.update { it.editDate(date) }

    fun onDepositReturnedChange(value: Boolean) = terminateController.update { it.setDepositReturned(value) }

    fun onPositiveCancelChange(value: Boolean) = terminateController.update { it.setPositiveCancel(value) }

    fun onNoteChange(text: String) = terminateController.update { it.editNote(text) }

    fun onTerminateFieldBlur(field: TerminateField) = terminateController.update { it.blur(field) }

    fun dismissTerminate() = terminateController.dismiss()

    fun submitTerminate() {
        val termination = terminateController.startSubmit() ?: return
        viewModelScope.launch {
            if (terminateController.finish(terminateContract(termination))) actions.succeeded(R.string.contracts_terminated_success)
        }
    }

    fun showDetails(contract: ContractItem) {
        mutableDetails.value = contract
    }

    fun dismissDetails() {
        mutableDetails.value = null
    }

    private fun changePeriod(change: (ContractFormState) -> ContractFormState) {
        val before = formController.state.value?.roomPeriod
        formController.update(change)
        if (before != formController.state.value?.roomPeriod) reloadFreeRooms()
    }

    // Only the newest period counts: a request still running for an older one is cancelled, so it cannot answer late.
    private fun reloadFreeRooms() {
        freeRoomsJob?.cancel()
        val period = formController.state.value?.roomPeriod
        if (null == period) {
            formController.update { it.withFreeRooms(emptyList()) }
            return
        }
        formController.update { it.loadingRooms() }
        freeRoomsJob = viewModelScope.launch {
            val rooms = when (val result = loadFreeRooms(period)) {
                is ApiResult.Success -> result.data
                ApiResult.SessionExpired -> {
                    authRepository.expireSession()
                    return@launch
                }
                // As on web, a failed lookup offers no rooms.
                is ApiResult.Failure -> emptyList()
            }
            formController.update { it.withFreeRooms(rooms) }
        }
    }

    // As on web, a failed lookup leaves the tenant select empty.
    private fun loadTenants() {
        tenantsJob?.cancel()
        tenantsJob = viewModelScope.launch {
            when (val result = loadNonResidents()) {
                is ApiResult.Success -> formController.update { it.withTenants(result.data) }
                ApiResult.SessionExpired -> authRepository.expireSession()
                is ApiResult.Failure -> Unit
            }
        }
    }
}
