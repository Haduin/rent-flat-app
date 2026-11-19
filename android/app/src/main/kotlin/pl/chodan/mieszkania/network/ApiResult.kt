package pl.chodan.mieszkania.network

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data object SessionExpired : ApiResult<Nothing>
    data object NetworkError : ApiResult<Nothing>

    /** [message] is the backend's user-facing `ApiError.message`, or null when the body could not be read. */
    data class ServerError(val message: String?) : ApiResult<Nothing>
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(data))
    is ApiResult.ServerError -> this
    ApiResult.SessionExpired -> ApiResult.SessionExpired
    ApiResult.NetworkError -> ApiResult.NetworkError
}
