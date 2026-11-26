package pl.chodan.mieszkania.contracts

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.AmountField
import pl.chodan.mieszkania.ui.components.DateField
import pl.chodan.mieszkania.ui.components.DayField
import pl.chodan.mieszkania.ui.components.DetailItem
import pl.chodan.mieszkania.ui.components.DetailList
import pl.chodan.mieszkania.ui.components.FormScreen
import pl.chodan.mieszkania.ui.components.MultilineField
import pl.chodan.mieszkania.ui.components.SelectField
import pl.chodan.mieszkania.ui.components.SelectOption
import pl.chodan.mieszkania.ui.components.ToggleCheckboxRow
import pl.chodan.mieszkania.ui.format.formatDatePl
import pl.chodan.mieszkania.ui.format.formatPln

/** A money value of a contract, or "—" when it has none. */
internal fun contractMoney(amount: Double?): String = amount?.let(::formatPln) ?: NO_VALUE

/** What the add and edit contract form reports back: field edits, blurs, submit and dismiss. */
data class ContractFormActions(
    val onTenantSelect: (Int) -> Unit,
    val onStartChange: (LocalDate) -> Unit,
    val onEndChange: (LocalDate) -> Unit,
    val onRoomSelect: (Int) -> Unit,
    val onRentChange: (String) -> Unit,
    val onDepositChange: (String) -> Unit,
    val onPayDayChange: (String) -> Unit,
    val onFieldBlur: (ContractField) -> Unit,
    val onSubmit: () -> Unit,
    val onDismiss: () -> Unit,
)

/** What the Zakończ umowę form reports back: field edits, blurs, submit and dismiss. */
data class ContractTerminateFormActions(
    val onDateChange: (LocalDate) -> Unit,
    val onDepositReturnedChange: (Boolean) -> Unit,
    val onPositiveCancelChange: (Boolean) -> Unit,
    val onNoteChange: (String) -> Unit,
    val onFieldBlur: (TerminateField) -> Unit,
    val onSubmit: () -> Unit,
    val onDismiss: () -> Unit,
)

/** The Nowa umowa and Edytuj umowę forms (web `AddContractDialog`, `EditContractDialog`). */
@Composable
fun ContractFormScreen(form: ContractFormState, actions: ContractFormActions) {
    val target = form.target
    val enabled = !form.inProgress
    FormScreen(
        title = when (target) {
            ContractFormTarget.New -> stringResource(R.string.contracts_add)
            is ContractFormTarget.Edit -> stringResource(R.string.contracts_edit_title, target.contract.tenantName)
        },
        submitLabel = stringResource(if (form.isNew) R.string.contracts_create_submit else R.string.contracts_edit_submit),
        onSubmit = actions.onSubmit,
        onDismiss = actions.onDismiss,
        inProgress = form.inProgress,
        submitEnabled = form.submitEnabled,
        formError = form.banner,
    ) {
        if (form.isNew) {
            SelectField(
                options = form.tenants.map { SelectOption(it.id, it.name) },
                selected = form.tenant.value,
                onSelect = actions.onTenantSelect,
                label = stringResource(R.string.contracts_tenant),
                placeholder = stringResource(R.string.contracts_tenant_placeholder),
                emptyMessage = stringResource(R.string.contracts_tenant_empty),
                error = form.tenant.visibleError,
                onFocusLost = { actions.onFieldBlur(ContractField.Tenant) },
                enabled = enabled,
            )
            ContractDateFields(form, actions, enabled)
            NewContractRoomField(form, actions, enabled)
        } else {
            SelectField(
                options = form.roomOptions.map { SelectOption(it.id, it.label) },
                selected = form.room.value,
                onSelect = actions.onRoomSelect,
                label = stringResource(R.string.contracts_room),
                error = form.room.visibleError,
                onFocusLost = { actions.onFieldBlur(ContractField.Room) },
                enabled = enabled,
            )
            ContractDateFields(form, actions, enabled)
        }
        AmountField(
            value = form.rent.value,
            onValueChange = actions.onRentChange,
            label = stringResource(R.string.contracts_rent_label),
            error = form.rent.visibleError,
            onFocusLost = { actions.onFieldBlur(ContractField.Rent) },
            enabled = enabled,
        )
        AmountField(
            value = form.deposit.value,
            onValueChange = actions.onDepositChange,
            label = stringResource(R.string.contracts_deposit),
            error = form.deposit.visibleError,
            onFocusLost = { actions.onFieldBlur(ContractField.Deposit) },
            enabled = enabled,
        )
        DayField(
            value = form.payDay.value,
            onValueChange = actions.onPayDayChange,
            label = stringResource(R.string.contracts_pay_day),
            hint = stringResource(R.string.contracts_pay_day_hint),
            error = form.payDay.visibleError,
            onFocusLost = { actions.onFieldBlur(ContractField.PayDay) },
            enabled = enabled,
        )
    }
}

