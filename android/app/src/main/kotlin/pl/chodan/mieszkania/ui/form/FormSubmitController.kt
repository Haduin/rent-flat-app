package pl.chodan.mieszkania.ui.form

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.state.ServerFormErrors
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.failureMessage
import pl.chodan.mieszkania.ui.state.mapServerErrors

/** A form state [FormSubmitController] can submit: [F] is the state type itself, [R] what a valid submit sends. */
interface SubmittableForm<F : SubmittableForm<F, R>, R> {
    val inProgress: Boolean

    /** Every field touched and validated, so all errors show. */
    fun submit(): F

    /** The request for the current values, or null while any field is invalid. */
    fun toRequest(): R?

    /** The form while its request runs: in progress, without the previous banner. */
    fun sending(): F

    /** The form after a failed request: no longer in progress, with the field errors and the banner. */
    fun failed(result: ApiResult.Failure): F
}

/**
 * The open form of a screen. The ViewModel sends the request between [startSubmit] and [finish]; this keeps the
 * in-progress guard, closes the form on success and expires the session when the backend says so.
 */
class FormSubmitController<F : SubmittableForm<F, R>, R>(private val onSessionExpired: suspend () -> Unit) {
    private val mutableState = MutableStateFlow<F?>(null)
    val state: StateFlow<F?> = mutableState.asStateFlow()

    fun open(form: F) {
        mutableState.value = form
    }

    fun dismiss() {
        if (true != mutableState.value?.inProgress) mutableState.value = null
    }

    /** Changes the open form; does nothing once it is closed. */
    fun update(change: (F) -> F) {
        mutableState.value = mutableState.value?.let(change)
    }

    /** The request to send, or null when the form is invalid or a submit is already running. */
    fun startSubmit(): R? {
        val form = mutableState.value ?: return null
        if (form.inProgress) return null
        val submitted = form.submit()
        val request = submitted.toRequest()
        mutableState.value = if (null == request) submitted else submitted.sending()
        return request
    }

    /** Closes the form and returns true on success; on failure keeps it open with the field errors and the banner. */
    suspend fun finish(result: ApiResult<*>): Boolean {
        val form = mutableState.value ?: return false
        return when (result) {
            is ApiResult.Success -> {
                mutableState.value = null
                true
            }
            ApiResult.SessionExpired -> {
                mutableState.value = null
                onSessionExpired()
                false
            }
            is ApiResult.Failure -> {
                mutableState.value = form.failed(result)
                false
            }
        }
    }
}

/** A failed submit split into field errors (VALIDATION_FAILED only) and the banner, which is always shown. */
fun <FieldId : Enum<FieldId>> submitFailure(
    summary: UiText,
    failure: ApiResult.Failure,
    serverFields: Map<String, FieldId>,
): ServerFormErrors<FieldId> = when (failure) {
    is ApiResult.ServerError -> mapServerErrors(summary, failure, serverFields)
    ApiResult.NetworkError -> ServerFormErrors(emptyMap(), failureMessage(summary, failure))
}
