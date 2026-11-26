package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.time.Month
import java.time.YearMonth
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.format.monthLabel
import pl.chodan.mieszkania.ui.format.shortMonthLabel

private const val GRID_COLUMNS = 3

/** A year page of 12 months; picking one sets it and closes. Focus starts on the [selected] month. */
@Composable
fun MonthPickerDialog(
    selected: YearMonth,
    onPick: (YearMonth) -> Unit,
    onDismiss: () -> Unit,
    currentMonth: YearMonth = YearMonth.now(),
) {
    var year by rememberSaveable { mutableIntStateOf(selected.year) }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.width(272.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                YearHeader(year = year, onPrevious = { year -= 1 }, onNext = { year += 1 })
                MonthGrid(year = year, selected = selected, onPick = onPick)
                if (currentMonth != selected) {
                    OutlinedButton(
                        onClick = { onPick(currentMonth) },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp),
                    ) {
                        Text(text = stringResource(R.string.common_current_month), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun YearHeader(year: Int, onPrevious: () -> Unit, onNext: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onPrevious, modifier = Modifier.size(44.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_left),
                contentDescription = stringResource(R.string.common_previous_year),
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = year.toString(),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = stringResource(R.string.common_next_year),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun MonthGrid(year: Int, selected: YearMonth, onPick: (YearMonth) -> Unit) {
    val selectedFocus = remember { FocusRequester() }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Month.entries.chunked(GRID_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { month ->
                    val cell = YearMonth.of(year, month)
                    MonthCell(
                        month = cell,
                        isSelected = selected == cell,
                        onClick = { onPick(cell) },
                        modifier = Modifier
                            .weight(1f)
                            .then(if (selected == cell) Modifier.focusRequester(selectedFocus) else Modifier),
                    )
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        if (selected.year == year) selectedFocus.requestFocus()
    }
}

@Composable
private fun MonthCell(month: YearMonth, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val fullLabel = monthLabel(month)
    TextButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.textButtonColors(
            containerColor = if (isSelected) colors.primaryContainer else Color.Transparent,
            contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
        ),
        modifier = modifier
            .heightIn(min = 44.dp)
            .semantics {
                contentDescription = fullLabel
                selected = isSelected
            },
    ) {
        Text(text = shortMonthLabel(month.month), style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}
