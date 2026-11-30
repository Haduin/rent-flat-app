package pl.chodan.mieszkania.ui.state

import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult

private const val FIELD_SEPARATOR = ": "

/** [FieldId] is the form's own field enum; its `serverFields` map translates DTO property names to it. */
data class ServerFormErrors<FieldId : Enum<FieldId>>(
    val fieldErrors: Map<FieldId, UiText>,
    val banner: UserMessage,
)

/**
 * Splits a failed submit into errors under form fields and the banner, which is always shown.
 * Only `VALIDATION_FAILED` details shaped "field: text" with a mapped field go under a field; the banner
 * repeats the message with the details that did not map.
 */
fun <FieldId : Enum<FieldId>> mapServerErrors(
    summary: UiText,
    error: ApiResult.ServerError,
    serverFields: Map<String, FieldId>,
): ServerFormErrors<FieldId> {
    if (!isValidationFailure(error)) {
        return ServerFormErrors(emptyMap(), UserMessage(summary, failureDetail(error)))
    }
    val fieldErrors = mutableMapOf<FieldId, UiText>()
    val unmapped = mutableListOf<String>()
    error.details.forEach { detail ->
        val field = serverFields[detail.substringBefore(FIELD_SEPARATOR, missingDelimiterValue = "")]
        if (null == field) {
            unmapped += detail
        } else {
            fieldErrors.getOrPut(field) { UiText.Raw(detail.substringAfter(FIELD_SEPARATOR)) }
        }
    }
    return ServerFormErrors(fieldErrors, UserMessage(summary, validationBannerDetail(error.message, unmapped)))
}

private fun validationBannerDetail(message: String?, unmapped: List<String>): UiText {
    val details = unmapped.joinToString("; ")
    return when {
        null == message && unmapped.isEmpty() -> UiText.Resource(R.string.common_invalid_data)
        null == message -> UiText.Resource(R.string.common_invalid_data_with_details, listOf(details))
        unmapped.isEmpty() -> UiText.Raw(message)
        else -> UiText.Raw("$message$FIELD_SEPARATOR$details")
    }
}
