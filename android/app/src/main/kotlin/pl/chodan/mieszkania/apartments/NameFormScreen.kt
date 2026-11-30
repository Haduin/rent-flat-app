package pl.chodan.mieszkania.apartments

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.FormScreen
import pl.chodan.mieszkania.ui.components.TextFieldRow

/** The one-field form behind all four name actions (web `NameDialog`). */
@Composable
fun NameFormScreen(
    form: NameFormState,
    onNameChange: (String) -> Unit,
    onNameBlur: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    FormScreen(
        title = stringResource(form.target.title),
        submitLabel = stringResource(R.string.common_save),
        onSubmit = onSubmit,
        onDismiss = onDismiss,
        inProgress = form.inProgress,
        formError = form.banner,
    ) {
        TextFieldRow(
            value = form.name.value,
            onValueChange = onNameChange,
            label = stringResource(form.target.label),
            error = form.name.visibleError,
            onFocusLost = onNameBlur,
            enabled = !form.inProgress,
        )
    }
}
