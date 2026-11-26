package pl.chodan.mieszkania.expenses

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.YearMonth
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.ConfirmDialog
import pl.chodan.mieszkania.ui.components.DetailItem
import pl.chodan.mieszkania.ui.components.EmptyStateCard
import pl.chodan.mieszkania.ui.components.InfoDialog
import pl.chodan.mieszkania.ui.components.PageHeader
import pl.chodan.mieszkania.ui.components.RefreshableList
import pl.chodan.mieszkania.ui.components.RowActionButton
import pl.chodan.mieszkania.ui.components.RowActionIconButton
import pl.chodan.mieszkania.ui.components.RowActionVariant
import pl.chodan.mieszkania.ui.components.SettlementSummary
import pl.chodan.mieszkania.ui.components.StackedCard
import pl.chodan.mieszkania.ui.components.StackedLine
import pl.chodan.mieszkania.ui.components.StatusBadge
import pl.chodan.mieszkania.ui.format.formatDatePl
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.format.monthLabel
import pl.chodan.mieszkania.ui.state.CollectUserMessages
import pl.chodan.mieszkania.ui.state.LoadState

/** Koszty (web `/protected/v2/platnosci/koszty`): the costs of the shell's [month]. */
@Composable
fun ExpensesScreen(viewModel: ExpensesViewModel, month: YearMonth) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val generating by viewModel.generating.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val confirmForm by viewModel.confirmForm.collectAsStateWithLifecycle()
    val details by viewModel.details.collectAsStateWithLifecycle()
    val delete by viewModel.delete.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel, month) {
        viewModel.onVisible(month)
        onPauseOrDispose {}
    }
    CollectUserMessages(viewModel.messages)

    ExpensesContent(
        state = state,
        month = month,
        generating = generating,
        actions = ExpensesActions(
            onRefresh = viewModel::refresh,
            onRetry = viewModel::retry,
            onGenerate = viewModel::generate,
            onAdd = viewModel::openCreateForm,
            onConfirm = viewModel::openConfirmForm,
            onDetails = viewModel::showDetails,
            onEdit = viewModel::openEditForm,
            onDelete = viewModel::askDelete,
        ),
    )

    form?.let {
        ExpenseFormScreen(
            form = it,
            actions = ExpenseFormActions(
                onCategorySelect = viewModel::onCategorySelect,
                onAmountChange = viewModel::onAmountChange,
                onDueDateChange = viewModel::onDueDateChange,
                onInvoiceChange = viewModel::onInvoiceChange,
                onDescriptionChange = viewModel::onDescriptionChange,
                onScopeSelect = viewModel::onScopeSelect,
                onApartmentSelect = viewModel::onApartmentSelect,
                onRoomSelect = viewModel::onRoomSelect,
                onFieldBlur = viewModel::onFieldBlur,
                onSubmit = viewModel::submitForm,
                onDismiss = viewModel::dismissForm,
            ),
        )
    }
    confirmForm?.let {
        ExpenseConfirmFormScreen(
            form = it,
            onDateChange = viewModel::onConfirmDateChange,
            onAmountChange = viewModel::onConfirmAmountChange,
            onFieldBlur = viewModel::onConfirmFieldBlur,
            onSubmit = viewModel::submitConfirm,
            onDismiss = viewModel::dismissConfirm,
        )
    }
    details?.let { ExpenseDetailsDialog(expense = it, onDismiss = viewModel::dismissDetails) }
    delete?.let { pending ->
        val expense = pending.item
        ConfirmDialog(
            title = stringResource(R.string.expenses_delete_title, expenseTitle(expense)),
            text = stringResource(R.string.expenses_delete_text, formatPln(expense.amount), formatDatePl(expense.dueDate)),
            confirmLabel = stringResource(R.string.expenses_delete),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
            danger = true,
            inProgress = pending.inProgress,
        )
    }
}

/** What the Koszty page reports back: reloads, the header buttons and the actions of each cost card. */
data class ExpensesActions(
    val onRefresh: () -> Unit,
    val onRetry: () -> Unit,
    val onGenerate: () -> Unit,
    val onAdd: () -> Unit,
    val onConfirm: (ExpenseItem) -> Unit,
    val onDetails: (ExpenseItem) -> Unit,
    val onEdit: (ExpenseItem) -> Unit,
    val onDelete: (ExpenseItem) -> Unit,
)

