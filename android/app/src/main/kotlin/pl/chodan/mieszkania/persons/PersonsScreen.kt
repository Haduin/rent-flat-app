package pl.chodan.mieszkania.persons

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import pl.chodan.mieszkania.ui.components.RowActionIconButton
import pl.chodan.mieszkania.ui.components.RowActionVariant
import pl.chodan.mieszkania.ui.components.SearchField
import pl.chodan.mieszkania.ui.components.StackedCard
import pl.chodan.mieszkania.ui.components.StackedLine
import pl.chodan.mieszkania.ui.components.StatusBadge
import pl.chodan.mieszkania.ui.components.ToggleCheckboxRow
import pl.chodan.mieszkania.ui.state.CollectUserMessages
import pl.chodan.mieszkania.ui.state.LoadState

@Composable
fun PersonsScreen(viewModel: PersonsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onVisible()
        onPauseOrDispose {}
    }
    CollectUserMessages(viewModel.messages)

    PersonsContent(
        state = state,
        filter = filter,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onAdd = viewModel::openCreateForm,
        onSearchChange = viewModel::onSearchChange,
        onOnlyResidentsChange = viewModel::onOnlyResidentsChange,
        onEdit = viewModel::openEditForm,
    )

    form?.let {
        PersonFormScreen(
            form = it,
            onFieldChange = viewModel::onFieldChange,
            onFieldBlur = viewModel::onFieldBlur,
            onSubmit = viewModel::submitForm,
            onDismiss = viewModel::dismissForm,
        )
    }
}

@Composable
fun PersonsContent(
    state: LoadState<List<PersonItem>>,
    filter: PersonsFilter,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onAdd: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOnlyResidentsChange: (Boolean) -> Unit,
    onEdit: (PersonItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    RefreshableList(
        state = state,
        onRefresh = onRefresh,
        onRetry = onRetry,
        loadingLabel = stringResource(R.string.persons_loading),
        errorFallback = stringResource(R.string.persons_load_failed),
        header = {
            PersonsHeader(
                filter = filter,
                onAdd = onAdd,
                onSearchChange = onSearchChange,
                onOnlyResidentsChange = onOnlyResidentsChange,
            )
        },
        empty = { EmptyStateCard(text = stringResource(filter.emptyText)) },
        modifier = modifier,
        itemSpacing = 12.dp,
    ) { persons ->
        items(persons, key = { it.id }) { PersonCard(person = it, onEdit = { onEdit(it) }) }
    }
}

@Composable
private fun PersonsHeader(
    filter: PersonsFilter,
    onAdd: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOnlyResidentsChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PageHeader(title = stringResource(R.string.persons_title)) {
            RowActionButton(
                text = stringResource(R.string.persons_add),
                onClick = onAdd,
                variant = RowActionVariant.Primary,
                icon = R.drawable.ic_plus,
            )
        }
        Column {
            SearchField(
                value = filter.search,
                onValueChange = onSearchChange,
                placeholder = stringResource(R.string.persons_search_placeholder),
                contentDescription = stringResource(R.string.persons_search_label),
            )
            ToggleCheckboxRow(
                label = stringResource(R.string.persons_only_residents),
                checked = filter.onlyResidents,
                onCheckedChange = onOnlyResidentsChange,
            )
        }
    }
}

@Composable
private fun PersonCard(person: PersonItem, onEdit: () -> Unit) {
    val badge = personStatusBadge(person)
    StackedCard(
        actions = {
            RowActionIconButton(
                icon = R.drawable.ic_pencil,
                contentDescription = stringResource(R.string.persons_edit, person.fullName),
                onClick = onEdit,
            )
        },
    ) {
        StackedLine(label = stringResource(R.string.persons_first_name), value = person.firstName)
        StackedLine(label = stringResource(R.string.persons_last_name), value = person.lastName)
        StackedLine(label = stringResource(R.string.persons_document), value = personValue(person.documentNumber))
        StackedLine(label = stringResource(R.string.persons_nationality), value = personValue(person.nationality))
        StackedLine(label = stringResource(R.string.persons_status)) {
            StatusBadge(text = stringResource(badge.label), tone = badge.tone)
        }
    }
}
