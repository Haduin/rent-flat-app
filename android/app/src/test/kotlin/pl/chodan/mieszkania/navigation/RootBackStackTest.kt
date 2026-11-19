package pl.chodan.mieszkania.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.auth.SessionState

class RootBackStackTest {

    @Test
    fun `unknown session has no back stack so startup is shown`() {
        assertNull(rootBackStack(SessionState.Unknown))
    }

    @Test
    fun `logged in session roots at apartments`() {
        assertEquals(listOf(Apartments), rootBackStack(SessionState.LoggedIn))
    }

    @Test
    fun `logged out session roots at login whether or not it expired`() {
        assertEquals(listOf(Login), rootBackStack(SessionState.LoggedOut(expired = false)))
        assertEquals(listOf(Login), rootBackStack(SessionState.LoggedOut(expired = true)))
    }
}
