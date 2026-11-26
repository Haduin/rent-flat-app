package pl.chodan.mieszkania.apartments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.FlatCard
import pl.chodan.mieszkania.ui.components.RowActionIconButton
import pl.chodan.mieszkania.ui.components.RowActionVariant
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

/**
 * One room of the detail grid: dashed and "wolny" when free, a green dot with the tenant and rent when occupied.
 * Only a free room can be deleted, as on web.
 */
@Composable
fun RoomTile(room: RoomItem, onRename: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val occupant = room.occupant
    FlatCard(dashed = null == occupant, modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // The actions sit beside the name while both fit and wrap below it otherwise, so names never break mid-word.
            FlowRow(
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                RoomName(name = room.name, occupied = null != occupant)
                Row {
                    RowActionIconButton(
                        icon = R.drawable.ic_pencil,
                        contentDescription = stringResource(R.string.apartments_rename_room_action, room.name),
                        onClick = onRename,
                        variant = RowActionVariant.Ghost,
                    )
                    if (null == occupant) {
                        RowActionIconButton(
                            icon = R.drawable.ic_trash,
                            contentDescription = stringResource(R.string.apartments_delete_room_action, room.name),
                            onClick = onDelete,
                            variant = RowActionVariant.DangerOutline,
                        )
                    }
                }
            }
            if (null == occupant) {
                Text(
                    text = stringResource(R.string.apartments_room_free),
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalExtraColors.current.muted,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = occupant.tenantName, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    Text(
                        text = occupant.rent?.let(::formatPln).orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun RoomName(name: String, occupied: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
        if (occupied) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(LocalExtraColors.current.paid, CircleShape),
            )
        }
    }
}
