package pl.chodan.mieszkania.auth

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class KeycloakAuthRepositoryTest {

    private class FakeTokenStore(var stored: AuthTokens?) : TokenStore {
        var reads = 0

        override suspend fun read(): AuthTokens? {
            reads++
            return stored
        }

        override suspend fun write(tokens: AuthTokens) {
            stored = tokens
        }

        override suspend fun clear() {
            stored = null
        }
    }

    private val tokens = AuthTokens(accessToken = "a", refreshToken = "r", expiresAtEpochSeconds = Long.MAX_VALUE)
    private val serverLogoutPath = CompletableDeferred<String>()
    private val serverLogoutToken = CompletableDeferred<String?>()
    private var serverLogoutResponse = CompletableDeferred(Unit)

    private fun TestScope.repository(store: TokenStore) = KeycloakAuthRepository(
        tokenClient = KeycloakTokenClient(
            MockEngine { request ->
                serverLogoutPath.complete(request.url.encodedPath)
                serverLogoutToken.complete((request.body as FormDataContent).formData["refresh_token"])
                serverLogoutResponse.await()
                respond("", HttpStatusCode.NoContent)
            },
        ),
        store = store,
        applicationScope = backgroundScope,
    )

    @Test
    fun `the session stays Unknown until it is restored`() = runTest {
        val store = FakeTokenStore(tokens)
        val repository = repository(store)
        advanceUntilIdle()

        assertEquals(SessionState.Unknown, repository.session.value)
        assertEquals(0, store.reads)

        repository.restoreSession()

        assertEquals(SessionState.LoggedIn, repository.session.value)
    }

    @Test
    fun `restoring without stored tokens is a plain logged out session, read only once`() = runTest {
        val store = FakeTokenStore(stored = null)
        val repository = repository(store)

        repository.restoreSession()
        repository.restoreSession()

        assertEquals(SessionState.LoggedOut(expired = false), repository.session.value)
        assertEquals(1, store.reads)
    }

    @Test
    fun `logout ends the session at once and sends the server logout in the application scope`() = runTest {
        val store = FakeTokenStore(tokens)
        val repository = repository(store)
        repository.restoreSession()

        repository.logout()

        assertEquals(SessionState.LoggedOut(expired = false), repository.session.value)
        assertNull(store.stored)
        assertEquals("/realms/mieszkanie_realm/protocol/openid-connect/logout", serverLogoutPath.await())
    }

    @Test
    fun `expiring the session revokes the token on the server without waiting for the answer`() = runTest {
        serverLogoutResponse = CompletableDeferred()
        val store = FakeTokenStore(tokens)
        val repository = repository(store)

        repository.expireSession()

        assertEquals(SessionState.LoggedOut(expired = true), repository.session.value)
        assertNull(store.stored)
        assertEquals("/realms/mieszkanie_realm/protocol/openid-connect/logout", serverLogoutPath.await())
        assertEquals("r", serverLogoutToken.await())
        // The request is still unanswered, so this would hang if it were sent under the repository's mutex.
        assertNull(repository.accessToken())
    }
}
