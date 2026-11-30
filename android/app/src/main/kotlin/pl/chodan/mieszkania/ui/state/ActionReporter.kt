package pl.chodan.mieszkania.ui.state

import androidx.annotation.StringRes
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import pl.chodan.mieszkania.network.ApiResult

/**
 * The outcome of a screen's one-shot actions: a success snackbar followed by [onSuccess] (the screen's silent reload),
 * a failure snackbar, or, when the session expired, [onSessionExpired] alone.
 */
class ActionReporter(
    private val onSessionExpired: suspend () -> Unit,
    private val onSuccess: () -> Unit,
) {
    private val mutableMessages = Channel<UserMessage>(Channel.BUFFERED)
    val messages: Flow<UserMessage> = mutableMessages.receiveAsFlow()

    suspend fun succeeded(@StringRes message: Int) {
        mutableMessages.send(UserMessage(UiText.Resource(message)))
        onSuccess()
    }

    suspend fun report(result: ApiResult<*>, @StringRes success: Int, @StringRes failure: Int) =
        report(result, success) { failureMessage(UiText.Resource(failure), it) }

    suspend fun report(result: ApiResult<*>, @StringRes success: Int, failure: (ApiResult.Failure) -> UserMessage) {
        when (result) {
            is ApiResult.Success -> succeeded(success)
            ApiResult.SessionExpired -> onSessionExpired()
            is ApiResult.Failure -> mutableMessages.send(failure(result))
        }
    }
}
