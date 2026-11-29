package pl.chodan.mieszkania.push

import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull
import pl.chodan.mieszkania.ApplicationScope
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.auth.SessionState

private val SESSION_CHECK_TIMEOUT = 5.seconds

/** Decides whether a push naming a tenant may be shown: only on a device whose session is still live. */
class PushDisplayGate @Inject constructor(
    private val authRepository: AuthRepository,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) {

    /** Answers within [SESSION_CHECK_TIMEOUT]; a check that cannot finish (offline) trusts a logged-in session. */
    suspend fun mayShow(): Boolean {
        // Only the waiting is bounded: cancelling a token refresh half way could lose the newly issued tokens.
        val check = applicationScope.async { hasLiveSession() }
        return withTimeoutOrNull(SESSION_CHECK_TIMEOUT) { check.await() } ?: isLoggedIn()
    }

    /** Asking for a token refreshes a stale one, which ends an expired session. */
    private suspend fun hasLiveSession(): Boolean {
        authRepository.restoreSession()
        if (!isLoggedIn()) return false
        return try {
            null != authRepository.accessToken()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            isLoggedIn()
        }
    }

    private fun isLoggedIn(): Boolean = SessionState.LoggedIn == authRepository.session.value
}
