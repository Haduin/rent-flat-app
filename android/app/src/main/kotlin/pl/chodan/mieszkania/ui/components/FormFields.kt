package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.intl.LocaleList
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.form.filterAmountInput
import pl.chodan.mieszkania.ui.form.filterDayInput
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.asString
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

private val POLISH_KEYBOARD = LocaleList("pl-PL")

/** A single-line text field. [error] replaces the [hint]; [onFocusLost] marks the field touched. */
@Composable
fun TextFieldRow(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: UiText? = null,
    onFocusLost: () -> Unit = {},
    enabled: Boolean = true,
) {
    FormTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        hint = hint,
        error = error,
        onFocusLost = onFocusLost,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Next,
            hintLocales = POLISH_KEYBOARD,
        ),
        modifier = modifier,
    )
}

/** An amount in złoty: decimal keyboard, "zł" suffix, and edits that break the amount format are ignored. */
@Composable
fun AmountField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: UiText? = null,
    onFocusLost: () -> Unit = {},
    enabled: Boolean = true,
) {
    FormTextField(
        value = value,
        onValueChange = { onValueChange(filterAmountInput(value, it)) },
        label = label,
        hint = hint,
        error = error,
        onFocusLost = onFocusLost,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
        suffix = stringResource(R.string.common_currency_suffix),
        modifier = modifier,
    )
}

/** A day of the month: number keyboard, at most two digits. */
@Composable
fun DayField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: UiText? = null,
    onFocusLost: () -> Unit = {},
    enabled: Boolean = true,
) {
    FormTextField(
        value = value,
        onValueChange = { onValueChange(filterDayInput(value, it)) },
        label = label,
        hint = hint,
        error = error,
        onFocusLost = onFocusLost,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        modifier = modifier,
    )
}

@Composable
fun MultilineField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: UiText? = null,
    onFocusLost: () -> Unit = {},
    enabled: Boolean = true,
) {
    FormTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        hint = hint,
        error = error,
        onFocusLost = onFocusLost,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, hintLocales = POLISH_KEYBOARD),
        singleLine = false,
        modifier = modifier,
    )
}

@Composable
private fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String?,
    error: UiText?,
    onFocusLost: () -> Unit,
    enabled: Boolean,
    keyboardOptions: KeyboardOptions,
    modifier: Modifier,
    suffix: String? = null,
    singleLine: Boolean = true,
) {
    val errorText = error?.asString()
    val supporting = errorText ?: hint
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = null != errorText,
        supportingText = supporting?.let { { Text(it) } },
        suffix = suffix?.let { { Text(it) } },
        enabled = enabled,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions = keyboardOptions,
        shape = MaterialTheme.shapes.small,
        colors = formFieldColors(),
        modifier = modifier
            .fillMaxWidth()
            .onFocusLost(onFocusLost),
    )
}

@Composable
internal fun formFieldColors(): TextFieldColors {
    val colors = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        errorContainerColor = colors.surface,
        unfocusedBorderColor = LocalExtraColors.current.muted,
        disabledContainerColor = LocalExtraColors.current.disabledFill,
    )
}

// onFocusChanged also fires once with isFocused=false on first composition, so only a focused-then-unfocused field counts.
@Composable
internal fun Modifier.onFocusLost(onFocusLost: () -> Unit): Modifier {
    var hadFocus by remember { mutableStateOf(false) }
    return onFocusChanged { state ->
        if (state.isFocused) {
            hadFocus = true
        } else if (hadFocus) {
            hadFocus = false
            onFocusLost()
        }
    }
}
