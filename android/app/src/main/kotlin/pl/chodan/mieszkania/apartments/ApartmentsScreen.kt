package pl.chodan.mieszkania.apartments

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.EmptyStateCard
import pl.chodan.mieszkania.ui.components.PageHeader
import pl.chodan.mieszkania.ui.components.RefreshableList
import pl.chodan.mieszkania.ui.components.RowActionButton
import pl.chodan.mieszkania.ui.components.RowActionVariant
import pl.chodan.mieszkania.ui.state.CollectUserMessages
import pl.chodan.mieszkania.ui.state.LoadState

@Composable
fun ApartmentsScreen(viewModel: ApartmentsViewModel, onOpenApartment: (Int) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val nameForm by viewModel.nameForm.collectAsStateWithLifecycle()
    val openApartment by rememberUpdatedState(onOpenApartment)
    LifecycleResumeEffect(viewModel) {
        viewModel.onVisible()
        onPauseOrDispose {}
    }
    LaunchedEffect(viewModel) { viewModel.openApartment.collect { openApartment(it) } }
    CollectUserMessages(viewModel.messages)

    ApartmentsContent(
        state = state,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onAdd = viewModel::openCreateForm,
        onOpenApartment = onOpenApartment,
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
}

@Composable
fun ApartmentsContent(
    state: LoadState<List<ApartmentItem>>,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onAdd: () -> Unit,
    onOpenApartment: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    RefreshableList(
        state = state,
        onRefresh = onRefresh,
        onRetry = onRetry,
        loadingLabel = stringResource(R.string.apartments_loading),
        errorFallback = stringResource(R.string.apartments_load_failed),
        header = {
            // With the list's 12dp spacing this gives the 24dp section gap of the apartments pages.
            PageHeader(title = stringResource(R.string.apartments_title), modifier = Modifier.padding(bottom = 12.dp)) {
                RowActionButton(
                    text = stringResource(R.string.apartments_add),
                    onClick = onAdd,
                    variant = RowActionVariant.Primary,
                    icon = R.drawable.ic_plus,
                )
            }
        },
        empty = { EmptyStateCard(text = stringResource(R.string.apartments_empty)) },
        modifier = modifier,
        itemSpacing = 12.dp,
    ) { apartments ->
        items(apartments, key = { it.id }) { ApartmentCard(apartment = it, onClick = { onOpenApartment(it.id) }) }
    }
}
