package pl.chodan.mieszkania.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.BadgeTone
import pl.chodan.mieszkania.ui.components.FlatCard
import pl.chodan.mieszkania.ui.components.PageHeader
import pl.chodan.mieszkania.ui.components.RefreshableList
import pl.chodan.mieszkania.ui.components.SkeletonBlock
import pl.chodan.mieszkania.ui.components.StatTile
import pl.chodan.mieszkania.ui.components.StatusBadge
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.state.CollectUserMessages
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

private val ROOM_SQUARE = 20.dp

/** Where the Dashboard's tappable figures lead; the shell turns each into a tab or a push. */
class DashboardNavigation(
    val onOpenApartments: () -> Unit,
    val onOpenContracts: () -> Unit,
    val onOpenPayments: () -> Unit,
    val onOpenExpenses: () -> Unit,
    val onOpenApartment: (apartmentId: Int) -> Unit,
)

@Composable
fun DashboardScreen(viewModel: DashboardViewModel, navigation: DashboardNavigation) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onVisible()
        onPauseOrDispose {}
    }
    CollectUserMessages(viewModel.messages)

    DashboardContent(state = state, navigation = navigation, onRefresh = viewModel::refresh, onRetry = viewModel::retry)
}

@Composable
fun DashboardContent(
    state: LoadState<DashboardItem>,
    navigation: DashboardNavigation,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 12dp between items; the extra top/bottom paddings below give the 28dp gaps between the dashboard's sections.
    RefreshableList(
        state = state,
        onRefresh = onRefresh,
        onRetry = onRetry,
        loadingLabel = stringResource(R.string.dashboard_loading),
        errorFallback = stringResource(R.string.dashboard_load_failed),
        header = { DashboardHeader(state) },
        // Never empty: without apartments the section title stays with no cards, as on web.
        empty = {},
        modifier = modifier,
        itemSpacing = 12.dp,
    ) { item ->
        item { KpiBlock(overview = item.overview, navigation = navigation, modifier = Modifier.padding(top = 16.dp)) }
        item {
            Text(
                text = stringResource(R.string.dashboard_apartments_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .semantics { heading() },
            )
        }
        items(item.apartments, key = { it.id }) { apartment ->
            ApartmentStatsCard(apartment = apartment, onClick = { navigation.onOpenApartment(apartment.id) })
        }
    }
}

@Composable
private fun DashboardHeader(state: LoadState<DashboardItem>) {
    PageHeader(
        title = stringResource(R.string.dashboard_title),
        subtitle = when (state) {
            LoadState.Loading -> {
                { SkeletonBlock(width = 220.dp, height = 14.dp, modifier = Modifier.padding(top = 5.dp)) }
            }
            is LoadState.Content -> {
                { SubtitleLine(state.data.overview.subtitle()) }
            }
            is LoadState.Empty, is LoadState.Error -> null
        },
    )
}

@Composable
private fun SubtitleLine(subtitle: DashboardSubtitle) {
    Text(
        text = subtitleText(subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun subtitleText(subtitle: DashboardSubtitle): AnnotatedString {
    val numberStyle = SpanStyle(
        fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
    )
    val parts = listOf(
        subtitle.apartments to stringResource(subtitle.apartmentsNoun),
        subtitle.rooms to stringResource(subtitle.roomsNoun),
        subtitle.occupiedRooms to stringResource(R.string.dashboard_occupied_rooms),
    )
    return buildAnnotatedString {
        parts.forEachIndexed { index, (count, noun) ->
            if (0 < index) append(" · ")
            withStyle(numberStyle) { append(count.toString()) }
            append(" $noun")
        }
    }
}

// Phones get the web tiles as ledger lines, the dark net figure first.
@Composable
private fun KpiBlock(overview: DashboardOverview, navigation: DashboardNavigation, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier) {
        StatTile(
            label = stringResource(R.string.dashboard_net_label),
            value = formatPln(overview.netResult),
            caption = stringResource(netCaption(overview.netResult)),
            captionTone = netCaptionTone(overview.netResult),
            dark = true,
        )
        StatTile(
            label = stringResource(R.string.dashboard_occupancy_label),
            value = percentText(overview.occupancyPercent),
            caption = stringResource(R.string.dashboard_occupancy_caption, overview.occupiedRooms, overview.totalRooms),
            captionTone = occupancyTone(overview.totalRooms, overview.occupancyPercent),
            icon = R.drawable.ic_grid,
            onClick = navigation.onOpenApartments,
        )
        StatTile(
            label = stringResource(R.string.dashboard_rent_label),
            value = formatPln(overview.activeMonthlyRent),
            caption = stringResource(R.string.dashboard_rent_caption),
            icon = R.drawable.ic_card,
            onClick = navigation.onOpenContracts,
        )
        StatTile(
            label = stringResource(R.string.dashboard_income_label),
            value = formatPln(overview.incomeCollected),
            caption = stringResource(R.string.dashboard_income_caption),
            icon = R.drawable.ic_trending_up,
            onClick = navigation.onOpenPayments,
        )
        StatTile(
            label = stringResource(R.string.dashboard_costs_label),
            value = formatPln(overview.costs),
            caption = stringResource(R.string.dashboard_costs_caption),
            icon = R.drawable.ic_wallet,
            onClick = navigation.onOpenExpenses,
        )
    }
}

@Composable
private fun ApartmentStatsCard(apartment: DashboardApartment, onClick: () -> Unit) {
    FlatCard(
        modifier = Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                Text(
                    text = apartment.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                StatusBadge(
                    text = stringResource(R.string.dashboard_apartment_occupancy, percentText(apartment.occupancyPercent)),
                    tone = occupancyTone(apartment.totalRooms, apartment.occupancyPercent),
                )
            }
            RoomSquares(total = apartment.totalRooms, occupied = apartment.occupiedRooms)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                FooterLine(label = stringResource(R.string.dashboard_rent_footer), value = formatPln(apartment.activeMonthlyRent))
                FooterLine(
                    label = stringResource(R.string.dashboard_net_footer),
                    value = formatPln(apartment.netResult),
                    valueColor = netColor(apartment.netResult),
                )
            }
        }
    }
}

@Composable
private fun RoomSquares(total: Int, occupied: Int) {
    val extra = LocalExtraColors.current
    val outline = MaterialTheme.colorScheme.outline
    val shape = RoundedCornerShape(6.dp)
    val description = stringResource(R.string.dashboard_room_dots, occupied, total)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.clearAndSetSemantics { contentDescription = description },
    ) {
        repeat(total) { index ->
            val square = Modifier.size(ROOM_SQUARE)
            Box(
                modifier = if (index < occupied) {
                    square.background(extra.paid, shape)
                } else {
                    square
                        .background(extra.neutralSoft, shape)
                        .border(1.dp, outline, shape)
                },
            )
        }
    }
}

@Composable
private fun FooterLine(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = false,
            modifier = Modifier.weight(1f),
        )
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = valueColor, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun netColor(netResult: Double): Color {
    val extra = LocalExtraColors.current
    return if (BadgeTone.Success == netTone(netResult)) extra.paid else extra.overdue
}
