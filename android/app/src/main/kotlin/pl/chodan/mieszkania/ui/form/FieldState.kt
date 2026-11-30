package pl.chodan.mieszkania.ui.form

import pl.chodan.mieszkania.ui.state.UiText

/**
 * One form field, following web `useFieldState`: its error appears once the field is touched (it lost focus after
 * having it) or a submit was attempted. Until then [error] stays null, so [visibleError] needs no extra flag.
 */
data class FieldState<T>(
    val value: T,
    val touched: Boolean = false,
    val error: UiText? = null,
    val serverError: UiText? = null,
) {
    val visibleError: UiText? get() = error ?: serverError

    /** A touched field re-validates on every edit; any edit clears the server error. */
    fun edit(newValue: T, validate: (T) -> UiText?): FieldState<T> =
        copy(value = newValue, error = if (touched) validate(newValue) else null, serverError = null)

    fun blur(validate: (T) -> UiText?): FieldState<T> = copy(touched = true, error = validate(value))

    /** Submit touches every field, so untouched errors show too. */
    fun submit(validate: (T) -> UiText?): FieldState<T> = blur(validate)

    fun withServerError(message: UiText): FieldState<T> = copy(serverError = message)
}
