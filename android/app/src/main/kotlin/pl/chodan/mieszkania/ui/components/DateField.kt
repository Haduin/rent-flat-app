package pl.chodan.mieszkania.ui.components

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.util.Locale
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.format.formatDatePl
import pl.chodan.mieszkania.ui.format.pickerMillisToLocalDate
import pl.chodan.mieszkania.ui.format.toIso
import pl.chodan.mieszkania.ui.format.toPickerMillis
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.asString

private val POLISH: Locale = Locale.forLanguageTag("pl-PL")
private val OPEN_KEYS = setOf(Key.Enter, Key.NumPadEnter, Key.DirectionCenter, Key.Spacebar)

/**
 * A read-only date field ("01.08.2026") that opens the date picker on tap, on the TalkBack click action and on
 * Enter or Space from a keyboard. [onFocusLost] marks the field touched
 * when the picker closes, the field's equivalent of losing focus.
 */
@Composable
fun DateField(
    value: LocalDate?,
    onValueChange: (LocalDate) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    error: UiText? = null,
    onFocusLost: () -> Unit = {},
    enabled: Boolean = true,
) {
    var isPickerVisible by rememberSaveable { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource, enabled) {
        interactionSource.interactions.collect { interaction ->
            if (enabled && interaction is PressInteraction.Release) isPickerVisible = true
        }
    }
    val errorText = error?.asString()
    val supporting = errorText ?: hint
    OutlinedTextField(
        value = value?.let { formatDatePl(toIso(it)) }.orEmpty(),
        onValueChange = {},
        readOnly = true,
        enabled = enabled,
        label = { Text(label) },
        isError = null != errorText,
        supportingText = supporting?.let { { Text(it) } },
        trailingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_calendar),
                contentDescription = stringResource(R.string.common_choose_date),
                modifier = Modifier.size(20.dp),
            )
        },
        singleLine = true,
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.small,
        colors = formFieldColors(),
        modifier = modifier
            .fillMaxWidth()
            .onPreviewKeyEvent { event ->
                val handled = enabled && event.key in OPEN_KEYS
                if (handled && KeyEventType.KeyUp == event.type) isPickerVisible = true
                handled
            }
            .semantics {
                role = Role.Button
                if (enabled) {
                    onClick {
                        isPickerVisible = true
                        true
                    }
                }
            },
    )
    if (isPickerVisible) {
        PolishDatePickerDialog(
            initial = value,
            onPick = onValueChange,
            onClose = {
                isPickerVisible = false
                onFocusLost()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PolishDatePickerDialog(initial: LocalDate?, onPick: (LocalDate) -> Unit, onClose: () -> Unit) {
    PolishLocale {
        val state = rememberDatePickerState(initialSelectedDateMillis = initial?.toPickerMillis())
        DatePickerDialog(
            onDismissRequest = onClose,
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { onPick(pickerMillisToLocalDate(it)) }
                        onClose()
                    },
                ) { Text(stringResource(R.string.common_ok)) }
            },
            dismissButton = {
                TextButton(onClick = onClose) { Text(stringResource(R.string.common_cancel)) }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

// The picker takes its strings from LocalContext's resources and its calendar locale (month names, first weekday)
// from LocalConfiguration, so both are swapped for pl-PL here instead of changing the whole app's locale.
@Composable
private fun PolishLocale(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val configuration = remember(baseConfiguration) { Configuration(baseConfiguration).apply { setLocale(POLISH) } }
    val polishContext = remember(context, configuration) { PolishResourcesContext(context, configuration) }
    CompositionLocalProvider(
        LocalConfiguration provides configuration,
        LocalContext provides polishContext,
        LocalResources provides polishContext.resources,
        content = content,
    )
}

private class PolishResourcesContext(base: Context, configuration: Configuration) : ContextWrapper(base) {
    private val polishResources: Resources = base.createConfigurationContext(configuration).resources

    override fun getResources(): Resources = polishResources
}
