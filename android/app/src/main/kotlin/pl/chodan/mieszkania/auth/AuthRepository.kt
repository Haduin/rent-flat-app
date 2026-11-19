package pl.chodan.mieszkania.auth

import kotlinx.coroutines.flow.StateFlow

sealed interface SessionState {
    data object Unknown : SessionState
    data object LoggedIn : SessionState
    data class LoggedOut(val expired: Boolean) : SessionState
}

enum class LoginOutcome { Success, InvalidCredentials, NetworkError, Failed }

/** Keeps the token protocol out of the app, so the login flow can change without touching callers. */
interface AuthRepository {
    val session: StateFlow<SessionState>

    suspend fun login(username: String, password: String): LoginOutcome

    suspend fun accessToken(): String?

    /**
     * Called after the server rejected [rejectedAccessToken] (the token the failed request carried). Refreshes only while
     * it is still the current token; when another call already replaced it, the current token is returned as is.
     */
    suspend fun refreshAccessToken(rejectedAccessToken: String?): String?

    /** Always clears the local session; the server-side logout is best effort. */
    suspend fun logout()

    /** Clears the store and sets `LoggedOut(expired = true)`; a no-op when the session is already `LoggedOut`. */
    suspend fun expireSession()
}
