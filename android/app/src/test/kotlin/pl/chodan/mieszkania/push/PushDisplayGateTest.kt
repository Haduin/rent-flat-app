package pl.chodan.mieszkania.push

import java.io.IOException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.chodan.mieszkania.auth.AuthRepository
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.auth.SessionState

class PushDisplayGateTest {

    private val authRepository = FakeAuthRepository(SessionState.Unknown)

    private fun TestScope.gate(repository: AuthRepository = authRepository) =
        PushDisplayGate(repository, backgroundScope)

    @Test
    fun `a restored live session may see the push`() = runTest {
        assertTrue(gate().mayShow())
    }

    @Test
    fun `a logged out device may not see the push`() = runTest {
        authRepository.storedSession = SessionState.LoggedOut(expired = false)

        assertFalse(gate().mayShow())
    }

    @Test
    fun `a session without an access token may not see the push`() = runTest {
        authRepository.accessTokenResult = null

        assertFalse(gate().mayShow())
    }

    @Test
    fun `a logged in session that cannot be checked offline may see the push`() = runTest {
        authRepository.accessTokenFailure = IOException("offline")

        assertTrue(gate().mayShow())
    }

    @Test
    fun `a check that does not finish is given up after the timeout`() = runTest {
        val hanging = object : AuthRepository by authRepository {
            override suspend fun accessToken(): String? = awaitCancellation()
        }

        assertTrue(gate(hanging).mayShow())
        assertEquals(5_000, currentTime)
    }
}
