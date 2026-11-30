package pl.chodan.mieszkania.dashboard

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pl.chodan.mieszkania.MainDispatcherRule
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.state.LoadErrorKind
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

class DashboardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()

    private val item = DashboardItem(
        overview = DashboardOverview(
            totalApartments = 1,
            totalRooms = 2,
            occupiedRooms = 1,
            occupancyPercent = 50.0,
            activeMonthlyRent = 1500.0,
            incomeCollected = 1500.0,
            costs = 300.0,
            netResult = 1200.0,
        ),
        apartments = listOf(
            DashboardApartment(
                id = 1,
                name = "Chmielna",
                totalRooms = 2,
                occupiedRooms = 1,
                occupancyPercent = 50.0,
                activeMonthlyRent = 1500.0,
                netResult = 1200.0,
            ),
        ),
    )

    private var loadCalls = 0

    private fun viewModel(vararg results: ApiResult<DashboardItem>): DashboardViewModel {
        val queue = ArrayDeque(results.toList())
        return DashboardViewModel(
            loadStatistics = {
                loadCalls++
                queue.removeFirst()
            },
            authRepository = authRepository,
        )
    }

    private fun TestScope.collectMessages(viewModel: DashboardViewModel): List<UserMessage> {
        val messages = mutableListOf<UserMessage>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.messages.toList(messages) }
        return messages
    }

    @Test
    fun `nothing loads before the screen is visible and the first visibility loads the content`() = runTest {
        val viewModel = viewModel(ApiResult.Success(item))
        advanceUntilIdle()
        assertEquals(0, loadCalls)

        viewModel.onVisible()
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(LoadState.Content(item), viewModel.state.value)
    }

    @Test
    fun `a later visibility reloads silently and keeps the content`() = runTest {
        val updated = item.copy(apartments = emptyList())
        val viewModel = viewModel(ApiResult.Success(item), ApiResult.Success(updated))
        viewModel.onVisible()
        advanceUntilIdle()

        viewModel.onVisible()
        assertEquals(LoadState.Content(item), viewModel.state.value)
        advanceUntilIdle()

        assertEquals(LoadState.Content(updated), viewModel.state.value)
        assertEquals(2, loadCalls)
    }

    @Test
    fun `a failed silent reload keeps the content and sends the refresh failure snackbar`() = runTest {
        val viewModel = viewModel(ApiResult.Success(item), ApiResult.NetworkError)
        val messages = collectMessages(viewModel)
        viewModel.onVisible()
        advanceUntilIdle()

        viewModel.onVisible()
        advanceUntilIdle()

        assertEquals(LoadState.Content(item), viewModel.state.value)
        assertEquals(
            listOf(UserMessage(UiText.Resource(R.string.common_refresh_failed), UiText.Resource(R.string.network_error))),
            messages,
        )
    }

    @Test
    fun `a first load failure without a message falls back to the screen copy and retry recovers`() = runTest {
        val viewModel = viewModel(ApiResult.ServerError(code = null, message = null, details = emptyList()), ApiResult.Success(item))
        viewModel.onVisible()
        advanceUntilIdle()
        assertEquals(LoadState.Error(LoadErrorKind.Fallback), viewModel.state.value)

        viewModel.retry()
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(LoadState.Content(item), viewModel.state.value)
    }

    @Test
    fun `a server message is shown as the error`() = runTest {
        val viewModel = viewModel(ApiResult.ServerError(code = "FORBIDDEN", message = "Brak uprawnień", details = emptyList()))
        viewModel.onVisible()
        advanceUntilIdle()

        assertEquals(LoadState.Error(LoadErrorKind.Message("Brak uprawnień")), viewModel.state.value)
    }

    @Test
    fun `an expired session expires it without a snackbar`() = runTest {
        val viewModel = viewModel(ApiResult.Success(item), ApiResult.SessionExpired)
        val messages = collectMessages(viewModel)
        viewModel.onVisible()
        advanceUntilIdle()

        viewModel.onVisible()
        advanceUntilIdle()

        assertEquals(1, authRepository.expireSessionCalls)
        assertTrue(messages.isEmpty())
    }

    @Test
    fun `pull-to-refresh shows the indicator over the content and then the new content`() = runTest {
        val updated = item.copy(apartments = emptyList())
        val viewModel = viewModel(ApiResult.Success(item), ApiResult.Success(updated))
        viewModel.onVisible()
        advanceUntilIdle()

        viewModel.refresh()
        assertEquals(LoadState.Content(item, isRefreshing = true), viewModel.state.value)
        advanceUntilIdle()

        assertEquals(LoadState.Content(updated), viewModel.state.value)
    }

    @Test
    fun `a failed pull-to-refresh replaces the content with the error and sends no snackbar`() = runTest {
        val viewModel = viewModel(ApiResult.Success(item), ApiResult.NetworkError)
        val messages = collectMessages(viewModel)
        viewModel.onVisible()
        advanceUntilIdle()

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(LoadState.Error(LoadErrorKind.Network), viewModel.state.value)
        assertTrue(messages.isEmpty())
    }
}
