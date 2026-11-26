package pl.chodan.mieszkania.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.login.LoginScreen
import pl.chodan.mieszkania.shell.AppShell

@Composable
fun AppNavigation(authRepository: AuthRepository) {
    LaunchedEffect(authRepository) { authRepository.restoreSession() }
    val session by authRepository.session.collectAsStateWithLifecycle()
    val backStack = rootBackStack(session)
    val rootModifier = Modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)

    if (null == backStack) {
        StartupScreen(modifier = rootModifier)
        return
    }

    NavDisplay(
        backStack = backStack,
        modifier = rootModifier,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Login> { LoginScreen(hiltViewModel()) }
            entry<Shell> { AppShell(hiltViewModel()) }
        },
    )
}
