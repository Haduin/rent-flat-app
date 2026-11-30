package pl.chodan.mieszkania.contracts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.DetailItem
import pl.chodan.mieszkania.ui.components.EmptyStateCard
import pl.chodan.mieszkania.ui.components.InfoDialog
import pl.chodan.mieszkania.ui.components.PageHeader
import pl.chodan.mieszkania.ui.components.RefreshableList
import pl.chodan.mieszkania.ui.components.RowActionButton
import pl.chodan.mieszkania.ui.components.RowActionIconButton
import pl.chodan.mieszkania.ui.components.RowActionVariant
import pl.chodan.mieszkania.ui.components.SearchField
import pl.chodan.mieszkania.ui.components.SegmentedControl
import pl.chodan.mieszkania.ui.components.SelectOption
import pl.chodan.mieszkania.ui.components.StackedCard
import pl.chodan.mieszkania.ui.components.StackedLine
import pl.chodan.mieszkania.ui.components.StatusBadge
import pl.chodan.mieszkania.ui.format.formatDatePl
import pl.chodan.mieszkania.ui.state.CollectUserMessages
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

/** Kontrakty (web `/protected/v2/kontrakty`); Historia pushes the history screen through [onOpenHistory]. */
@Composable
fun ContractsScreen(viewModel: ContractsViewModel, onOpenHistory: (ContractItem) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val terminateForm by viewModel.terminateForm.collectAsStateWithLifecycle()
    val details by viewModel.details.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onVisible()
        onPauseOrDispose {}
    }
    CollectUserMessages(viewModel.messages)

    ContractsContent(
        state = state,
        filter = filter,
        actions = ContractsActions(
            onRefresh = viewModel::refresh,
            onRetry = viewModel::retry,
            onAdd = viewModel::openCreateForm,
            onSearchChange = viewModel::onSearchChange,
            onSegmentSelect = viewModel::onSegmentSelect,
            onDetails = viewModel::showDetails,
            onEdit = viewModel::openEditForm,
            onHistory = onOpenHistory,
            onTerminate = viewModel::openTerminateForm,
        ),
    )

    form?.let {
        ContractFormScreen(
            form = it,
            actions = ContractFormActions(
                onTenantSelect = viewModel::onTenantSelect,
                onStartChange = viewModel::onStartChange,
                onEndChange = viewModel::onEndChange,
                onRoomSelect = viewModel::onRoomSelect,
                onRentChange = viewModel::onRentChange,
                onDepositChange = viewModel::onDepositChange,
                onPayDayChange = viewModel::onPayDayChange,
                onFieldBlur = viewModel::onFieldBlur,
                onSubmit = viewModel::submitForm,
                onDismiss = viewModel::dismissForm,
            ),
        )
    }
    terminateForm?.let {
        ContractTerminateFormScreen(
            form = it,
            actions = ContractTerminateFormActions(
                onDateChange = viewModel::onTerminateDateChange,
                onDepositReturnedChange = viewModel::onDepositReturnedChange,
                onPositiveCancelChange = viewModel::onPositiveCancelChange,
                onNoteChange = viewModel::onNoteChange,
                onFieldBlur = viewModel::onTerminateFieldBlur,
                onSubmit = viewModel::submitTerminate,
                onDismiss = viewModel::dismissTerminate,
            ),
        )
    }
    details?.let { ContractDetailsDialog(contract = it, onDismiss = viewModel::dismissDetails) }
}

/** What the Kontrakty page reports back: reloads, the filter bar and the actions of each contract card. */
data class ContractsActions(
    val onRefresh: () -> Unit,
    val onRetry: () -> Unit,
    val onAdd: () -> Unit,
    val onSearchChange: (String) -> Unit,
    val onSegmentSelect: (ContractSegment) -> Unit,
    val onDetails: (ContractItem) -> Unit,
    val onEdit: (ContractItem) -> Unit,
    val onHistory: (ContractItem) -> Unit,
    val onTerminate: (ContractItem) -> Unit,
)

@Composable
fun ContractsContent(
    state: LoadState<List<ContractItem>>,
    filter: ContractsFilter,
    actions: ContractsActions,
    modifier: Modifier = Modifier,
) {
    RefreshableList(
        state = state,
        onRefresh = actions.onRefresh,
        onRetry = actions.onRetry,
        loadingLabel = stringResource(R.string.contracts_loading),
        errorFallback = stringResource(R.string.contracts_load_failed),
        header = {
            ContractsHeader(
                filter = filter,
                onAdd = actions.onAdd,
                onSearchChange = actions.onSearchChange,
                onSegmentSelect = actions.onSegmentSelect,
            )
        },
        empty = { EmptyStateCard(text = stringResource(filter.emptyText)) },
        modifier = modifier,
        itemSpacing = 12.dp,
    ) { contracts ->
        items(contracts, key = { it.id }) { contract ->
            ContractCard(
                contract = contract,
                onDetails = { actions.onDetails(contract) },
                onEdit = { actions.onEdit(contract) },
                onHistory = { actions.onHistory(contract) },
                onTerminate = { actions.onTerminate(contract) },
            )
        }
    }
}

