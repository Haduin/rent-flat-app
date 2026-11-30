package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.asString

data class SelectOption<T>(val value: T, val label: String)

/** A read-only dropdown; with no [options] its menu shows one disabled [emptyMessage] item. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SelectField(
    options: List<SelectOption<T>>,
    selected: T?,
    onSelect: (T) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    hint: String? = null,
    error: UiText? = null,
    onFocusLost: () -> Unit = {},
    enabled: Boolean = true,
    emptyMessage: String = stringResource(R.string.common_no_options),
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    // A disabled select cannot be fixed by the user yet (e.g. Pokój before Mieszkanie), so it shows no error.
    val errorText = if (enabled) error?.asString() else null
    val supporting = errorText ?: hint
    val selectedLabel = options.firstOrNull { it.value == selected }?.label
    // M3 shows a placeholder only while the label is floated, which a never-focused read-only field never is. Showing
    // the placeholder as muted text keeps "Wybierz …" visible and floats the label above it, as on web.
    val showsPlaceholder = null == selectedLabel && null != placeholder
    val textStyle = if (showsPlaceholder && enabled) {
        LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        LocalTextStyle.current
    }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedLabel ?: placeholder.orEmpty(),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            textStyle = textStyle,
            label = { Text(label) },
            isError = null != errorText,
            supportingText = supporting?.let { { Text(it) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            colors = formFieldColors(),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled)
                .fillMaxWidth()
                .onFocusLost(onFocusLost),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (options.isEmpty()) {
                DropdownMenuItem(text = { Text(emptyMessage) }, onClick = {}, enabled = false)
            }
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.label) },
                    onClick = {
                        expanded = false
                        onSelect(option.value)
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}
