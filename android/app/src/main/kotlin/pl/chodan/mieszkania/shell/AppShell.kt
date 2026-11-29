package pl.chodan.mieszkania.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.ConfirmDialog
import pl.chodan.mieszkania.ui.state.LocalSnackbarHost
import pl.chodan.mieszkania.ui.theme.CONTENT_MAX_WIDTH
import pl.chodan.mieszkania.ui.theme.LocalExtraColors

@Composable
fun AppShell(viewModel: ShellViewModel) {
    val tabs by viewModel.tabs.collectAsStateWithLifecycle()
    val month by viewModel.month.collectAsStateWithLifecycle()
    val askNotificationPermission by viewModel.askNotificationPermission.collectAsStateWithLifecycle()
    val isLoggingOut by viewModel.isLoggingOut.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var isMoreSheetVisible by rememberSaveable { mutableStateOf(false) }
    var isLogoutConfirmVisible by rememberSaveable { mutableStateOf(false) }
    val entryProvider = remember(viewModel) { shellEntryProvider(viewModel) }

    // All tabs are decorated on every composition so hidden tabs keep their saved state and ViewModels. Each tab gets
    // its own decorators inside key(tab): their stores are keyed by the composite key, so without it the same key on
    // two stacks (ApartmentDetail(1) on Dashboard and on Więcej) would share one ViewModel and saved state.
    val tabEntries = Tab.entries.associateWith { tab ->
        key(tab) {
            rememberDecoratedNavEntries(
                backStack = tabs.stack(tab),
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider,
            )
        }
    }

    // NavDisplay handles back only while the visible stack has a previous entry; on another tab's root this one goes
    // to the Dashboard, and on the Dashboard root nothing is enabled, so the system exits the app.
    BackHandler(enabled = 1 == tabs.visibleStack.size && Tab.Dashboard != tabs.selectedTab) {
        viewModel.selectTab(Tab.Dashboard)
    }

    NotificationPermissionEffect(
        shouldAsk = askNotificationPermission,
        onAsked = viewModel::markNotificationPermissionAsked,
    )

    CompositionLocalProvider(LocalSnackbarHost provides snackbarHostState) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0),
            topBar = {
                ShellTopBar(
                    visibleKey = tabs.visibleKey,
                    isPushed = 1 < tabs.visibleStack.size,
                    month = month,
                    onBack = viewModel::pop,
                    onPreviousMonth = viewModel::previousMonth,
                    onNextMonth = viewModel::nextMonth,
                    onPickMonth = viewModel::setMonth,
                )
            },
            bottomBar = {
                BottomBar(
                    selectedTab = tabs.selectedTab,
                    onSelectTab = viewModel::selectTab,
                    onOpenMore = { isMoreSheetVisible = true },
                )
            },
            snackbarHost = { ShellSnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding),
            ) {
                NavDisplay(
                    entries = tabEntries.getValue(tabs.selectedTab),
                    onBack = viewModel::pop,
                    modifier = Modifier
                        .widthIn(max = CONTENT_MAX_WIDTH)
                        .fillMaxSize(),
                )
            }
        }
    }

    if (isMoreSheetVisible) {
        MoreSheet(
            activeSection = if (Tab.More == tabs.selectedTab) tabs.stack(Tab.More).first() else null,
            onOpenSection = viewModel::openMoreSection,
            onLogout = { isLogoutConfirmVisible = true },
            onDismiss = { isMoreSheetVisible = false },
        )
    }

    if (isLogoutConfirmVisible) {
        ConfirmDialog(
            title = stringResource(R.string.logout_dialog_title),
            text = stringResource(R.string.logout_dialog_text),
            confirmLabel = stringResource(R.string.logout_dialog_confirm),
            dismissLabel = stringResource(R.string.logout_dialog_dismiss),
            onConfirm = viewModel::logout,
            onDismiss = { isLogoutConfirmVisible = false },
            inProgress = isLoggingOut,
        )
    }
}

@Composable
private fun ShellSnackbarHost(state: SnackbarHostState) {
    SnackbarHost(state) { data ->
        Snackbar(
            snackbarData = data,
            shape = MaterialTheme.shapes.small,
            containerColor = LocalExtraColors.current.ink,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
