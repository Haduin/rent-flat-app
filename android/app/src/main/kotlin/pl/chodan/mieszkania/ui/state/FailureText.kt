package pl.chodan.mieszkania.ui.state

import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult

private const val VALIDATION_FAILED = "VALIDATION_FAILED"
private const val ROOM_IN_USE = "ROOM_IN_USE"

/**
 * The detail line shown under a failure summary. An expired session is not a [ApiResult.Failure]: callers branch on
 * it first and expire the session, which returns to login with its own banner.
 */
fun failureDetail(failure: ApiResult.Failure): UiText = when (failure) {
    is ApiResult.ServerError -> failure.message
        ?.let { UiText.Raw(withValidationDetails(failure, it)) }
        ?: UiText.Resource(R.string.common_unexpected_error)
    ApiResult.NetworkError -> UiText.Resource(R.string.network_error)
}

fun failureMessage(summary: UiText, failure: ApiResult.Failure): UserMessage = UserMessage(summary, failureDetail(failure))

fun roomDeleteFailureMessage(summary: UiText, failure: ApiResult.Failure): UserMessage =
    if (failure is ApiResult.ServerError && ROOM_IN_USE == failure.code) {
        UserMessage(UiText.Resource(R.string.room_delete_in_use))
    } else {
        failureMessage(summary, failure)
    }

internal fun isValidationFailure(error: ApiResult.ServerError): Boolean = VALIDATION_FAILED == error.code

private fun withValidationDetails(error: ApiResult.ServerError, message: String): String =
    if (isValidationFailure(error) && error.details.isNotEmpty()) {
        "$message: ${error.details.joinToString("; ")}"
    } else {
        message
    }
