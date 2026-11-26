package pl.chodan.mieszkania.templates

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.ConfirmDialog
import pl.chodan.mieszkania.ui.components.EmptyStateCard
import pl.chodan.mieszkania.ui.components.PageHeader
import pl.chodan.mieszkania.ui.components.RefreshableList
import pl.chodan.mieszkania.ui.components.RowActionButton
import pl.chodan.mieszkania.ui.components.RowActionIconButton
import pl.chodan.mieszkania.ui.components.RowActionVariant
import pl.chodan.mieszkania.ui.components.StackedCard
import pl.chodan.mieszkania.ui.components.StackedLine
import pl.chodan.mieszkania.ui.components.StatusBadge
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.state.CollectUserMessages
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.asString

@Composable
fun TemplatesScreen(viewModel: TemplatesViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val disable by viewModel.disable.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.onVisible()
        onPauseOrDispose {}
    }
    CollectUserMessages(viewModel.messages)

    TemplatesContent(
        state = state,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
        onAdd = viewModel::openCreateForm,
        onEdit = viewModel::openEditForm,
        onDisable = viewModel::askDisable,
    )

    form?.let {
        TemplateFormScreen(
            form = it,
            actions = TemplateFormActions(
                onCategorySelect = viewModel::onCategorySelect,
                onAmountChange = viewModel::onAmountChange,
                onDayChange = viewModel::onDayChange,
                onScopeSelect = viewModel::onScopeSelect,
                onApartmentSelect = viewModel::onApartmentSelect,
                onRoomSelect = viewModel::onRoomSelect,
                onFieldBlur = viewModel::onFieldBlur,
                onSubmit = viewModel::submitForm,
                onDismiss = viewModel::dismissForm,
            ),
        )
    }

    disable?.let { pending ->
        val template = pending.item
        ConfirmDialog(
            title = stringResource(
                R.string.templates_disable_title,
                stringResource(template.category.label),
                templateDisableTarget(template).asString(),
                formatPln(template.amount),
            ),
            text = stringResource(R.string.templates_disable_text),
            confirmLabel = stringResource(R.string.templates_disable),
            onConfirm = viewModel::confirmDisable,
            onDismiss = viewModel::dismissDisable,
            danger = true,
            inProgress = pending.inProgress,
        )
    }
}

@Composable
fun TemplatesContent(
    state: LoadState<List<TemplateItem>>,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (TemplateItem) -> Unit,
    onDisable: (TemplateItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    RefreshableList(
        state = state,
        onRefresh = onRefresh,
        onRetry = onRetry,
        loadingLabel = stringResource(R.string.templates_loading),
        errorFallback = stringResource(R.string.templates_load_failed),
        header = { TemplatesHeader(onAdd = onAdd) },
        empty = { EmptyStateCard(text = stringResource(R.string.templates_empty)) },
        modifier = modifier,
        itemSpacing = 12.dp,
    ) { templates ->
        items(templates, key = { it.id }) { template ->
            TemplateCard(
                template = template,
                onEdit = { onEdit(template) },
                onDisable = { onDisable(template) },
            )
        }
    }
}

@Composable
private fun TemplatesHeader(onAdd: () -> Unit) {
    PageHeader(
        title = stringResource(R.string.templates_title),
        modifier = Modifier.padding(bottom = 8.dp),
        subtitle = {
            Text(
                text = stringResource(R.string.templates_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
    ) {
        RowActionButton(
            text = stringResource(R.string.templates_add),
            onClick = onAdd,
            variant = RowActionVariant.Primary,
            icon = R.drawable.ic_plus,
        )
    }
}

// A deactivated template is frozen (the backend rejects edits with EXPENSE_TEMPLATE_INACTIVE), so it has no actions.
@Composable
private fun TemplateCard(template: TemplateItem, onEdit: () -> Unit, onDisable: () -> Unit) {
    val status = templateStatusBadge(template)
    val category = stringResource(template.category.label)
    StackedCard(
        actions = if (template.active) {
            {
                RowActionIconButton(
                    icon = R.drawable.ic_pencil,
                    contentDescription = stringResource(R.string.templates_edit),
                    onClick = onEdit,
                )
                RowActionIconButton(
                    icon = R.drawable.ic_ban,
                    contentDescription = stringResource(R.string.templates_disable),
                    onClick = onDisable,
                    variant = RowActionVariant.DangerOutline,
                )
            }
        } else {
            null
        },
    ) {
        StackedLine(label = stringResource(R.string.templates_apartment), value = templatePlace(template.apartmentName))
        StackedLine(label = stringResource(R.string.templates_room), value = templatePlace(template.roomName))
        StackedLine(label = stringResource(R.string.templates_category)) {
            StatusBadge(text = category, tone = template.category.tone)
        }
        StackedLine(label = stringResource(R.string.templates_amount), value = formatPln(template.amount))
        StackedLine(label = stringResource(R.string.templates_day), value = templateDayLabel(template.dayOfMonth).asString())
        StackedLine(label = stringResource(R.string.templates_status)) {
            StatusBadge(text = stringResource(status.label), tone = status.tone)
        }
    }
}
