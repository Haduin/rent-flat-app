package pl.chodan.mieszkania.push

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.auth.SessionState
import pl.chodan.mieszkania.network.ApiResult

class PushRegistrarTest {

    private val authRepository = FakeAuthRepository()
    private val tokenSource = FakeFcmTokenSource()
    private val registered = mutableListOf<String>()
    private val unregistered = mutableListOf<String>()
    private var logoutCallsAtUnregister: Int? = null
    private var registerResult: suspend () -> ApiResult<Unit> = { ApiResult.Success(Unit) }
    private var unregisterResult: suspend () -> ApiResult<Unit> = { ApiResult.Success(Unit) }

    private class FakeFcmTokenSource : FcmTokenSource {
        var deleteCalls = 0
            private set

        override suspend fun token(): String = "fcm-token"

        override suspend fun deleteToken() {
            deleteCalls++
        }
    }

    private fun TestScope.registrar(pushEnabled: Boolean = true) = PushRegistrar(
        authRepository = authRepository,
        tokenSource = tokenSource,
        registerDeviceToken = { token ->
            registered += token
            registerResult()
        },
        unregisterDeviceToken = { token ->
            unregistered += token
            logoutCallsAtUnregister = authRepository.logoutCalls
            unregisterResult()
        },
        applicationScope = backgroundScope,
        pushEnabled = pushEnabled,
    )

    @Test
    fun `the token is registered when the session becomes logged in`() = runTest {
        authRepository.session.value = SessionState.LoggedOut(expired = false)
        registrar().start()
        runCurrent()
        assertEquals(emptyList<String>(), registered)

        authRepository.session.value = SessionState.LoggedIn
        runCurrent()

        assertEquals(listOf("fcm-token"), registered)
    }

    @Test
    fun `a new token is ignored while logged out`() = runTest {
        authRepository.session.value = SessionState.LoggedOut(expired = false)

        registrar().onNewToken("new-token")
        runCurrent()

        assertEquals(emptyList<String>(), registered)
    }

    @Test
    fun `a new token in a process started in the background restores the session and registers`() = runTest {
        authRepository.session.value = SessionState.Unknown

        registrar().onNewToken("new-token")
        runCurrent()

        assertEquals(listOf("new-token"), registered)
    }

    @Test
    fun `logout waits for a registration in flight before unregistering`() = runTest {
        val gate = CompletableDeferred<ApiResult<Unit>>()
        registerResult = { gate.await() }
        val registrar = registrar()
        registrar.start()
        runCurrent()

        backgroundScope.launch { registrar.unregisterThenLogout() }
        runCurrent()
        assertEquals(emptyList<String>(), unregistered)

        gate.complete(ApiResult.Success(Unit))
        runCurrent()

        assertEquals(listOf("fcm-token"), unregistered)
        assertEquals(1, authRepository.logoutCalls)
    }

    @Test
    fun `a registration requested during logout is dropped`() = runTest {
        val gate = CompletableDeferred<ApiResult<Unit>>()
        unregisterResult = { gate.await() }
        val registrar = registrar()
        backgroundScope.launch { registrar.unregisterThenLogout() }
        runCurrent()

        registrar.onNewToken("new-token")
        runCurrent()
        gate.complete(ApiResult.Success(Unit))
        runCurrent()

        assertEquals(emptyList<String>(), registered)
        assertEquals(1, authRepository.logoutCalls)
    }

    @Test
    fun `a hanging registration delays logout only until its timeout and queued ones are skipped`() = runTest {
        registerResult = { awaitCancellation() }
        val registrar = registrar()
        registrar.onNewToken("new-token")
        registrar.onNewToken("newer-token")
        runCurrent()

        registrar.unregisterThenLogout()

        assertEquals(5_000, currentTime)
        assertEquals(listOf("new-token"), registered)
        assertEquals(1, authRepository.logoutCalls)
    }

    @Test
    fun `a new login while a registration is in flight registers again`() = runTest {
        registerResult = { awaitCancellation() }
        registrar().start()
        runCurrent()

        authRepository.session.value = SessionState.LoggedOut(expired = true)
        runCurrent()
        registerResult = { ApiResult.Success(Unit) }
        authRepository.session.value = SessionState.LoggedIn
        runCurrent()

        assertEquals(listOf("fcm-token", "fcm-token"), registered)
    }

    @Test
    fun `a failed registration is retried on foreground until it succeeds`() = runTest {
        registerResult = { ApiResult.NetworkError }
        val registrar = registrar()
        registrar.start()
        runCurrent()

        registerResult = { ApiResult.Success(Unit) }
        registrar.onForeground()
        runCurrent()
        registrar.onForeground()
        runCurrent()

        assertEquals(listOf("fcm-token", "fcm-token"), registered)
    }

    @Test
    fun `the token is unregistered before logout`() = runTest {
        registrar().unregisterThenLogout()

        assertEquals(listOf("fcm-token"), unregistered)
        assertEquals(0, logoutCallsAtUnregister)
        assertEquals(0, tokenSource.deleteCalls)
        assertEquals(1, authRepository.logoutCalls)
    }

    @Test
    fun `a failed or timed out unregister deletes the token and still logs out`() = runTest {
        val registrar = registrar()

        unregisterResult = { ApiResult.NetworkError }
        registrar.unregisterThenLogout()

        assertEquals(1, tokenSource.deleteCalls)
        assertEquals(1, authRepository.logoutCalls)

        unregisterResult = { awaitCancellation() }
        registrar.unregisterThenLogout()

        assertEquals(2, tokenSource.deleteCalls)
        assertEquals(2, authRepository.logoutCalls)
    }

    @Test
    fun `with push disabled logout happens without touching the token`() = runTest {
        registrar(pushEnabled = false).unregisterThenLogout()

        assertEquals(emptyList<String>(), unregistered)
        assertEquals(0, tokenSource.deleteCalls)
        assertEquals(1, authRepository.logoutCalls)
    }
}
