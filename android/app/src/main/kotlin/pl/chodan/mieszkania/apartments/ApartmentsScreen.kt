package pl.chodan.mieszkania.apartments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.PolishForms
import pl.chodan.mieszkania.ui.components.QueryErrorCard
import pl.chodan.mieszkania.ui.forCount

private const val SKELETON_CARDS = 2

private val APARTMENT_FORMS = PolishForms(R.string.apartments_count_one, R.string.apartments_count_few, R.string.apartments_count_many)
internal val ROOM_FORMS = PolishForms(R.string.rooms_count_one, R.string.rooms_count_few, R.string.rooms_count_many)

@Composable
fun ApartmentsScreen(viewModel: ApartmentsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var isLogoutDialogVisible by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ApartmentsTopBar(onLogout = { isLogoutDialogVisible = true })
        ApartmentsBody(
            state = state,
            onRetry = viewModel::retry,
            onRefresh = viewModel::refresh,
            modifier = Modifier.weight(1f),
        )
    }

    if (isLogoutDialogVisible) {
        LogoutConfirmDialog(
            onDismiss = { isLogoutDialogVisible = false },
            onConfirm = {
                isLogoutDialogVisible = false
                viewModel.logout()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ApartmentsBody(
    state: ApartmentsUiState,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (ApartmentsUiState.Loading == state) {
        ApartmentsList(modifier = modifier) { loadingItems() }
        return
    }
    val isRefreshing = when (state) {
        is ApartmentsUiState.Content -> state.isRefreshing
        is ApartmentsUiState.Empty -> state.isRefreshing
        is ApartmentsUiState.Error -> state.isRefreshing
        ApartmentsUiState.Loading -> false
    }
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                color = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        ApartmentsList {
            when (state) {
                is ApartmentsUiState.Content -> contentItems(state)
                is ApartmentsUiState.Empty -> emptyItems()
                is ApartmentsUiState.Error -> errorItems(state.kind, onRetry)
                ApartmentsUiState.Loading -> Unit
            }
        }
    }
}

// Pull-to-refresh needs a scrollable child even when the content is short, so every state is a LazyColumn.
@Composable
private fun ApartmentsList(modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    val bottomInset = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom).asPaddingValues().calculateBottomPadding()
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(start = 14.dp, top = 18.dp, end = 14.dp, bottom = 18.dp + bottomInset),
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        content = content,
    )
}

private fun LazyListScope.contentItems(state: ApartmentsUiState.Content) {
    item { PageHeader { CountsLine(apartmentCount = state.apartmentCount, roomCount = state.roomCount) } }
    items(state.items, key = { it.id }) { ApartmentCard(apartment = it) }
}

private fun LazyListScope.emptyItems() {
    item { PageHeader { CountsLine(apartmentCount = 0, roomCount = null) } }
    item {
        FlatCard {
            Text(
                text = stringResource(R.string.apartments_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun LazyListScope.errorItems(kind: ApartmentsErrorKind, onRetry: () -> Unit) {
    item { PageHeader() }
    item {
        QueryErrorCard(
            message = when (kind) {
                ApartmentsErrorKind.Network -> stringResource(R.string.network_error)
                is ApartmentsErrorKind.Message -> kind.text
                ApartmentsErrorKind.Fallback -> stringResource(R.string.apartments_load_failed)
            },
            hint = if (ApartmentsErrorKind.Network == kind) stringResource(R.string.network_error_hint) else null,
            onRetry = onRetry,
        )
    }
}

private fun LazyListScope.loadingItems() {
    item { PageHeader { SkeletonBlock(width = 150.dp, height = 14.dp, modifier = Modifier.padding(top = 9.dp)) } }
    item { SkeletonCards() }
}

// The 6dp below the header plus the list's 12dp spacing give the mockup's 18dp gap.
@Composable
private fun PageHeader(subtitle: @Composable () -> Unit = {}) {
    Column(modifier = Modifier.padding(bottom = 6.dp)) {
        Text(
            text = stringResource(R.string.apartments_title),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        subtitle()
    }
}

@Composable
private fun CountsLine(apartmentCount: Int, roomCount: Int?) {
    Text(
        text = countsText(apartmentCount, roomCount),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun countsText(apartmentCount: Int, roomCount: Int?): AnnotatedString {
    val numberStyle = SpanStyle(
        fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground,
    )
    val apartmentsNoun = stringResource(APARTMENT_FORMS.forCount(apartmentCount))
    val roomsNoun = roomCount?.let { stringResource(ROOM_FORMS.forCount(it)) }
    return buildAnnotatedString {
        withStyle(numberStyle) { append(apartmentCount.toString()) }
        append(" $apartmentsNoun")
        if (null != roomCount) {
            append(" · ")
            withStyle(numberStyle) { append(roomCount.toString()) }
            append(" $roomsNoun")
        }
    }
}

@Composable
private fun SkeletonCards() {
    val label = stringResource(R.string.apartments_loading)
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = label
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        repeat(SKELETON_CARDS) {
            FlatCard {
                Column {
                    Row {
                        SkeletonBlock(height = 16.dp, modifier = Modifier.fillMaxWidth(0.46f))
                        Spacer(Modifier.weight(1f))
                        SkeletonBlock(width = 52.dp, height = 16.dp)
                    }
                    SkeletonBlock(width = 58.dp, height = 10.dp, modifier = Modifier.padding(top = 16.dp, bottom = 10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        repeat(3) {
                            SkeletonBlock(height = 44.dp, shape = MaterialTheme.shapes.small, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonBlock(
    height: Dp,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    shape: Shape = RoundedCornerShape(6.dp),
) {
    Box(
        modifier = modifier
            .then(if (null == width) Modifier else Modifier.width(width))
            .height(height)
            .background(MaterialTheme.colorScheme.surfaceContainerLow, shape),
    )
}
