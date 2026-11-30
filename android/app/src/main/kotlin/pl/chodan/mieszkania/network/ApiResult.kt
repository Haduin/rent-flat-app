package pl.chodan.mieszkania.network

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data object SessionExpired : ApiResult<Nothing>

    /** A request that reached no usable answer and is reported to the user; an expired session is not one. */
    sealed interface Failure : ApiResult<Nothing>

    data object NetworkError : Failure

    /** The backend's `ApiError`; [code] and [message] are null when the body could not be read. */
    data class ServerError(val code: String?, val message: String?, val details: List<String>) : Failure
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(data))
    ApiResult.SessionExpired -> ApiResult.SessionExpired
    is ApiResult.Failure -> this
}
