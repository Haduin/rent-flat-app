package pl.chodan.mieszkania.expenses

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import java.time.LocalDate
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.AmountField
import pl.chodan.mieszkania.ui.components.DateField
import pl.chodan.mieszkania.ui.components.DetailItem
import pl.chodan.mieszkania.ui.components.DetailList
import pl.chodan.mieszkania.ui.components.FormScreen
import pl.chodan.mieszkania.ui.components.MultilineField
import pl.chodan.mieszkania.ui.components.SelectField
import pl.chodan.mieszkania.ui.components.SelectOption
import pl.chodan.mieszkania.ui.components.TextFieldRow
import pl.chodan.mieszkania.ui.format.formatDatePl
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.state.asString

/** "{category} – {target}", the name of a cost in dialog titles. */
@Composable
internal fun expenseTitle(expense: ExpenseItem): String =
    stringResource(R.string.expenses_item_title, stringResource(expense.category.label), expenseTarget(expense).asString())

/** The Kwota and Termin płatności rows every cost dialog starts with. */
@Composable
internal fun expenseSummaryItems(expense: ExpenseItem): List<DetailItem> = listOf(
    DetailItem(stringResource(R.string.expenses_amount), formatPln(expense.amount)),
    DetailItem(stringResource(R.string.expenses_due_date), formatDatePl(expense.dueDate)),
)

/** The Potwierdź form (web `ConfirmExpenseDialog`). */
@Composable
fun ExpenseConfirmFormScreen(
    form: ExpenseConfirmFormState,
    onDateChange: (LocalDate) -> Unit,
    onAmountChange: (String) -> Unit,
    onFieldBlur: (ExpenseConfirmField) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val expense = form.expense
    val enabled = !form.inProgress
    val invoice = expense.invoiceNumber?.let { DetailItem(stringResource(R.string.expenses_invoice), it) }
    FormScreen(
        title = stringResource(R.string.expenses_confirm_title, expenseTitle(expense)),
        submitLabel = stringResource(R.string.expenses_confirm_submit),
        onSubmit = onSubmit,
        onDismiss = onDismiss,
        inProgress = form.inProgress,
        formError = form.banner,
    ) {
        DetailList(items = expenseSummaryItems(expense) + listOfNotNull(invoice))
        DateField(
            value = form.date.value,
            onValueChange = onDateChange,
            label = stringResource(R.string.expenses_paid_date),
            error = form.date.visibleError,
            onFocusLost = { onFieldBlur(ExpenseConfirmField.Date) },
            enabled = enabled,
        )
        AmountField(
            value = form.amount.value,
            onValueChange = onAmountChange,
            label = stringResource(R.string.expenses_paid_amount),
            error = form.amount.visibleError,
            onFocusLost = { onFieldBlur(ExpenseConfirmField.Amount) },
            enabled = enabled,
        )
    }
}

/** What the add and edit cost form reports back: field edits, blurs, submit and dismiss. */
data class ExpenseFormActions(
    val onCategorySelect: (CostCategory) -> Unit,
    val onAmountChange: (String) -> Unit,
    val onDueDateChange: (LocalDate) -> Unit,
    val onInvoiceChange: (String) -> Unit,
    val onDescriptionChange: (String) -> Unit,
    val onScopeSelect: (CostScope) -> Unit,
    val onApartmentSelect: (Int) -> Unit,
    val onRoomSelect: (Int) -> Unit,
    val onFieldBlur: (ExpenseField) -> Unit,
    val onSubmit: () -> Unit,
    val onDismiss: () -> Unit,
)

/** The Dodaj koszt and Edytuj koszt forms (web `AddExpenseDialog`, `EditExpenseDialog`); the scope is set only when adding. */
@Composable
fun ExpenseFormScreen(form: ExpenseFormState, actions: ExpenseFormActions) {
    val target = form.target
    val enabled = !form.inProgress
    FormScreen(
        title = when (target) {
            is ExpenseFormTarget.New -> stringResource(R.string.expenses_new_title)
            is ExpenseFormTarget.Edit -> stringResource(R.string.expenses_edit_title, expenseTarget(target.expense).asString())
        },
        submitLabel = stringResource(if (form.isNew) R.string.expenses_add else R.string.expenses_edit_submit),
        onSubmit = actions.onSubmit,
        onDismiss = actions.onDismiss,
        inProgress = form.inProgress,
        formError = form.banner,
    ) {
        SelectField(
            options = CostCategory.entries.map { SelectOption(it, stringResource(it.label)) },
            selected = form.category.value,
            onSelect = actions.onCategorySelect,
            label = stringResource(R.string.expenses_category),
            placeholder = stringResource(R.string.cost_category_choose),
            error = form.category.visibleError,
            onFocusLost = { actions.onFieldBlur(ExpenseField.Category) },
            enabled = enabled,
        )
        AmountField(
            value = form.amount.value,
            onValueChange = actions.onAmountChange,
            label = stringResource(R.string.expenses_amount),
            error = form.amount.visibleError,
            onFocusLost = { actions.onFieldBlur(ExpenseField.Amount) },
            enabled = enabled,
        )
        DateField(
            value = form.dueDate.value,
            onValueChange = actions.onDueDateChange,
            label = stringResource(R.string.expenses_due_date),
            hint = stringResource(if (form.isNew) R.string.expenses_add_due_date_hint else R.string.expenses_edit_due_date_hint),
            error = form.dueDate.visibleError,
            onFocusLost = { actions.onFieldBlur(ExpenseField.DueDate) },
            enabled = enabled,
        )
        if (form.isNew) {
            CostScopeFields(
                state = form.scope,
                onScopeSelect = actions.onScopeSelect,
                onApartmentSelect = actions.onApartmentSelect,
                onRoomSelect = actions.onRoomSelect,
                onApartmentBlur = { actions.onFieldBlur(ExpenseField.Apartment) },
                onRoomBlur = { actions.onFieldBlur(ExpenseField.Room) },
                enabled = enabled,
            )
        }
        TextFieldRow(
            value = form.invoice.value,
            onValueChange = actions.onInvoiceChange,
            label = stringResource(R.string.expenses_invoice_optional),
            error = form.invoice.visibleError,
            onFocusLost = { actions.onFieldBlur(ExpenseField.Invoice) },
            enabled = enabled,
        )
        MultilineField(
            value = form.description.value,
            onValueChange = actions.onDescriptionChange,
            label = stringResource(R.string.expenses_description_optional),
            error = form.description.visibleError,
            onFocusLost = { actions.onFieldBlur(ExpenseField.Description) },
            enabled = enabled,
        )
    }
}
