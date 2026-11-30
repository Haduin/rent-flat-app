package pl.chodan.mieszkania.auth

import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAuthRepository(initialSession: SessionState = SessionState.LoggedIn) : AuthRepository {

    override val session = MutableStateFlow(initialSession)

    var restoreCalls = 0
        private set
    /** What [restoreSession] reads from the store while the session is still unknown. */
    var storedSession: SessionState = SessionState.LoggedIn

    /** Completed by a test that needs to observe the in-progress state; left null, login returns at once. */
    var loginGate: CompletableDeferred<Unit>? = null
    var loginResult: LoginOutcome = LoginOutcome.Success
    var accessTokenResult: String? = "access-token"
    /** Set by a test to make [accessToken] fail as an offline token refresh does. */
    var accessTokenFailure: IOException? = null
    var refreshAccessTokenResult: String? = "refreshed-token"
    val refreshCalls = mutableListOf<String?>()

    val loginCalls = mutableListOf<Pair<String, String>>()
    var logoutCalls = 0
        private set
    var expireSessionCalls = 0
        private set

    override suspend fun restoreSession() {
        restoreCalls++
        if (SessionState.Unknown == session.value) session.value = storedSession
    }

    override suspend fun login(username: String, password: String): LoginOutcome {
        loginCalls += username to password
        loginGate?.await()
        if (LoginOutcome.Success == loginResult) session.value = SessionState.LoggedIn
        return loginResult
    }

    override suspend fun accessToken(): String? {
        accessTokenFailure?.let { throw it }
        return accessTokenResult
    }

    override suspend fun refreshAccessToken(rejectedAccessToken: String?): String? {
        refreshCalls += rejectedAccessToken
        return refreshAccessTokenResult
    }

    override suspend fun logout() {
        logoutCalls++
        session.value = SessionState.LoggedOut(expired = false)
    }

    override suspend fun expireSession() {
        expireSessionCalls++
        if (session.value !is SessionState.LoggedOut) session.value = SessionState.LoggedOut(expired = true)
    }
}
