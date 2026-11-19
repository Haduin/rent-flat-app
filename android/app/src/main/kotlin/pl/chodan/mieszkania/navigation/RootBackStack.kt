package pl.chodan.mieszkania.navigation

import androidx.navigation3.runtime.NavKey
import pl.chodan.mieszkania.auth.SessionState

/** `null` while the session is still being read: Startup is shown outside `NavDisplay`. */
fun rootBackStack(session: SessionState): List<NavKey>? = when (session) {
    SessionState.Unknown -> null
    SessionState.LoggedIn -> listOf(Apartments)
    is SessionState.LoggedOut -> listOf(Login)
}
