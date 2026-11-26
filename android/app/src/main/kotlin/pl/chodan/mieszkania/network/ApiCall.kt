package pl.chodan.mieszkania.network

import android.util.Log
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import pl.chodan.mieszkania.api.infrastructure.HttpResponse
import java.io.IOException

private const val TAG = "ApiCall"

class NoSessionException : Exception("No session to authorize the request")

/** The single boundary that turns responses and exceptions into [ApiResult]; only cancellation escapes it. */
suspend fun <T : Any> apiCall(block: suspend () -> HttpResponse<T>): ApiResult<T> =
    try {
        val response = block()
        if (response.success) {
            ApiResult.Success(response.body())
        } else {
            failureResult(response.status, response.response.bodyAsText())
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: NoSessionException) {
        ApiResult.SessionExpired
    } catch (e: IOException) {
        Log.w(TAG, "Network failure", e)
        ApiResult.NetworkError
    } catch (e: Exception) {
        Log.w(TAG, "Unexpected API failure", e)
        ApiResult.ServerError(code = null, message = null, details = emptyList())
    }

fun failureResult(status: Int, bodyText: String?): ApiResult<Nothing> {
    if (HttpStatusCode.Unauthorized.value == status) {
        return ApiResult.SessionExpired
    }
    val error = bodyText
        ?.takeIf { it.isNotBlank() }
        ?.let { runCatching { apiJson.decodeFromString<ApiError>(it) }.getOrNull() }
    Log.w(TAG, "API error: status=$status code=${error?.code}")
    return ApiResult.ServerError(code = error?.code, message = error?.message, details = error?.details.orEmpty())
}
