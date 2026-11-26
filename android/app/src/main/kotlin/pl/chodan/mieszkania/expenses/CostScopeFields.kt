package pl.chodan.mieszkania.expenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.SegmentedControl
import pl.chodan.mieszkania.ui.components.SelectField
import pl.chodan.mieszkania.ui.components.SelectOption

/**
 * The "Dotyczy" segments, then the Mieszkanie select (not for Ogólny) and the Pokój select (only for Pokój), spaced
 * like the rows of a form.
 */
@Composable
fun CostScopeFields(
    state: CostScopeState,
    onScopeSelect: (CostScope) -> Unit,
    onApartmentSelect: (Int) -> Unit,
    onRoomSelect: (Int) -> Unit,
    onApartmentBlur: () -> Unit,
    onRoomBlur: () -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.cost_scope_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            SegmentedControl(
                options = CostScope.entries.map { SelectOption(it, stringResource(it.label)) },
                selected = state.scope,
                onSelect = onScopeSelect,
                enabled = enabled,
            )
            if (CostScope.General == state.scope) {
                Text(
                    text = stringResource(R.string.cost_scope_general_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (CostScope.General != state.scope) {
            SelectField(
                options = state.apartments.map { SelectOption(it.id, it.name) },
                selected = state.apartment.value,
                onSelect = onApartmentSelect,
                label = stringResource(R.string.cost_scope_apartment),
                placeholder = stringResource(R.string.cost_scope_apartment_placeholder),
                error = state.apartment.visibleError,
                onFocusLost = onApartmentBlur,
                enabled = enabled,
            )
        }
        if (CostScope.Room == state.scope) {
            val noApartment = null == state.apartment.value
            SelectField(
                options = state.roomOptions.map { SelectOption(it.id, it.name) },
                selected = state.room.value,
                onSelect = onRoomSelect,
                label = stringResource(R.string.cost_scope_room_field),
                placeholder = stringResource(
                    if (noApartment) R.string.cost_scope_room_placeholder_no_apartment else R.string.cost_scope_room_placeholder,
                ),
                error = state.room.visibleError,
                onFocusLost = onRoomBlur,
                enabled = enabled && !noApartment,
                emptyMessage = stringResource(R.string.cost_scope_no_rooms),
            )
        }
    }
}
