package pl.chodan.mieszkania.templates

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.expenses.CostCategory
import pl.chodan.mieszkania.expenses.CostScope
import pl.chodan.mieszkania.expenses.CostScopeFields
import pl.chodan.mieszkania.ui.components.AmountField
import pl.chodan.mieszkania.ui.components.DayField
import pl.chodan.mieszkania.ui.components.FormScreen
import pl.chodan.mieszkania.ui.components.SelectField
import pl.chodan.mieszkania.ui.components.SelectOption

/** What the template form reports back: field edits, blurs, submit and dismiss. */
data class TemplateFormActions(
    val onCategorySelect: (CostCategory) -> Unit,
    val onAmountChange: (String) -> Unit,
    val onDayChange: (String) -> Unit,
    val onScopeSelect: (CostScope) -> Unit,
    val onApartmentSelect: (Int) -> Unit,
    val onRoomSelect: (Int) -> Unit,
    val onFieldBlur: (TemplateField) -> Unit,
    val onSubmit: () -> Unit,
    val onDismiss: () -> Unit,
)

/** The add and edit template form (web `ExpenseTemplateDialog`). */
@Composable
fun TemplateFormScreen(form: TemplateFormState, actions: TemplateFormActions) {
    val isNew = TemplateFormTarget.New == form.target
    val enabled = !form.inProgress
    FormScreen(
        title = stringResource(if (isNew) R.string.templates_new_title else R.string.templates_edit_title),
        submitLabel = stringResource(if (isNew) R.string.templates_add else R.string.templates_edit_submit),
        onSubmit = actions.onSubmit,
        onDismiss = actions.onDismiss,
        inProgress = form.inProgress,
        formError = form.banner,
    ) {
        SelectField(
            options = CostCategory.entries.map { SelectOption(it, stringResource(it.label)) },
            selected = form.category.value,
            onSelect = actions.onCategorySelect,
            label = stringResource(R.string.templates_category),
            placeholder = stringResource(R.string.cost_category_choose),
            error = form.category.visibleError,
            onFocusLost = { actions.onFieldBlur(TemplateField.Category) },
            enabled = enabled,
        )
        AmountField(
            value = form.amount.value,
            onValueChange = actions.onAmountChange,
            label = stringResource(R.string.templates_monthly_amount),
            error = form.amount.visibleError,
            onFocusLost = { actions.onFieldBlur(TemplateField.Amount) },
            enabled = enabled,
        )
        DayField(
            value = form.day.value,
            onValueChange = actions.onDayChange,
            label = stringResource(R.string.templates_day),
            error = form.day.visibleError,
            onFocusLost = { actions.onFieldBlur(TemplateField.Day) },
            enabled = enabled,
        )
        CostScopeFields(
            state = form.scope,
            onScopeSelect = actions.onScopeSelect,
            onApartmentSelect = actions.onApartmentSelect,
            onRoomSelect = actions.onRoomSelect,
            onApartmentBlur = { actions.onFieldBlur(TemplateField.Apartment) },
            onRoomBlur = { actions.onFieldBlur(TemplateField.Room) },
            enabled = enabled,
        )
    }
}
