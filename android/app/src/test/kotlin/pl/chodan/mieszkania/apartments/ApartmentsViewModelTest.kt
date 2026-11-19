package pl.chodan.mieszkania.apartments

import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import pl.chodan.mieszkania.MainDispatcherRule
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.auth.SessionState
import pl.chodan.mieszkania.network.ApiResult

class ApartmentsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()

    private val apartments = listOf(
        ApartmentItem(id = 1, name = "Chmielna", rooms = listOf("A", "B", "C")),
        ApartmentItem(id = 2, name = "Miedzynarodowa", rooms = listOf("1", "2")),
    )

    private var loadCalls = 0

    private fun viewModel(vararg results: ApiResult<List<ApartmentItem>>): ApartmentsViewModel {
        val queue = ArrayDeque(results.toList())
        return ApartmentsViewModel(
            loadApartments = {
                loadCalls++
                queue.removeFirst()
            },
            authRepository = authRepository,
        )
    }

    @Test
    fun `starts loading and shows the apartments with their counts`() = runTest {
        val viewModel = viewModel(ApiResult.Success(apartments))

        assertEquals(ApartmentsUiState.Loading, viewModel.state.value)
        advanceUntilIdle()

        val content = viewModel.state.value as ApartmentsUiState.Content
        assertEquals(apartments, content.items)
        assertEquals(2, content.apartmentCount)
        assertEquals(5, content.roomCount)
    }

    @Test
    fun `an empty list is the empty state`() = runTest {
        val viewModel = viewModel(ApiResult.Success(emptyList()))
        advanceUntilIdle()

        assertEquals(ApartmentsUiState.Empty(), viewModel.state.value)
    }

    @Test
    fun `a network error is the network error kind`() = runTest {
        val viewModel = viewModel(ApiResult.NetworkError)
        advanceUntilIdle()

        assertEquals(ApartmentsUiState.Error(ApartmentsErrorKind.Network), viewModel.state.value)
    }

    @Test
    fun `a server error with a message shows that message`() = runTest {
        val viewModel = viewModel(ApiResult.ServerError("Brak uprawnien"))
        advanceUntilIdle()

        assertEquals(
            ApartmentsUiState.Error(ApartmentsErrorKind.Message("Brak uprawnien")),
            viewModel.state.value,
        )
    }

    @Test
    fun `retry from an error goes back to loading and then shows the content`() = runTest {
        val viewModel = viewModel(ApiResult.ServerError(message = null), ApiResult.Success(apartments))
        advanceUntilIdle()
        assertEquals(ApartmentsUiState.Error(ApartmentsErrorKind.Fallback), viewModel.state.value)

        viewModel.retry()

        assertEquals(ApartmentsUiState.Loading, viewModel.state.value)
        advanceUntilIdle()
        assertEquals(
            ApartmentsUiState.Content(items = apartments),
            viewModel.state.value,
        )
    }

    @Test
    fun `an expired session expires it once`() = runTest {
        viewModel(ApiResult.SessionExpired)
        advanceUntilIdle()

        assertEquals(1, authRepository.expireSessionCalls)
    }

    @Test
    fun `a failed refresh is a network error that keeps the session and a retry recovers`() = runTest {
        val viewModel = viewModel(ApiResult.Success(apartments), ApiResult.NetworkError, ApiResult.Success(apartments))
        advanceUntilIdle()

        viewModel.refresh()
        assertEquals(
            ApartmentsUiState.Content(items = apartments, isRefreshing = true),
            viewModel.state.value,
        )
        advanceUntilIdle()
        assertEquals(ApartmentsUiState.Error(ApartmentsErrorKind.Network), viewModel.state.value)
        assertEquals(0, authRepository.expireSessionCalls)

        viewModel.retry()
        advanceUntilIdle()
        assertEquals(
            ApartmentsUiState.Content(items = apartments),
            viewModel.state.value,
        )
    }

    @Test
    fun `logout clears the session`() = runTest {
        val viewModel = viewModel(ApiResult.Success(apartments))

        viewModel.logout()
        advanceUntilIdle()

        assertEquals(1, authRepository.logoutCalls)
        assertEquals(SessionState.LoggedOut(expired = false), authRepository.session.value)
    }

    @Test
    fun `a successful refresh replaces the content and ends refreshing`() = runTest {
        val updated = listOf(ApartmentItem(id = 1, name = "Chmielna", rooms = listOf("A")))
        val viewModel = viewModel(ApiResult.Success(apartments), ApiResult.Success(updated))
        advanceUntilIdle()

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(
            ApartmentsUiState.Content(items = updated),
            viewModel.state.value,
        )
    }

    @Test
    fun `a refresh while the first load is running is ignored`() = runTest {
        val viewModel = viewModel(ApiResult.Success(apartments))

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(1, loadCalls)
        assertEquals(
            ApartmentsUiState.Content(items = apartments),
            viewModel.state.value,
        )
    }
}
