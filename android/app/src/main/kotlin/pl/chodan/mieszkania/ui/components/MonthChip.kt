package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.YearMonth
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.format.monthLabel

/** The header's month switch: ‹ previous, the month label that opens the picker, next ›. */
@Composable
fun MonthChip(
    month: YearMonth,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val label = monthLabel(month)
    Surface(
        color = colors.surface,
        contentColor = colors.onSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, colors.outline),
        modifier = modifier.semantics { isTraversalGroup = true },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MonthStepButton(icon = R.drawable.ic_chevron_left, contentDescription = stringResource(R.string.common_previous_month), onClick = onPrevious)
            val chooseLabel = stringResource(R.string.common_choose_month, label)
            TextButton(
                onClick = onOpenPicker,
                shape = MaterialTheme.shapes.small,
                contentPadding = PaddingValues(horizontal = 8.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurface),
                modifier = Modifier
                    .defaultMinSize(minWidth = 136.dp, minHeight = 44.dp)
                    .semantics {
                        contentDescription = chooseLabel
                        liveRegion = LiveRegionMode.Polite
                    },
            ) {
                Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
            }
            MonthStepButton(icon = R.drawable.ic_chevron_right, contentDescription = stringResource(R.string.common_next_month), onClick = onNext)
        }
    }
}

@Composable
private fun MonthStepButton(icon: Int, contentDescription: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(painter = painterResource(icon), contentDescription = contentDescription, modifier = Modifier.size(18.dp))
    }
}
