package pl.chodan.mieszkania.payments

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeParseException
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.form.FieldState
import pl.chodan.mieszkania.ui.form.SubmittableForm
import pl.chodan.mieszkania.ui.form.firstFailure
import pl.chodan.mieszkania.ui.form.maxAmount
import pl.chodan.mieszkania.ui.form.minAmount
import pl.chodan.mieszkania.ui.form.parseAmount
import pl.chodan.mieszkania.ui.form.positiveAmount
import pl.chodan.mieszkania.ui.form.requiredDate
import pl.chodan.mieszkania.ui.form.submitFailure
import pl.chodan.mieszkania.ui.format.amountPrefillText
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.format.fromGrosze
import pl.chodan.mieszkania.ui.format.parseIsoDate
import pl.chodan.mieszkania.ui.format.toGrosze
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

private const val SCOPE_MONTH_LENGTH = 7

/** The three payment forms of web `IncomePaymentDialogs`: Potwierdź, Podziel and Edytuj. */
enum class PaymentFormKind { Confirm, Split, Edit }

enum class PaymentField { Date, Amount }

private val PAYMENT_CONFIRM_SERVER_FIELDS = mapOf("paymentDate" to PaymentField.Date, "payedAmount" to PaymentField.Amount)
private val PAYMENT_SPLIT_SERVER_FIELDS = mapOf("paymentDate" to PaymentField.Date, "amount" to PaymentField.Amount)
private val PAYMENT_EDIT_SERVER_FIELDS = mapOf("payedDate" to PaymentField.Date, "amount" to PaymentField.Amount)

fun paymentServerFields(kind: PaymentFormKind): Map<String, PaymentField> = when (kind) {
    PaymentFormKind.Confirm -> PAYMENT_CONFIRM_SERVER_FIELDS
    PaymentFormKind.Split -> PAYMENT_SPLIT_SERVER_FIELDS
    PaymentFormKind.Edit -> PAYMENT_EDIT_SERVER_FIELDS
}

/**
 * Today when the payment's month is the current one (or unknown); otherwise the 1st of that month, so catching up on
 * old months doesn't stamp today's date.
 */
fun defaultPaymentDate(scopeDate: String?, today: LocalDate): LocalDate {
    val month = scopeDate?.let {
        try {
            YearMonth.parse(it.take(SCOPE_MONTH_LENGTH))
        } catch (_: DateTimeParseException) {
            null
        }
    }
    return if (null == month || YearMonth.from(today) == month) today else month.atDay(1)
}

fun validatePaymentDate(date: LocalDate?): UiText? = requiredDate(date, UiText.Resource(R.string.payments_date_required))

/** The partial payments Podziel and Edytuj need; the Potwierdź form doesn't load them. */
sealed interface PaymentSplits {
    data object Loading : PaymentSplits
    data class Loaded(val entries: List<PaymentSplitEntry>) : PaymentSplits
    data object Failed : PaymentSplits
}

