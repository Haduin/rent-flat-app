package pl.chodan.mieszkania.persons

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.FormScreen
import pl.chodan.mieszkania.ui.components.TextFieldRow

/** The add and edit person form (web `PersonDialog`). */
@Composable
fun PersonFormScreen(
    form: PersonFormState,
    onFieldChange: (PersonField, String) -> Unit,
    onFieldBlur: (PersonField) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val target = form.target
    FormScreen(
        title = when (target) {
            PersonFormTarget.New -> stringResource(R.string.persons_new_title)
            is PersonFormTarget.Edit -> stringResource(R.string.persons_edit_title, target.person.fullName)
        },
        submitLabel = stringResource(
            if (PersonFormTarget.New == target) R.string.persons_create_submit else R.string.persons_edit_submit,
        ),
        onSubmit = onSubmit,
        onDismiss = onDismiss,
        inProgress = form.inProgress,
        formError = form.banner,
    ) {
        PersonField.entries.forEach { field ->
            val state = form.field(field)
            TextFieldRow(
                value = state.value,
                onValueChange = { onFieldChange(field, it) },
                label = stringResource(field.label),
                hint = if (PersonField.DocumentNumber == field) stringResource(R.string.persons_document_hint) else null,
                error = state.visibleError,
                onFocusLost = { onFieldBlur(field) },
                enabled = !form.inProgress,
            )
        }
    }
}
