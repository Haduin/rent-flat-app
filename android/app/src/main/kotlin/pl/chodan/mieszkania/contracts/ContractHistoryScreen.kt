package pl.chodan.mieszkania.contracts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.EmptyStateCard
import pl.chodan.mieszkania.ui.components.RefreshableList
import pl.chodan.mieszkania.ui.state.CollectUserMessages
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.asString
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

private const val DIFF_ARROW = " → "
private val MARKER_SIZE = 28.dp
private val EVENT_GAP = 18.dp

/** The pushed history of one contract (web Historia dialog); the shell header's "Wstecz" pops it. */
@Composable
fun ContractHistoryScreen(viewModel: ContractHistoryViewModel, contractId: Int, tenantName: String) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel, contractId) {
        viewModel.show(contractId)
        onPauseOrDispose {}
    }
    CollectUserMessages(viewModel.messages)

    ContractHistoryContent(
        state = state,
        tenantName = tenantName,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
    )
}

@Composable
fun ContractHistoryContent(
    state: LoadState<List<HistoryEvent>>,
    tenantName: String,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RefreshableList(
        state = state,
        onRefresh = onRefresh,
        onRetry = onRetry,
        loadingLabel = stringResource(R.string.contracts_history_loading),
        errorFallback = stringResource(R.string.contracts_history_load_failed),
        header = {
            Text(
                text = stringResource(R.string.contracts_history_title, tenantName),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .semantics { heading() },
            )
        },
        empty = { EmptyStateCard(text = stringResource(R.string.contracts_history_empty)) },
        modifier = modifier,
        itemSpacing = 0.dp,
    ) { events ->
        itemsIndexed(events, key = { _, event -> event.id }) { index, event ->
            TimelineEvent(event = event, isLast = events.lastIndex == index)
        }
    }
}

// The connector runs from under each marker to the next one, so it is drawn on every event but the last.
@Composable
private fun TimelineEvent(event: HistoryEvent, isLast: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.height(IntrinsicSize.Min),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxHeight()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(MARKER_SIZE)
                    .background(markerColor(event.marker.tone), CircleShape),
            ) {
                Icon(
                    painter = painterResource(event.marker.icon),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .weight(1f)
                .padding(top = 4.dp, bottom = if (isLast) 0.dp else EVENT_GAP),
        ) {
            Text(
                text = event.marker.title.asString(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            SecondaryText(event.time)
            event.summary?.let { SecondaryText(it.asString()) }
            if (event.diffs.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.padding(top = 4.dp)) {
                    event.diffs.forEach { DiffLine(it) }
                }
            }
        }
    }
}

@Composable
private fun SecondaryText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun DiffLine(diff: HistoryDiff) {
    val label = stringResource(R.string.contracts_history_diff_label, stringResource(diff.label))
    val from = diff.from.asString()
    val to = diff.to.asString()
    val muted = LocalExtraColors.current.muted
    Text(
        text = buildAnnotatedString {
            append(label)
            withStyle(SpanStyle(color = muted, textDecoration = TextDecoration.LineThrough)) { append(from) }
            append(DIFF_ARROW)
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(to) }
        },
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun markerColor(tone: HistoryMarkerTone): Color {
    val extra = LocalExtraColors.current
    return when (tone) {
        HistoryMarkerTone.Paid -> extra.paid
        HistoryMarkerTone.Accent -> MaterialTheme.colorScheme.primary
        HistoryMarkerTone.Ended -> extra.ended
        HistoryMarkerTone.Neutral -> extra.muted
    }
}
