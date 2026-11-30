package pl.chodan.mieszkania.ui.form

import java.time.LocalDate
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.format.toGrosze
import pl.chodan.mieszkania.ui.state.UiText

// Ported from web `schemas.ts` and the dialog schemas. Each returns the message, or null when the value passes.

private const val MAX_TEXT_LENGTH = 255
private const val MAX_DAY_OF_MONTH = 31

/** Checked on the trimmed text. A name form passes `UiText.Resource(R.string.form_name_too_long, listOf(255))`. */
fun requiredText(
    value: String,
    requiredMessage: UiText,
    maxLength: Int = MAX_TEXT_LENGTH,
    tooLongMessage: UiText = UiText.Resource(R.string.form_text_too_long, listOf(maxLength)),
): UiText? {
    val trimmed = value.trim()
    return when {
        trimmed.isEmpty() -> requiredMessage
        trimmed.length > maxLength -> tooLongMessage
        else -> null
    }
}

/** An optional text: empty passes, the trimmed text may not exceed [maxLength]. */
fun optionalMaxLength(value: String, maxLength: Int = MAX_TEXT_LENGTH): UiText? =
    if (value.trim().length > maxLength) UiText.Resource(R.string.form_text_too_long, listOf(maxLength)) else null

fun requiredDate(value: LocalDate?, requiredMessage: UiText): UiText? = if (null == value) requiredMessage else null

/** The end date of a range; a missing [start] is reported by the start field itself. */
fun dateNotBefore(value: LocalDate?, start: LocalDate?, beforeStartMessage: UiText): UiText? = when {
    null == value -> UiText.Resource(R.string.form_end_date_required)
    null != start && value.isBefore(start) -> beforeStartMessage
    else -> null
}

fun positiveAmount(value: Double?, requiredMessage: UiText = UiText.Resource(R.string.form_amount_required)): UiText? =
    when {
        null == value -> requiredMessage
        0.0 >= value -> UiText.Resource(R.string.form_amount_positive)
        else -> null
    }

fun nonNegativeAmount(value: Double?, requiredMessage: UiText): UiText? = when {
    null == value -> requiredMessage
    0.0 > value -> UiText.Resource(R.string.form_amount_non_negative)
    else -> null
}

fun dayOfMonth(
    value: Int?,
    requiredMessage: UiText = UiText.Resource(R.string.form_day_required),
    max: Int = MAX_DAY_OF_MONTH,
): UiText? = when {
    null == value -> requiredMessage
    value !in 1..max -> UiText.Resource(R.string.form_day_range, listOf(max))
    else -> null
}

/** An extra bound after the required check, so a missing amount passes; compared in grosze, so the bound itself passes. */
fun maxAmount(value: Double?, max: Double, message: UiText): UiText? =
    if (null != value && toGrosze(value) > toGrosze(max)) message else null

/** An extra bound after the required check, so a missing amount passes; compared in grosze, so the bound itself passes. */
fun minAmount(value: Double?, min: Double, message: UiText): UiText? =
    if (null != value && toGrosze(value) < toGrosze(min)) message else null

/** The field's first failing rule, with the rules listed in web order. */
fun firstFailure(vararg results: UiText?): UiText? = results.firstNotNullOfOrNull { it }
