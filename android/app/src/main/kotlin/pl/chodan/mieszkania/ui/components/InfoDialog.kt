package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.chodan.mieszkania.R

/** One label/value row of a [DetailList]: the value as plain text, as a [badge] in that tone, or [emphasized] in bold. */
data class DetailItem(
    val label: String,
    val value: String,
    val badge: BadgeTone? = null,
    val emphasized: Boolean = false,
)

/** A read-only details dialog: the [items] as a [DetailList] and a single "Zamknij" button. */
@Composable
fun InfoDialog(title: String, items: List<DetailItem>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { DetailList(items = items, modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
            ) {
                Text(stringResource(R.string.common_close))
            }
        },
    )
}

/** Label/value rows: the secondary label at the start, the value at the end, wrapping when long. */
@Composable
fun DetailList(items: List<DetailItem>, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.fillMaxWidth()) {
        items.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                    modifier = Modifier.padding(end = 12.dp),
                )
                Box(contentAlignment = Alignment.CenterEnd, modifier = Modifier.weight(1f)) {
                    if (null != item.badge) {
                        StatusBadge(text = item.value, tone = item.badge)
                    } else {
                        Text(
                            text = item.value,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (item.emphasized) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
    }
}
