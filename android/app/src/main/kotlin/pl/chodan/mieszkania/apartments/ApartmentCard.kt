package pl.chodan.mieszkania.apartments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.forCount

private const val MAX_ROOM_COLUMNS = 3
private val ROOM_GAP = 8.dp

// A tile narrower than this many room-name font sizes starts breaking typical room names mid-word.
private const val ROOM_TILE_MIN_WIDTH_IN_FONT_SIZES = 6.3f

/** The flat card shape shared by apartment cards, skeletons and the empty state. */
@Composable
fun FlatCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.surface,
        contentColor = colors.onSurface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.padding(16.dp)) { content() }
    }
}

@Composable
fun ApartmentCard(apartment: ApartmentItem, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    FlatCard(modifier = modifier) {
        Column {
            // The count sits beside the name while both fit on one line and wraps below it otherwise.
            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                ApartmentName(name = apartment.name, modifier = Modifier.alignByBaseline())
                RoomCount(count = apartment.rooms.size, modifier = Modifier.alignByBaseline())
            }
            if (apartment.rooms.isEmpty()) {
                Text(
                    text = stringResource(R.string.apartment_no_rooms),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            } else {
                RoomsLabel(modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
                RoomGrid(rooms = apartment.rooms)
            }
        }
    }
}

@Composable
private fun ApartmentName(name: String, modifier: Modifier = Modifier) {
    Text(
        text = name,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
private fun RoomCount(count: Int, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            text = stringResource(ROOM_FORMS.forCount(count)),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

// Shown in capitals like the mockup's CSS text-transform; screen readers get the sentence-case word.
@Composable
private fun RoomsLabel(modifier: Modifier = Modifier) {
    val label = stringResource(R.string.rooms_label)
    Text(
        text = label.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { contentDescription = label },
    )
}

@Composable
private fun RoomGrid(rooms: List<String>) {
    val minTileWidth = with(LocalDensity.current) { MaterialTheme.typography.labelLarge.fontSize.toDp() } *
        ROOM_TILE_MIN_WIDTH_IN_FONT_SIZES
    BoxWithConstraints {
        val columns = roomColumns(availableWidth = maxWidth, minTileWidth = minTileWidth)
        Column(verticalArrangement = Arrangement.spacedBy(ROOM_GAP)) {
            rooms.chunked(columns).forEach { row ->
                RoomRow(row = row, columns = columns)
            }
        }
    }
}

private fun roomColumns(availableWidth: Dp, minTileWidth: Dp): Int =
    ((availableWidth + ROOM_GAP) / (minTileWidth + ROOM_GAP)).toInt().coerceIn(1, MAX_ROOM_COLUMNS)

@Composable
private fun RoomRow(row: List<String>, columns: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(ROOM_GAP),
        modifier = Modifier.height(IntrinsicSize.Min),
    ) {
        row.forEach { room ->
            RoomTile(
                name = room,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
    }
}

@Composable
private fun RoomTile(name: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .heightIn(min = 44.dp)
            .background(colors.surfaceContainerLow, shape)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(10.dp),
    ) {
        Text(text = name, style = MaterialTheme.typography.labelLarge)
    }
}
