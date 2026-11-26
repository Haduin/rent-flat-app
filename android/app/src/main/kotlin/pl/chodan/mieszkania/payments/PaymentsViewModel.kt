package pl.chodan.mieszkania.payments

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
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage
import pl.chodan.mieszkania.ui.state.failureMessage

fun interface LoadPayments {
    suspend operator fun invoke(month: YearMonth): ApiResult<List<PaymentItem>>
}

/** Creates the month's payments from the active contracts. */
fun interface GeneratePayments {
    suspend operator fun invoke(month: YearMonth): ApiResult<Unit>
}

fun interface LoadPaymentSplits {
    suspend operator fun invoke(paymentId: Int): ApiResult<List<PaymentSplitEntry>>
}

fun interface ConfirmPayment {
    suspend operator fun invoke(values: PaymentValues): ApiResult<Unit>
}

fun interface SplitPayment {
    suspend operator fun invoke(values: PaymentValues): ApiResult<Unit>
}

fun interface EditPayment {
    suspend operator fun invoke(values: PaymentValues): ApiResult<Unit>
}

@HiltViewModel
class PaymentsViewModel @Inject constructor(
    private val loadPayments: LoadPayments,
    private val generatePayments: GeneratePayments,
    private val loadPaymentSplits: LoadPaymentSplits,
    private val confirmPayment: ConfirmPayment,
    private val splitPayment: SplitPayment,
    private val editPayment: EditPayment,
    private val authRepository: AuthRepository,
    private val clock: Clock,
) : ViewModel() {

    private val loader = KeyedScreenLoader(
        scope = viewModelScope,
        onSessionExpired = authRepository::expireSession,
        isEmpty = List<PaymentItem>::isEmpty,
        fetch = loadPayments::invoke,
    )
    private val formController = FormSubmitController<PaymentFormState, PaymentValues>(authRepository::expireSession)
    private val actions = ActionReporter(authRepository::expireSession, loader::reloadSilently)
    private val mutableGenerating = MutableStateFlow(false)
    private var splitsJob: Job? = null

    val state: StateFlow<LoadState<List<PaymentItem>>> = loader.state
    val messages: Flow<UserMessage> = merge(loader.messages, actions.messages)
    val generating: StateFlow<Boolean> = mutableGenerating.asStateFlow()
    val form: StateFlow<PaymentFormState?> = formController.state

    /** The single entry point: a new month loads with the Loading state, a resume in the same month reloads silently. */
    fun onVisible(month: YearMonth) = loader.onVisible(month)

    fun refresh() = loader.refresh()

    fun retry() = loader.retry()

    fun generate() {
        val shownMonth = loader.key ?: return
        if (mutableGenerating.value) return
        mutableGenerating.value = true
        viewModelScope.launch {
            val result = generatePayments(shownMonth)
            mutableGenerating.value = false
            actions.report(result, success = R.string.payments_generated, failure = R.string.payments_generate_failed)
        }
    }

    fun openConfirmForm(payment: PaymentItem) = open(PaymentFormKind.Confirm, payment)

    fun openSplitForm(payment: PaymentItem) = open(PaymentFormKind.Split, payment)

    fun openEditForm(payment: PaymentItem) = open(PaymentFormKind.Edit, payment)

    fun onDateChange(date: LocalDate) = formController.update { it.editDate(date) }

    fun onAmountChange(text: String) = formController.update { it.editAmount(text) }

    fun onFieldBlur(field: PaymentField) = formController.update { it.blur(field) }

    fun dismissForm() = formController.dismiss()

    fun submitForm() {
        val kind = form.value?.kind ?: return
        val values = formController.startSubmit() ?: return
        viewModelScope.launch {
            val result = when (kind) {
                PaymentFormKind.Confirm -> confirmPayment(values)
                PaymentFormKind.Split -> splitPayment(values)
                PaymentFormKind.Edit -> editPayment(values)
            }
            if (!formController.finish(result)) return@launch
            actions.succeeded(
                when (kind) {
                    PaymentFormKind.Confirm -> R.string.payments_confirmed
                    PaymentFormKind.Split -> R.string.payments_split_saved
                    PaymentFormKind.Edit -> R.string.payments_updated
                },
            )
        }
    }

    private fun open(kind: PaymentFormKind, payment: PaymentItem) {
        splitsJob?.cancel()
        val opened = paymentForm(kind, payment, LocalDate.now(clock))
        formController.open(opened)
        if (null != opened.splits) loadSplits(payment.id)
    }

    private fun loadSplits(paymentId: Int) {
        splitsJob = viewModelScope.launch {
            when (val result = loadPaymentSplits(paymentId)) {
                is ApiResult.Success -> formController.update { it.withSplits(result.data) }
                ApiResult.SessionExpired -> {
                    formController.dismiss()
                    authRepository.expireSession()
                }
                is ApiResult.Failure -> {
                    val message = failureMessage(UiText.Resource(R.string.payments_splits_load_failed), result)
                    formController.update { it.splitsFailed(message) }
                }
            }
        }
    }
}