@Composable
private fun ContractsHeader(
    filter: ContractsFilter,
    onAdd: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSegmentSelect: (ContractSegment) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageHeader(title = stringResource(R.string.contracts_title)) {
            RowActionButton(
                text = stringResource(R.string.contracts_add),
                onClick = onAdd,
                variant = RowActionVariant.Primary,
                icon = R.drawable.ic_plus,
            )
        }
        SearchField(
            value = filter.search,
            onValueChange = onSearchChange,
            placeholder = stringResource(R.string.contracts_search_placeholder),
            contentDescription = stringResource(R.string.contracts_search_label),
            modifier = Modifier.fillMaxWidth(),
        )
        SegmentedControl(
            options = ContractSegment.entries.map { SelectOption(it, stringResource(it.label)) },
            selected = filter.segment,
            onSelect = onSegmentSelect,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ContractCard(
    contract: ContractItem,
    onDetails: () -> Unit,
    onEdit: () -> Unit,
    onHistory: () -> Unit,
    onTerminate: () -> Unit,
) {
    val status = contractState(contract)
    StackedCard(
        actions = {
            RowActionIconButton(
                icon = R.drawable.ic_eye,
                contentDescription = stringResource(R.string.contracts_details),
                onClick = onDetails,
            )
            RowActionIconButton(
                icon = R.drawable.ic_pencil,
                contentDescription = stringResource(R.string.contracts_edit),
                onClick = onEdit,
                enabled = contract.isActive,
            )
            RowActionIconButton(
                icon = R.drawable.ic_history,
                contentDescription = stringResource(R.string.contracts_history),
                onClick = onHistory,
            )
            RowActionIconButton(
                icon = R.drawable.ic_x,
                contentDescription = stringResource(R.string.contracts_terminate),
                onClick = onTerminate,
                variant = RowActionVariant.DangerOutline,
                enabled = contract.isActive,
            )
        },
    ) {
        StackedLine(label = stringResource(R.string.contracts_tenant)) {
            Text(
                text = contract.tenantName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
            )
        }
        StackedLine(label = stringResource(R.string.contracts_apartment_room), value = contract.roomLabel)
        StackedLine(label = stringResource(R.string.contracts_period)) { ContractPeriodText(contract) }
        StackedLine(label = stringResource(R.string.contracts_rent), value = contractMoney(contract.amount))
        StackedLine(label = stringResource(R.string.contracts_deposit), value = contractMoney(contract.deposit))
        StackedLine(label = stringResource(R.string.contracts_status)) {
            StatusBadge(text = stringResource(status.label), tone = status.tone)
        }
    }
}

// A terminated contract keeps its planned end date, struck through and muted, before the actual end.
@Composable
private fun ContractPeriodText(contract: ContractItem) {
    val start = formatDatePl(contract.startDate)
    val end = formatDatePl(contract.endDate)
    val terminationDate = contract.terminationDate
    val text = if (null == terminationDate) {
        buildAnnotatedString { append(stringResource(R.string.contracts_period_value, start, end)) }
    } else {
        val open = stringResource(R.string.contracts_period_open, start)
        val terminated = stringResource(R.string.contracts_period_terminated, formatDatePl(terminationDate))
        val muted = LocalExtraColors.current.muted
        buildAnnotatedString {
            append(open)
            withStyle(SpanStyle(color = muted, textDecoration = TextDecoration.LineThrough)) { append(end) }
            append(terminated)
        }
    }
    Text(text = text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
}

@Composable
private fun ContractDetailsDialog(contract: ContractItem, onDismiss: () -> Unit) {
    val status = contractState(contract)
    val deposit = contractMoney(contract.deposit)
    val items = listOfNotNull(
        DetailItem(stringResource(R.string.contracts_status), stringResource(status.label), badge = status.tone),
        DetailItem(stringResource(R.string.contracts_room), contract.roomLabel),
        DetailItem(stringResource(R.string.contracts_start), formatDatePl(contract.startDate)),
        DetailItem(stringResource(R.string.contracts_end), formatDatePl(contract.endDate)),
        contract.terminationDate?.let { DetailItem(stringResource(R.string.contracts_terminated_on), formatDatePl(it)) },
        DetailItem(stringResource(R.string.contracts_rent), contractMoney(contract.amount)),
        DetailItem(
            stringResource(R.string.contracts_pay_day),
            contract.payDay?.let { stringResource(R.string.contracts_pay_day_value, it) } ?: NO_VALUE,
        ),
        DetailItem(
            stringResource(R.string.contracts_deposit),
            if (contract.depositReturned) stringResource(R.string.contracts_deposit_returned_value, deposit) else deposit,
        ),
        contract.description?.takeUnless(String::isEmpty)?.let { DetailItem(stringResource(R.string.contracts_note), it) },
    )
    InfoDialog(title = contract.tenantName, items = items, onDismiss = onDismiss)
}
