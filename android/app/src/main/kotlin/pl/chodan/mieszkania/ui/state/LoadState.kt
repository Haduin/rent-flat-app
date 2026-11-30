package pl.chodan.mieszkania.ui.state

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Content<T>(val data: T, val isRefreshing: Boolean = false) : LoadState<T>
    data class Empty(val isRefreshing: Boolean = false) : LoadState<Nothing>
    data class Error(val kind: LoadErrorKind, val isRefreshing: Boolean = false) : LoadState<Nothing>
}

sealed interface LoadErrorKind {
    data class Message(val text: String) : LoadErrorKind
    data object Network : LoadErrorKind
    data object Fallback : LoadErrorKind
}
