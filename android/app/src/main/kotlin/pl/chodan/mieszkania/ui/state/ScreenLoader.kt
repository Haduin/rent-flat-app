package pl.chodan.mieszkania.ui.state

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult

/**
 * The load rules every data screen shares: the first [onVisible] loads with the Loading state, every later
 * one reloads silently, keeping the content and sending the refresh-failure snackbar when it fails. Pull-to-refresh
 * shows its indicator and replaces the content with the error on failure, as web does on a failed refetch.
 */
class ScreenLoader<T>(
    private val scope: CoroutineScope,
    private val onSessionExpired: suspend () -> Unit,
    private val isEmpty: (T) -> Boolean = { false },
    private val fetch: suspend () -> ApiResult<T>,
) {
    private val mutableState = MutableStateFlow<LoadState<T>>(LoadState.Loading)
    val state: StateFlow<LoadState<T>> = mutableState.asStateFlow()

    private val mutableMessages = Channel<UserMessage>(Channel.BUFFERED)
    val messages: Flow<UserMessage> = mutableMessages.receiveAsFlow()

    private var loadJob: Job? = null
    private var hasStarted = false

    fun onVisible() {
        if (hasStarted) {
            reloadSilently()
        } else {
            hasStarted = true
            load(silent = false)
        }
    }

    fun reloadSilently() {
        if (LoadState.Loading != mutableState.value) load(silent = true)
    }

    fun refresh() {
        val current = mutableState.value
        if (LoadState.Loading == current) return
        mutableState.value = current.withRefreshing(true)
        load(silent = false)
    }

    fun retry() {
        mutableState.value = LoadState.Loading
        load(silent = false)
    }

    private fun load(silent: Boolean) {
        loadJob?.cancel()
        loadJob = scope.launch {
            val result = fetch()
            val current = mutableState.value
            when (result) {
                is ApiResult.Success -> mutableState.value = contentState(result.data)
                ApiResult.SessionExpired -> onSessionExpired()
                is ApiResult.Failure if silent && current !is LoadState.Error -> {
                    // A silent reload cancels a running pull-to-refresh, so its indicator stops here too.
                    mutableState.value = current.withRefreshing(false)
                    mutableMessages.send(failureMessage(UiText.Resource(R.string.common_refresh_failed), result))
                }
                is ApiResult.Failure -> mutableState.value = LoadState.Error(errorKind(result))
            }
        }
    }

    private fun LoadState<T>.withRefreshing(isRefreshing: Boolean): LoadState<T> = when (this) {
        LoadState.Loading -> this
        is LoadState.Content -> copy(isRefreshing = isRefreshing)
        is LoadState.Empty -> copy(isRefreshing = isRefreshing)
        is LoadState.Error -> copy(isRefreshing = isRefreshing)
    }

    private fun contentState(data: T): LoadState<T> = if (isEmpty(data)) LoadState.Empty() else LoadState.Content(data)

    private fun errorKind(failure: ApiResult.Failure): LoadErrorKind = when (failure) {
        is ApiResult.ServerError -> failure.message?.let(LoadErrorKind::Message) ?: LoadErrorKind.Fallback
        ApiResult.NetworkError -> LoadErrorKind.Network
    }
}

/**
 * A [ScreenLoader] for a screen shown for one [key] at a time, such as a month: the first key and every new one load
 * with the Loading state, cancelling the load of the previous key; the same key again reloads silently.
 */
class KeyedScreenLoader<K : Any, T>(
    scope: CoroutineScope,
    onSessionExpired: suspend () -> Unit,
    isEmpty: (T) -> Boolean = { false },
    fetch: suspend (K) -> ApiResult<T>,
) {
    /** The key last passed to [onVisible]; null until the screen was first shown. */
    var key: K? = null
        private set

    private val loader = ScreenLoader(scope, onSessionExpired, isEmpty) { fetch(checkNotNull(key)) }
    val state: StateFlow<LoadState<T>> = loader.state
    val messages: Flow<UserMessage> = loader.messages

    fun onVisible(key: K) {
        val previous = this.key
        this.key = key
        if (null != previous && previous != key) loader.retry() else loader.onVisible()
    }

    // Before the first key there is nothing to load, so these do nothing.
    fun reloadSilently() {
        if (null != key) loader.reloadSilently()
    }

    fun refresh() {
        if (null != key) loader.refresh()
    }

    fun retry() {
        if (null != key) loader.retry()
    }
}
