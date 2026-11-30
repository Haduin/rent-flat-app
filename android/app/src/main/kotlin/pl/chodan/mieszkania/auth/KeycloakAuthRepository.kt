package pl.chodan.mieszkania.auth

import android.util.Log
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import pl.chodan.mieszkania.ApplicationScope

@Singleton
class KeycloakAuthRepository @Inject constructor(
    private val tokenClient: KeycloakTokenClient,
    private val store: TokenStore,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) : AuthRepository {

    private val mutex = Mutex()
    private var tokens: AuthTokens? = null

    private val mutableSession = MutableStateFlow<SessionState>(SessionState.Unknown)
    override val session: StateFlow<SessionState> = mutableSession.asStateFlow()

    override suspend fun restoreSession() = mutex.withLock { ensureLoaded() }

    override suspend fun login(username: String, password: String): LoginOutcome {
        val result = try {
            tokenClient.passwordGrant(username, password)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Log.w(TAG, "Login request failed", e)
            return LoginOutcome.NetworkError
        } catch (e: Exception) {
            Log.w(TAG, "Login response is unusable: ${e::class.simpleName}")
            return LoginOutcome.Failed
        }
        return when (result) {
            is TokenResult.Success -> {
                // Non-cancellable, so tokens the server has already issued are never dropped.
                withContext(NonCancellable) { mutex.withLock { saveSession(result.tokens) } }
                LoginOutcome.Success
            }
            is TokenResult.Rejected -> if (isInvalidGrant(result.status, result.error)) {
                LoginOutcome.InvalidCredentials
            } else {
                Log.w(TAG, "Login rejected: status=${result.status} error=${result.error}")
                LoginOutcome.Failed
            }
        }
    }

    override suspend fun accessToken(): String? = mutex.withLock {
        ensureLoaded()
        val current = tokens ?: return@withLock null
        if (nowEpochSeconds() < current.expiresAtEpochSeconds - REFRESH_MARGIN_SECONDS) {
            current.accessToken
        } else {
            refresh(current)
        }
    }

    override suspend fun refreshAccessToken(rejectedAccessToken: String?): String? = mutex.withLock {
        ensureLoaded()
        val current = tokens ?: return@withLock null
        if (rejectedAccessToken == current.accessToken) refresh(current) else current.accessToken
    }

    // Non-cancellable, so a screen closed mid-logout cannot leave the session half ended or skip the server logout.
    override suspend fun logout() = withContext(NonCancellable) {
        val refreshToken = mutex.withLock {
            ensureLoaded()
            val refreshToken = tokens?.refreshToken
            endSession(expired = false)
            refreshToken
        } ?: return@withContext
        revokeOnServer(refreshToken)
    }

    // The backend can reject a session Keycloak still holds, so the offline token is revoked here too.
    override suspend fun expireSession() = withContext(NonCancellable) {
        val refreshToken = mutex.withLock {
            ensureLoaded()
            if (mutableSession.value is SessionState.LoggedOut) return@withLock null
            val refreshToken = tokens?.refreshToken
            endSession(expired = true)
            refreshToken
        } ?: return@withContext
        revokeOnServer(refreshToken)
    }

    /** Best effort. The application scope lets it finish after the screen that ended the session is gone. */
    private fun revokeOnServer(refreshToken: String) {
        applicationScope.launch {
            try {
                val status = tokenClient.logout(refreshToken)
                if (400 <= status) Log.w(TAG, "Server-side logout rejected: status=$status")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Server-side logout failed", e)
            }
        }
    }

    private suspend fun ensureLoaded() {
        if (SessionState.Unknown != mutableSession.value) return
        val stored = store.read()
        tokens = stored
        mutableSession.value = if (null == stored) SessionState.LoggedOut(expired = false) else SessionState.LoggedIn
    }

    /** IO failures propagate as [IOException], which the API boundary reports as a network error. */
    private suspend fun refresh(current: AuthTokens): String? {
        val refreshToken = current.refreshToken ?: return sessionEnded("No refresh token")
        return when (val result = tokenClient.refreshGrant(refreshToken)) {
            is TokenResult.Success -> {
                saveSession(result.tokens)
                result.tokens.accessToken
            }
            is TokenResult.Rejected -> if (isTransientRefreshFailure(result.status)) {
                throw IOException("Token refresh failed: status=${result.status}")
            } else {
                sessionEnded("Refresh rejected: status=${result.status} error=${result.error}")
            }
        }
    }

    private suspend fun sessionEnded(reason: String): String? {
        Log.i(TAG, "$reason, ending the session")
        endSession(expired = true)
        return null
    }

    // Both run non-cancellable so the tokens in memory, the store and the session state never disagree.
    private suspend fun saveSession(newTokens: AuthTokens) = withContext(NonCancellable) {
        tokens = newTokens
        store.write(newTokens)
        mutableSession.value = SessionState.LoggedIn
    }

    private suspend fun endSession(expired: Boolean) = withContext(NonCancellable) {
        tokens = null
        mutableSession.value = SessionState.LoggedOut(expired)
        store.clear()
    }

    private fun nowEpochSeconds(): Long = System.currentTimeMillis() / 1000

    private companion object {
        const val TAG = "KeycloakAuthRepository"
        const val REFRESH_MARGIN_SECONDS = 30
    }
}
