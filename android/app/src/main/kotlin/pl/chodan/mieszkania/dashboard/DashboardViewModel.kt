package pl.chodan.mieszkania.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.ScreenLoader
import pl.chodan.mieszkania.ui.state.UserMessage

fun interface LoadStatistics {
    suspend operator fun invoke(): ApiResult<DashboardItem>
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    loadStatistics: LoadStatistics,
    authRepository: AuthRepository,
) : ViewModel() {

    private val loader = ScreenLoader(
        scope = viewModelScope,
        onSessionExpired = authRepository::expireSession,
        fetch = { loadStatistics() },
    )

    val state: StateFlow<LoadState<DashboardItem>> = loader.state
    val messages: Flow<UserMessage> = loader.messages

    fun onVisible() = loader.onVisible()

    fun refresh() = loader.refresh()

    fun retry() = loader.retry()
}
