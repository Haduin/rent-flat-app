package pl.chodan.mieszkania.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.state.LoadErrorKind
import pl.chodan.mieszkania.ui.state.LoadState

private const val SKELETON_CARDS = 2

/**
 * The scaffold of every data screen: a pull-to-refresh list with the [header] on top, then the skeleton while
 * loading, the [empty] card, the error card with retry, or the [content] items. [errorFallback] is the screen's own
 * error copy for a failure without a backend message.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> RefreshableList(
    state: LoadState<T>,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    loadingLabel: String,
    errorFallback: String,
    header: @Composable () -> Unit,
    empty: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    itemSpacing: Dp = 20.dp,
    content: LazyListScope.(T) -> Unit,
) {
    val isRefreshing = when (state) {
        LoadState.Loading -> {
            ListColumn(itemSpacing = itemSpacing, modifier = modifier) {
                item { header() }
                item { ListSkeleton(label = loadingLabel) }
            }
            return
        }
        is LoadState.Content -> state.isRefreshing
        is LoadState.Empty -> state.isRefreshing
        is LoadState.Error -> state.isRefreshing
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
        ListColumn(itemSpacing = itemSpacing) {
            item { header() }
            when (state) {
                is LoadState.Content -> content(state.data)
                is LoadState.Empty -> item { empty() }
                is LoadState.Error -> item { ErrorCard(kind = state.kind, fallback = errorFallback, onRetry = onRetry) }
                LoadState.Loading -> Unit
            }
        }
    }
}

/** The plain empty-state card: secondary text in a flat card. */
@Composable
fun EmptyStateCard(text: String, modifier: Modifier = Modifier) {
    FlatCard(modifier = modifier) {
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A grey placeholder bar of a loading skeleton. */
@Composable
fun SkeletonBlock(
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

// Pull-to-refresh needs a scrollable child even when the content is short, so every state is a LazyColumn.
// The shell's bottom bar already clears the navigation bar, so only the horizontal insets are applied here.
@Composable
private fun ListColumn(itemSpacing: Dp, modifier: Modifier = Modifier, content: LazyListScope.() -> Unit) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
        contentPadding = PaddingValues(start = 14.dp, top = 18.dp, end = 14.dp, bottom = 18.dp),
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        content = content,
    )
}

@Composable
private fun ErrorCard(kind: LoadErrorKind, fallback: String, onRetry: () -> Unit) {
    QueryErrorCard(
        message = when (kind) {
            LoadErrorKind.Network -> stringResource(R.string.network_error)
            is LoadErrorKind.Message -> kind.text
            LoadErrorKind.Fallback -> fallback
        },
        hint = if (LoadErrorKind.Network == kind) stringResource(R.string.network_error_hint) else null,
        onRetry = onRetry,
    )
}

@Composable
private fun ListSkeleton(label: String) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = label
            liveRegion = LiveRegionMode.Polite
        },
    ) {
        repeat(SKELETON_CARDS) {
            FlatCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row {
                        SkeletonBlock(height = 16.dp, modifier = Modifier.fillMaxWidth(0.46f))
                        Spacer(Modifier.weight(1f))
                        SkeletonBlock(width = 52.dp, height = 16.dp)
                    }
                    SkeletonBlock(height = 12.dp, modifier = Modifier.fillMaxWidth(0.8f))
                    SkeletonBlock(height = 12.dp, modifier = Modifier.fillMaxWidth(0.6f))
                }
            }
        }
    }
}
