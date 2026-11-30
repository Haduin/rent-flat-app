package pl.chodan.mieszkania.contracts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.network.map
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.KeyedScreenLoader
import pl.chodan.mieszkania.ui.state.UserMessage

fun interface LoadHistory {
    suspend operator fun invoke(contractId: Int): ApiResult<List<HistoryEntry>>
}

/** Every room, so the history can name rooms the contract no longer uses. */
fun interface LoadAllRooms {
    suspend operator fun invoke(): ApiResult<List<ContractRoom>>
}

/**
 * One contract's history. The entry passes its key's id through [show], because Nav3 fills no SavedStateHandle;
 * the entry-scoped ViewModel store keeps one instance per entry.
 */
@HiltViewModel
class ContractHistoryViewModel @Inject constructor(
    private val loadHistory: LoadHistory,
    private val loadAllRooms: LoadAllRooms,
    authRepository: AuthRepository,
) : ViewModel() {

    private val loader = KeyedScreenLoader(
        scope = viewModelScope,
        onSessionExpired = authRepository::expireSession,
        isEmpty = List<HistoryEvent>::isEmpty,
        fetch = ::fetch,
    )

    val state: StateFlow<LoadState<List<HistoryEvent>>> = loader.state
    val messages: Flow<UserMessage> = loader.messages

    /** The first call loads with the Loading state; a repeat for the same contract reloads silently. */
    fun show(contractId: Int) = loader.onVisible(contractId)

    fun refresh() = loader.refresh()

    fun retry() = loader.retry()

    // As on web, the rooms only label the entries: a failed rooms load shows "—" instead of failing the screen.
    private suspend fun fetch(contractId: Int): ApiResult<List<HistoryEvent>> = coroutineScope {
        val rooms = async { loadAllRooms() }
        val history = loadHistory(contractId)
        val roomList = when (val roomsResult = rooms.await()) {
            is ApiResult.Success -> roomsResult.data
            ApiResult.SessionExpired -> return@coroutineScope ApiResult.SessionExpired
            is ApiResult.Failure -> emptyList()
        }
        history.map { historyEvents(it, roomList) }
    }
}
