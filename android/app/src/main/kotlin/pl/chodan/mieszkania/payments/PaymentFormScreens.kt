package pl.chodan.mieszkania.payments

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.AmountField
import pl.chodan.mieszkania.ui.components.DateField
import pl.chodan.mieszkania.ui.components.DetailItem
import pl.chodan.mieszkania.ui.components.DetailList
import pl.chodan.mieszkania.ui.components.FormScreen
import pl.chodan.mieszkania.ui.format.formatDatePl
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.format.scopeMonthLabel

/** The Potwierdź, Podziel and Edytuj forms (web `IncomePaymentDialogs`). */
@Composable
fun PaymentFormScreen(
    form: PaymentFormState,
    onDateChange: (LocalDate) -> Unit,
    onAmountChange: (String) -> Unit,
    onFieldBlur: (PaymentField) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val payment = form.payment
    val payer = paymentPayer(payment)
    val month = scopeMonthLabel(payment.scopeDate)
    val enabled = !form.inProgress
    FormScreen(
        title = when (form.kind) {
            PaymentFormKind.Confirm -> stringResource(R.string.payments_confirm_title, month, payer)
            PaymentFormKind.Split -> stringResource(R.string.payments_split_title, payer)
            PaymentFormKind.Edit -> stringResource(R.string.payments_edit_title, month, payer)
        },
        submitLabel = stringResource(
            when (form.kind) {
                PaymentFormKind.Confirm -> R.string.payments_confirm_submit
                PaymentFormKind.Split -> R.string.payments_split_submit
                PaymentFormKind.Edit -> R.string.payments_edit_submit
            },
        ),
        onSubmit = onSubmit,
        onDismiss = onDismiss,
        inProgress = form.inProgress,
        submitEnabled = form.submitEnabled,
        formError = form.banner,
    ) {
        when (form.kind) {
            PaymentFormKind.Confirm -> DetailList(items = paymentSummaryItems(payment))
            PaymentFormKind.Split -> {
                DetailList(
                    items = paymentSummaryItems(payment) + listOf(
                        DetailItem(stringResource(R.string.payments_paid), formatPln(form.paid)),
                        DetailItem(stringResource(R.string.payments_remaining), formatPln(form.remaining), emphasized = true),
                    ),
                )
                SplitHistory(form.splitEntries)
            }
            PaymentFormKind.Edit -> if (form.splitEntries.isNotEmpty()) {
                SplitHistory(form.splitEntries)
                Text(
                    text = stringResource(R.string.payments_paid_total_note, formatPln(form.paid), formatPln(payment.amount)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        DateField(
            value = form.date.value,
            onValueChange = onDateChange,
            label = stringResource(R.string.payments_date),
            error = form.date.visibleError,
            onFocusLost = { onFieldBlur(PaymentField.Date) },
            enabled = enabled,
        )
        AmountField(
            value = form.amount.value,
            onValueChange = onAmountChange,
            label = stringResource(
                when (form.kind) {
                    PaymentFormKind.Confirm -> R.string.payments_paid_amount
                    PaymentFormKind.Split -> R.string.payments_split_amount
                    PaymentFormKind.Edit -> R.string.payments_amount_due
                },
            ),
            hint = if (PaymentFormKind.Confirm == form.kind) stringResource(R.string.payments_paid_amount_hint) else null,
            error = form.amount.visibleError,
            onFocusLost = { onFieldBlur(PaymentField.Amount) },
            enabled = enabled,
        )
    }
}

/** The Pokój and Należność rows Potwierdź and Podziel start with. */
@Composable
private fun paymentSummaryItems(payment: PaymentItem): List<DetailItem> = listOf(
    DetailItem(stringResource(R.string.payments_room), paymentRoomLabel(payment)),
    DetailItem(stringResource(R.string.payments_amount_due), formatPln(payment.amount)),
)

@Composable
private fun SplitHistory(splits: List<PaymentSplitEntry>) {
    if (splits.isEmpty()) return
    DetailList(
        items = splits.mapIndexed { index, split ->
            DetailItem(
                stringResource(R.string.payments_split_entry, index + 1, formatDatePl(split.paymentDate)),
                formatPln(split.amount),
            )
        },
    )
}
