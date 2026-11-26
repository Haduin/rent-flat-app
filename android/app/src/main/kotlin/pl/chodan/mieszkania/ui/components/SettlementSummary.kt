package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.ITEM_FORMS
import pl.chodan.mieszkania.ui.forCount
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

/**
 * The month's "how much is in, how much is still open" card above a month-scoped list; nothing for an empty month.
 * [settledLabel] is "Wpłacono" / "Zapłacono", [outstandingLabel] "Do zebrania" / "Do zapłaty".
 */
@Composable
fun SettlementSummary(
    items: List<SettlementItem>,
    settledLabel: String,
    outstandingLabel: String,
    modifier: Modifier = Modifier,
) {
    val totals = summarizeSettlement(items) ?: return
    FlatCard(modifier = modifier) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettlementFigure(
                label = settledLabel,
                value = formatPln(totals.settled),
                suffix = stringResource(R.string.common_settlement_of_total, formatPln(totals.total)),
            )
            SettlementFigure(
                label = outstandingLabel,
                value = formatPln(totals.outstanding),
                suffix = stringResource(R.string.common_settlement_open_count, totals.openCount, stringResource(ITEM_FORMS.forCount(totals.openCount))),
            )
            if (0 < totals.lateCount) {
                SettlementFigure(
                    label = stringResource(R.string.common_payment_status_late),
                    value = stringResource(R.string.common_count_with_noun, totals.lateCount, stringResource(ITEM_FORMS.forCount(totals.lateCount))),
                    valueColor = LocalExtraColors.current.overdue,
                )
            }
        }
    }
}

@Composable
private fun SettlementFigure(label: String, value: String, suffix: String? = null, valueColor: Color = Color.Unspecified) {
    val colors = MaterialTheme.colorScheme
    val suffixStyle = SpanStyle(
        fontFamily = MaterialTheme.typography.bodySmall.fontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        color = colors.onSurfaceVariant,
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariant,
        )
        Text(
            text = buildAnnotatedString {
                append(value)
                if (null != suffix) withStyle(suffixStyle) { append(" $suffix") }
            },
            style = MaterialTheme.typography.headlineSmall,
            color = if (Color.Unspecified == valueColor) colors.onSurface else valueColor,
        )
    }
}