data class PaymentFormState(
    val kind: PaymentFormKind,
    val payment: PaymentItem,
    val splits: PaymentSplits?,
    val date: FieldState<LocalDate?>,
    val amount: FieldState<String>,
    override val inProgress: Boolean = false,
    val banner: UserMessage? = null,
) : SubmittableForm<PaymentFormState, PaymentValues> {

    val splitEntries: List<PaymentSplitEntry> get() = (splits as? PaymentSplits.Loaded)?.entries.orEmpty()

    private val paidGrosze: Long get() = splitEntries.sumOf { toGrosze(it.amount) }

    val paid: Double get() = fromGrosze(paidGrosze)

    val remaining: Double get() = fromGrosze((toGrosze(payment.amount) - paidGrosze).coerceAtLeast(0))

    // The split and edit limits depend on the splits, so those forms submit only once the splits have loaded.
    val submitEnabled: Boolean get() = null == splits || splits is PaymentSplits.Loaded

    /**
     * The loaded splits. Podziel defaults an empty amount to what remains, even one the user already touched; an
     * entered amount keeps its text and, once touched, is checked again against the new limits.
     */
    fun withSplits(entries: List<PaymentSplitEntry>): PaymentFormState {
        val loaded = copy(splits = PaymentSplits.Loaded(entries))
        return when {
            PaymentFormKind.Split == kind && amount.value.isEmpty() ->
                loaded.copy(amount = FieldState(amountPrefillText(loaded.remaining)))
            amount.touched -> loaded.copy(amount = amount.copy(error = loaded.validateAmount(amount.value)))
            else -> loaded
        }
    }

    fun splitsFailed(message: UserMessage) = copy(splits = PaymentSplits.Failed, banner = message)

    fun editDate(value: LocalDate?) = copy(date = date.edit(value, ::validatePaymentDate))

    fun editAmount(text: String) = copy(amount = amount.edit(text, ::validateAmount))

    fun blur(field: PaymentField) = when (field) {
        PaymentField.Date -> copy(date = date.blur(::validatePaymentDate))
        PaymentField.Amount -> copy(amount = amount.blur(::validateAmount))
    }

    override fun submit() = copy(date = date.submit(::validatePaymentDate), amount = amount.submit(::validateAmount))

    override fun toRequest(): PaymentValues? {
        if (!submitEnabled) return null
        val selectedDate = date.value ?: return null
        if (null != validateAmount(amount.value)) return null
        return PaymentValues(payment.id, selectedDate, checkNotNull(parseAmount(amount.value)))
    }

    override fun sending() = copy(inProgress = true, banner = null)

    override fun failed(result: ApiResult.Failure): PaymentFormState {
        val failure = submitFailure(UiText.Resource(failureSummary()), result, paymentServerFields(kind))
        val errors = failure.fieldErrors
        return copy(
            inProgress = false,
            banner = failure.banner,
            date = errors[PaymentField.Date]?.let(date::withServerError) ?: date,
            amount = errors[PaymentField.Amount]?.let(amount::withServerError) ?: amount,
        )
    }

    private fun failureSummary(): Int = when (kind) {
        PaymentFormKind.Confirm -> R.string.payments_confirm_failed
        PaymentFormKind.Split -> R.string.payments_split_failed
        PaymentFormKind.Edit -> R.string.payments_update_failed
    }

    private fun validateAmount(text: String): UiText? {
        val value = parseAmount(text)
        return when (kind) {
            PaymentFormKind.Confirm -> positiveAmount(value)
            PaymentFormKind.Split -> firstFailure(
                positiveAmount(value),
                maxAmount(value, remaining, UiText.Resource(R.string.payments_split_amount_over, listOf(formatPln(remaining)))),
            )
            PaymentFormKind.Edit -> firstFailure(
                positiveAmount(value, UiText.Resource(R.string.payments_amount_due_required)),
                maxAmount(
                    value,
                    payment.contractAmount,
                    UiText.Resource(R.string.payments_amount_over_contract, listOf(formatPln(payment.contractAmount))),
                ),
                minAmount(value, paid, UiText.Resource(R.string.payments_amount_under_paid, listOf(formatPln(paid)))),
            )
        }
    }
}

/** Podziel opens with an empty amount until the splits load; Potwierdź and Edytuj start from the amount due. */
fun paymentForm(kind: PaymentFormKind, payment: PaymentItem, today: LocalDate): PaymentFormState {
    val defaultDate = defaultPaymentDate(payment.scopeDate, today)
    return PaymentFormState(
        kind = kind,
        payment = payment,
        splits = if (PaymentFormKind.Confirm == kind) null else PaymentSplits.Loading,
        date = FieldState(if (PaymentFormKind.Edit == kind) parseIsoDate(payment.payedDate) ?: defaultDate else defaultDate),
        amount = FieldState(if (PaymentFormKind.Split == kind) "" else amountPrefillText(payment.amount)),
    )
}
