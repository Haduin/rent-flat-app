package pl.chodan.mieszkania.apartments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.ROOM_FORMS
import pl.chodan.mieszkania.ui.components.ConfirmDialog
import pl.chodan.mieszkania.ui.components.EmptyStateCard
import pl.chodan.mieszkania.ui.components.RefreshableList
import pl.chodan.mieszkania.ui.components.RowActionButton
import pl.chodan.mieszkania.ui.components.RowActionVariant
import pl.chodan.mieszkania.ui.components.SkeletonBlock
import pl.chodan.mieszkania.ui.forCount
import pl.chodan.mieszkania.ui.state.CollectUserMessages
import pl.chodan.mieszkania.ui.state.LoadState

private const val ROOM_COLUMNS = 2
private val ROOM_GAP = 10.dp

@Composable
fun ApartmentDetailScreen(viewModel: ApartmentDetailViewModel, apartmentId: Int) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nameForm by viewModel.nameForm.collectAsStateWithLifecycle()
    val roomDelete by viewModel.roomDelete.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel, apartmentId) {
        viewModel.onVisible(apartmentId)
        onPauseOrDispose {}
    }
    CollectUserMessages(viewModel.messages)

    ApartmentDetailContent(
        state = state,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onRenameApartment = viewModel::openRenameApartment,
        onAddRoom = viewModel::openAddRoom,
        onRenameRoom = viewModel::openRenameRoom,
        onDeleteRoom = viewModel::askDeleteRoom,
    )

    nameForm?.let { form ->
        NameFormScreen(
            form = form,
            onNameChange = viewModel::onNameChange,
            onNameBlur = viewModel::onNameBlur,
            onSubmit = viewModel::submitName,
            onDismiss = viewModel::dismissNameForm,
        )
    }

    roomDelete?.let { pending ->
        ConfirmDialog(
            title = stringResource(R.string.apartments_delete_room_title, pending.item.name),
            text = stringResource(R.string.apartments_delete_room_text),
            confirmLabel = stringResource(R.string.apartments_delete_room_confirm),
            onConfirm = viewModel::confirmDeleteRoom,
            onDismiss = viewModel::dismissDeleteRoom,
            danger = true,
            inProgress = pending.inProgress,
        )
    }
}

@Composable
fun ApartmentDetailContent(
    state: LoadState<ApartmentItem?>,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onRenameApartment: (currentName: String) -> Unit,
    onAddRoom: () -> Unit,
    onRenameRoom: (RoomItem) -> Unit,
    onDeleteRoom: (RoomItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    RefreshableList(
        state = state,
        onRefresh = onRefresh,
        onRetry = onRetry,
        loadingLabel = stringResource(R.string.apartments_loading),
        errorFallback = stringResource(R.string.apartments_load_failed),
        header = {
            when (state) {
                LoadState.Loading -> SkeletonBlock(width = 180.dp, height = 25.dp)
                is LoadState.Content -> state.data?.let {
                    DetailHeader(apartment = it, onRename = { onRenameApartment(it.name) }, onAddRoom = onAddRoom)
                }
                is LoadState.Empty, is LoadState.Error -> Unit
            }
        },
        empty = { EmptyStateCard(text = stringResource(R.string.apartments_not_found)) },
        modifier = modifier,
        itemSpacing = ROOM_GAP,
    ) { apartment ->
        if (null != apartment) {
            roomsSection(apartment = apartment, onRenameRoom = onRenameRoom, onDeleteRoom = onDeleteRoom)
        }
    }
}

@Composable
private fun DetailHeader(apartment: ApartmentItem, onRename: () -> Unit, onAddRoom: () -> Unit) {
    val roomCount = apartment.rooms.size
    Column(modifier = Modifier.padding(bottom = 14.dp)) {
        Text(
            text = apartment.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.common_count_with_noun, roomCount, stringResource(ROOM_FORMS.forCount(roomCount))),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(top = 14.dp),
        ) {
            RowActionButton(
                text = stringResource(R.string.apartments_rename),
                onClick = onRename,
                icon = R.drawable.ic_pencil,
            )
            RowActionButton(
                text = stringResource(R.string.apartments_add_room),
                onClick = onAddRoom,
                variant = RowActionVariant.Primary,
                icon = R.drawable.ic_plus,
            )
        }
    }
}

private fun LazyListScope.roomsSection(
    apartment: ApartmentItem,
    onRenameRoom: (RoomItem) -> Unit,
    onDeleteRoom: (RoomItem) -> Unit,
) {
    item {
        Text(
            text = stringResource(R.string.apartments_rooms_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
    }
    if (apartment.rooms.isEmpty()) {
        item {
            Text(
                text = stringResource(R.string.apartments_no_rooms),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    items(apartment.rooms.chunked(ROOM_COLUMNS), key = { row -> row.first().id }) { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(ROOM_GAP), modifier = Modifier.height(IntrinsicSize.Min)) {
            row.forEach { room ->
                RoomTile(
                    room = room,
                    onRename = { onRenameRoom(room) },
                    onDelete = { onDeleteRoom(room) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
            }
            repeat(ROOM_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}
