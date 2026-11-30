package pl.chodan.mieszkania.login

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pl.chodan.mieszkania.MainDispatcherRule
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.auth.LoginOutcome
import pl.chodan.mieszkania.auth.SessionState

class LoginViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository(SessionState.LoggedOut(expired = false))

    private fun filledViewModel() = LoginViewModel(authRepository).apply {
        onUsernameChange(" myuser ")
        onPasswordChange("mypassword")
    }

    @Test
    fun `blank fields show both inline errors and send no request`() = runTest {
        val viewModel = LoginViewModel(authRepository)
        viewModel.onUsernameChange("   ")

        viewModel.onSubmit()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.isUsernameMissing)
        assertTrue(state.isPasswordMissing)
        assertEquals(false, state.inProgress)
        assertTrue(authRepository.loginCalls.isEmpty())
    }

    @Test
    fun `typing into a field clears its inline error`() {
        val viewModel = LoginViewModel(authRepository)
        viewModel.onSubmit()

        viewModel.onPasswordChange("x")

        assertTrue(viewModel.state.value.isUsernameMissing)
        assertEquals(false, viewModel.state.value.isPasswordMissing)
    }

    @Test
    fun `a successful login stays in progress until the session replaces the screen`() = runTest {
        val gate = CompletableDeferred<Unit>()
        authRepository.loginGate = gate
        val viewModel = filledViewModel()

        viewModel.onSubmit()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.inProgress)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("myuser" to "mypassword"), authRepository.loginCalls)
        assertTrue(viewModel.state.value.inProgress)
        assertEquals(SessionState.LoggedIn, authRepository.session.value)
    }

    @Test
    fun `a successful login clears the password from the state`() = runTest {
        val viewModel = filledViewModel()

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals("", viewModel.state.value.password)
        assertEquals("myuser", viewModel.state.value.username.trim())
    }

    @Test
    fun `invalid credentials show the invalid credentials banner`() = runTest {
        authRepository.loginResult = LoginOutcome.InvalidCredentials
        val viewModel = filledViewModel()

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(LoginBannerState.InvalidCredentials, viewModel.state.value.banner)
        assertEquals(false, viewModel.state.value.inProgress)
    }

    @Test
    fun `a network error shows the network banner`() = runTest {
        authRepository.loginResult = LoginOutcome.NetworkError
        val viewModel = filledViewModel()

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(LoginBannerState.NetworkError, viewModel.state.value.banner)
    }

    @Test
    fun `any other failure shows the generic error banner`() = runTest {
        authRepository.loginResult = LoginOutcome.Failed
        val viewModel = filledViewModel()

        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(LoginBannerState.Failed, viewModel.state.value.banner)
    }

    @Test
    fun `an expired session shows the session expired banner`() {
        authRepository.session.value = SessionState.LoggedOut(expired = true)

        val viewModel = LoginViewModel(authRepository)

        assertEquals(LoginUiState(banner = LoginBannerState.SessionExpired), viewModel.state.value)
    }

    @Test
    fun `a new submit clears the banner`() = runTest {
        authRepository.session.value = SessionState.LoggedOut(expired = true)
        authRepository.loginGate = CompletableDeferred()
        val viewModel = filledViewModel()

        viewModel.onSubmit()

        assertEquals(LoginBannerState.None, viewModel.state.value.banner)
        assertTrue(viewModel.state.value.inProgress)
    }

    @Test
    fun `a second submit while a login is in progress sends no second request`() = runTest {
        val gate = CompletableDeferred<Unit>()
        authRepository.loginGate = gate
        val viewModel = filledViewModel()

        viewModel.onSubmit()
        advanceUntilIdle()
        viewModel.onSubmit()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, authRepository.loginCalls.size)
    }

    @Test
    fun `after a failed login the user can submit again`() = runTest {
        authRepository.loginResult = LoginOutcome.InvalidCredentials
        val viewModel = filledViewModel()
        viewModel.onSubmit()
        advanceUntilIdle()

        authRepository.loginResult = LoginOutcome.Success
        viewModel.onSubmit()
        advanceUntilIdle()

        assertEquals(2, authRepository.loginCalls.size)
        assertEquals(LoginBannerState.None, viewModel.state.value.banner)
        assertEquals(SessionState.LoggedIn, authRepository.session.value)
    }
}