@Composable
fun ExpensesContent(
    state: LoadState<List<ExpenseItem>>,
    month: YearMonth,
    generating: Boolean,
    actions: ExpensesActions,
    modifier: Modifier = Modifier,
) {
    val expenses = (state as? LoadState.Content)?.data.orEmpty()
    RefreshableList(
        state = state,
        onRefresh = actions.onRefresh,
        onRetry = actions.onRetry,
        loadingLabel = stringResource(R.string.expenses_loading),
        errorFallback = stringResource(R.string.expenses_load_failed),
        header = {
            ExpensesHeader(
                month = month,
                hasExpenses = expenses.isNotEmpty(),
                generating = generating,
                onGenerate = actions.onGenerate,
                onAdd = actions.onAdd,
            )
        },
        empty = { EmptyStateCard(text = stringResource(R.string.expenses_empty)) },
        modifier = modifier,
        itemSpacing = 12.dp,
    ) { items ->
        item {
            SettlementSummary(
                items = expenseSettlementItems(items),
                settledLabel = stringResource(R.string.expenses_settled),
                outstandingLabel = stringResource(R.string.expenses_outstanding),
            )
        }
        items(items, key = { it.id }) { expense ->
            ExpenseCard(
                expense = expense,
                onConfirm = { actions.onConfirm(expense) },
                onDetails = { actions.onDetails(expense) },
                onEdit = { actions.onEdit(expense) },
                onDelete = { actions.onDelete(expense) },
            )
        }
    }
}

// Generate is the primary action until the month has costs, as on web.
@Composable
private fun ExpensesHeader(
    month: YearMonth,
    hasExpenses: Boolean,
    generating: Boolean,
    onGenerate: () -> Unit,
    onAdd: () -> Unit,
) {
    PageHeader(
        title = stringResource(R.string.expenses_title),
        modifier = Modifier.padding(bottom = 8.dp),
        subtitle = {
            Text(
                text = stringResource(R.string.expenses_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        RowActionButton(
            text = stringResource(R.string.expenses_generate, monthLabel(month)),
            onClick = onGenerate,
            variant = if (hasExpenses) RowActionVariant.Secondary else RowActionVariant.Primary,
            inProgress = generating,
            modifier = Modifier.fillMaxWidth(),
        )
        RowActionButton(
            text = stringResource(R.string.expenses_add),
            onClick = onAdd,
            icon = R.drawable.ic_plus,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ExpenseCard(
    expense: ExpenseItem,
    onConfirm: () -> Unit,
    onDetails: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    StackedCard(
        actions = {
            if (canConfirmExpense(expense)) {
                RowActionButton(
                    text = stringResource(R.string.expenses_confirm),
                    onClick = onConfirm,
                    variant = RowActionVariant.Primary,
                )
            }
            RowActionIconButton(
                icon = R.drawable.ic_eye,
                contentDescription = stringResource(R.string.expenses_details),
                onClick = onDetails,
            )
            RowActionIconButton(
                icon = R.drawable.ic_pencil,
                contentDescription = stringResource(R.string.expenses_edit),
                onClick = onEdit,
            )
            RowActionIconButton(
                icon = R.drawable.ic_trash,
                contentDescription = stringResource(R.string.expenses_delete),
                onClick = onDelete,
                variant = RowActionVariant.DangerOutline,
            )
        },
    ) {
        StackedLine(label = stringResource(R.string.expenses_apartment), value = expensePlace(expense.apartmentName))
        StackedLine(label = stringResource(R.string.expenses_room), value = expensePlace(expense.roomName))
        StackedLine(label = stringResource(R.string.expenses_category)) {
            StatusBadge(text = stringResource(expense.category.label), tone = expense.category.tone)
        }
        StackedLine(label = stringResource(R.string.expenses_amount), value = formatPln(expense.amount))
        StackedLine(label = stringResource(R.string.expenses_due_date), value = formatDatePl(expense.dueDate))
        StackedLine(label = stringResource(R.string.expenses_paid_date), value = formatDatePl(expense.paidDate))
        StackedLine(label = stringResource(R.string.expenses_status)) {
            StatusBadge(text = stringResource(expense.status.label), tone = expense.status.tone)
        }
        StackedLine(label = stringResource(R.string.expenses_invoice), value = expensePlace(expense.invoiceNumber))
    }
}

@Composable
private fun ExpenseDetailsDialog(expense: ExpenseItem, onDismiss: () -> Unit) {
    val description = expense.description?.let { DetailItem(stringResource(R.string.expenses_description), it) }
    InfoDialog(
        title = expenseTitle(expense),
        items = listOf(
            DetailItem(
                stringResource(R.string.expenses_status),
                stringResource(expense.status.label),
                badge = expense.status.tone,
            ),
        ) +
            expenseSummaryItems(expense) +
            listOf(
                DetailItem(stringResource(R.string.expenses_paid_date), formatDatePl(expense.paidDate)),
                DetailItem(
                    stringResource(R.string.expenses_invoice),
                    expense.invoiceNumber ?: stringResource(R.string.expenses_no_invoice),
                ),
                DetailItem(stringResource(R.string.expenses_source), stringResource(expenseSource(expense))),
            ) +
            listOfNotNull(description),
        onDismiss = onDismiss,
    )
}
