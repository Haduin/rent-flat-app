package pl.chodan.mieszkania.auth

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

class FakeAuthRepository(initialSession: SessionState = SessionState.LoggedIn) : AuthRepository {

    override val session = MutableStateFlow(initialSession)

    var restoreCalls = 0
        private set

    /** Completed by a test that needs to observe the in-progress state; left null, login returns at once. */
    var loginGate: CompletableDeferred<Unit>? = null
    var loginResult: LoginOutcome = LoginOutcome.Success
    var accessTokenResult: String? = "access-token"
    var refreshAccessTokenResult: String? = "refreshed-token"
    val refreshCalls = mutableListOf<String?>()

    val loginCalls = mutableListOf<Pair<String, String>>()
    var logoutCalls = 0
        private set
    var expireSessionCalls = 0
        private set

    override suspend fun restoreSession() {
        restoreCalls++
    }

    override suspend fun login(username: String, password: String): LoginOutcome {
        loginCalls += username to password
        loginGate?.await()
        if (LoginOutcome.Success == loginResult) session.value = SessionState.LoggedIn
        return loginResult
    }

    override suspend fun accessToken(): String? = accessTokenResult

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
