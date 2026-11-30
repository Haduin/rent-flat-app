package pl.chodan.mieszkania.payments

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.YearMonth
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.EmptyStateCard
import pl.chodan.mieszkania.ui.components.PageHeader
import pl.chodan.mieszkania.ui.components.RefreshableList
import pl.chodan.mieszkania.ui.components.RowActionButton
import pl.chodan.mieszkania.ui.components.RowActionVariant
import pl.chodan.mieszkania.ui.components.SettlementStatus
import pl.chodan.mieszkania.ui.components.SettlementSummary
import pl.chodan.mieszkania.ui.components.StackedCard
import pl.chodan.mieszkania.ui.components.StackedLine
import pl.chodan.mieszkania.ui.components.StatusBadge
import pl.chodan.mieszkania.ui.format.formatDatePl
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.format.monthLabel
import pl.chodan.mieszkania.ui.state.CollectUserMessages
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

/** Wpłaty (web `/protected/v2/platnosci/wplaty`): the rent payments of the shell's [month]. */
@Composable
fun PaymentsScreen(viewModel: PaymentsViewModel, month: YearMonth) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val generating by viewModel.generating.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel, month) {
        viewModel.onVisible(month)
        onPauseOrDispose {}
    }
    CollectUserMessages(viewModel.messages)

    PaymentsContent(
        state = state,
        month = month,
        generating = generating,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onGenerate = viewModel::generate,
        onPaymentAction = { payment, action ->
            when (action) {
                PaymentAction.Confirm -> viewModel.openConfirmForm(payment)
                PaymentAction.Split -> viewModel.openSplitForm(payment)
                PaymentAction.Edit -> viewModel.openEditForm(payment)
            }
        },
    )

    form?.let {
        PaymentFormScreen(
            form = it,
            onDateChange = viewModel::onDateChange,
            onAmountChange = viewModel::onAmountChange,
            onFieldBlur = viewModel::onFieldBlur,
            onSubmit = viewModel::submitForm,
            onDismiss = viewModel::dismissForm,
        )
    }
}

@Composable
fun PaymentsContent(
    state: LoadState<List<PaymentItem>>,
    month: YearMonth,
    generating: Boolean,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onGenerate: () -> Unit,
    onPaymentAction: (PaymentItem, PaymentAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasPayments = (state as? LoadState.Content)?.data.orEmpty().isNotEmpty()
    RefreshableList(
        state = state,
        onRefresh = onRefresh,
        onRetry = onRetry,
        loadingLabel = stringResource(R.string.payments_loading),
        errorFallback = stringResource(R.string.payments_load_failed),
        header = {
            PaymentsHeader(month = month, hasPayments = hasPayments, generating = generating, onGenerate = onGenerate)
        },
        empty = { EmptyStateCard(text = stringResource(R.string.payments_empty)) },
        modifier = modifier,
        itemSpacing = 12.dp,
    ) { payments ->
        item {
            SettlementSummary(
                items = paymentSettlementItems(payments),
                settledLabel = stringResource(R.string.payments_paid),
                outstandingLabel = stringResource(R.string.payments_outstanding),
            )
        }
        items(payments, key = { it.id }) { payment ->
            PaymentCard(payment = payment, onAction = { action -> onPaymentAction(payment, action) })
        }
    }
}

// Generate is the primary action until the month has payments, as on web.
@Composable
private fun PaymentsHeader(month: YearMonth, hasPayments: Boolean, generating: Boolean, onGenerate: () -> Unit) {
    PageHeader(
        title = stringResource(R.string.payments_title),
        modifier = Modifier.padding(bottom = 8.dp),
        subtitle = {
            Text(
                text = stringResource(R.string.payments_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        RowActionButton(
            text = stringResource(R.string.payments_generate, monthLabel(month)),
            onClick = onGenerate,
            variant = if (hasPayments) RowActionVariant.Secondary else RowActionVariant.Primary,
            inProgress = generating,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PaymentCard(payment: PaymentItem, onAction: (PaymentAction) -> Unit) {
    val actions = paymentActions(payment)
    StackedCard(
        actions = if (actions.isEmpty()) {
            null
        } else {
            {
                actions.forEach { action -> PaymentActionButton(action = action, onClick = { onAction(action) }) }
            }
        },
    ) {
        StackedLine(label = stringResource(R.string.payments_payer)) {
            Text(
                text = payment.payerName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
            )
        }
        StackedLine(label = stringResource(R.string.payments_apartment), value = payment.room?.apartment.orEmpty())
        StackedLine(label = stringResource(R.string.payments_amount)) {
            val cancelled = SettlementStatus.CANCELLED == payment.status
            Text(
                text = formatPln(payment.amount),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (cancelled) LocalExtraColors.current.muted else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (cancelled) TextDecoration.LineThrough else null,
                textAlign = TextAlign.End,
            )
        }
        StackedLine(label = stringResource(R.string.payments_date), value = formatDatePl(payment.payedDate))
        StackedLine(label = stringResource(R.string.payments_status)) {
            StatusBadge(text = stringResource(payment.status.label), tone = payment.status.tone)
        }
    }
}

@Composable
private fun PaymentActionButton(action: PaymentAction, onClick: () -> Unit) = when (action) {
    PaymentAction.Confirm -> RowActionButton(
        text = stringResource(R.string.payments_confirm),
        onClick = onClick,
        variant = RowActionVariant.Primary,
    )
    PaymentAction.Split -> RowActionButton(
        text = stringResource(R.string.payments_split),
        onClick = onClick,
        icon = R.drawable.ic_percent,
    )
    PaymentAction.Edit -> RowActionButton(
        text = stringResource(R.string.payments_edit),
        onClick = onClick,
        icon = R.drawable.ic_pencil,
    )
}