@Composable
private fun ContractDateFields(form: ContractFormState, actions: ContractFormActions, enabled: Boolean) {
    DateField(
        value = form.start.value,
        onValueChange = actions.onStartChange,
        label = stringResource(R.string.contracts_start_label),
        error = form.start.visibleError,
        onFocusLost = { actions.onFieldBlur(ContractField.Start) },
        enabled = enabled,
    )
    DateField(
        value = form.end.value,
        onValueChange = actions.onEndChange,
        label = stringResource(R.string.contracts_end_label),
        error = form.end.visibleError,
        onFocusLost = { actions.onFieldBlur(ContractField.End) },
        enabled = enabled,
    )
}

// The room depends on the period: disabled until both dates are chosen, then the rooms free in that period.
@Composable
private fun NewContractRoomField(form: ContractFormState, actions: ContractFormActions, enabled: Boolean) {
    val periodChosen = null != form.roomPeriod
    SelectField(
        options = form.roomOptions.map { SelectOption(it.id, it.label) },
        selected = form.room.value,
        onSelect = actions.onRoomSelect,
        label = stringResource(R.string.contracts_room),
        placeholder = stringResource(
            if (periodChosen) R.string.contracts_room_placeholder else R.string.contracts_room_placeholder_period,
        ),
        hint = when {
            !periodChosen -> stringResource(R.string.contracts_room_hint_period)
            form.roomsLoading -> stringResource(R.string.contracts_room_hint_loading)
            else -> null
        },
        emptyMessage = stringResource(R.string.contracts_room_empty),
        error = form.room.visibleError,
        onFocusLost = { actions.onFieldBlur(ContractField.Room) },
        enabled = enabled && periodChosen,
    )
}

/** The Zakończ umowę form (web `TerminateContractDialog`), with the danger submit. */
@Composable
fun ContractTerminateFormScreen(form: ContractTerminateFormState, actions: ContractTerminateFormActions) {
    val contract = form.contract
    val enabled = !form.inProgress
    FormScreen(
        title = stringResource(R.string.contracts_terminate_title, contract.tenantName),
        submitLabel = stringResource(R.string.contracts_terminate_submit),
        onSubmit = actions.onSubmit,
        onDismiss = actions.onDismiss,
        danger = true,
        inProgress = form.inProgress,
        formError = form.banner,
    ) {
        DetailList(
            items = listOf(
                DetailItem(stringResource(R.string.contracts_room), contract.roomLabel),
                DetailItem(
                    stringResource(R.string.contracts_period),
                    stringResource(R.string.contracts_period_value, formatDatePl(contract.startDate), formatDatePl(contract.endDate)),
                ),
                DetailItem(stringResource(R.string.contracts_deposit), contractMoney(contract.deposit)),
            ),
        )
        Text(
            text = stringResource(R.string.contracts_terminate_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DateField(
            value = form.date.value,
            onValueChange = actions.onDateChange,
            label = stringResource(R.string.contracts_termination_date),
            error = form.date.visibleError,
            onFocusLost = { actions.onFieldBlur(TerminateField.EndDate) },
            enabled = enabled,
        )
        Column {
            ToggleCheckboxRow(
                label = stringResource(R.string.contracts_deposit_returned),
                checked = form.depositReturned,
                onCheckedChange = actions.onDepositReturnedChange,
                enabled = enabled,
            )
            ToggleCheckboxRow(
                label = stringResource(R.string.contracts_positive_cancel),
                checked = form.positiveCancel,
                onCheckedChange = actions.onPositiveCancelChange,
                enabled = enabled,
            )
        }
        MultilineField(
            value = form.note.value,
            onValueChange = actions.onNoteChange,
            label = stringResource(R.string.contracts_note_optional),
            error = form.note.visibleError,
            onFocusLost = { actions.onFieldBlur(TerminateField.Note) },
            enabled = enabled,
        )
    }
}
