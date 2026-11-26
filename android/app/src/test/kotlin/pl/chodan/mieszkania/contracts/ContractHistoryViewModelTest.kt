package pl.chodan.mieszkania.contracts

import kotlinx.coroutines.CompletableDeferred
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

class ContractHistoryViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()

    private val created = HistoryEntry(
        id = 1,
        changeType = "CREATED",
        changedAt = "2026-11-20T10:15:00Z",
        roomId = 12,
        amount = 1000.0,
        deposit = 500.0,
        startDate = "2027-03-01",
        endDate = "2027-04-30",
        status = "ACTIVE",
        payDay = "10",
        terminationDate = null,
        description = null,
    )
    private val moved = created.copy(id = 2, changeType = "UPDATED", roomId = 13)
    private val rooms = listOf(ContractRoom(12, "TEST-android Mieszkanie 2 b", "TEST-android Pok B2"), ContractRoom(13, "Wola", "3"))

    private val historyRequests = mutableListOf<Int>()
    private var roomsCalls = 0

    private fun viewModel(
        vararg results: ApiResult<List<HistoryEntry>>,
        roomsResult: ApiResult<List<ContractRoom>> = ApiResult.Success(rooms),
        historyGate: CompletableDeferred<Unit>? = null,
    ): ContractHistoryViewModel {
        val queue = ArrayDeque(results.toList())
        return ContractHistoryViewModel(
            loadHistory = { contractId ->
                historyRequests += contractId
                if (historyRequests.size > 1) historyGate?.await()
                queue.removeFirst()
            },
            loadAllRooms = {
                roomsCalls++
                roomsResult
            },
            authRepository = authRepository,
        )
    }

    private fun LoadState<List<HistoryEvent>>.events(): List<HistoryEvent> = (this as LoadState.Content).data

    @Test
    fun `show loads with the Loading state first and a repeat for the same contract reloads silently`() = runTest {
        val gate = CompletableDeferred<Unit>()
        val viewModel = viewModel(ApiResult.Success(listOf(created)), ApiResult.Success(listOf(created, moved)), historyGate = gate)

        viewModel.show(17)
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()
        assertEquals(listOf(1), viewModel.state.value.events().map { it.id })

        viewModel.show(17)
        advanceUntilIdle()
        assertEquals(listOf(1), viewModel.state.value.events().map { it.id })
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(2, 1), viewModel.state.value.events().map { it.id })
        assertEquals(listOf(17, 17), historyRequests)
    }

    @Test
    fun `the history is combined with every room, so a moved contract shows both room labels`() = runTest {
        val viewModel = viewModel(ApiResult.Success(listOf(created, moved)))

        viewModel.show(17)
        advanceUntilIdle()

        val move = viewModel.state.value.events().first()
        assertEquals(
            listOf(HistoryDiff(R.string.contracts_room, UiText.Raw("TEST-android Mieszkanie 2 b · TEST-android Pok B2"), UiText.Raw("Wola · 3"))),
            move.diffs,
        )
        assertEquals(1, roomsCalls)
    }

    @Test
    fun `a failed rooms load still shows the history with a dash for the room`() = runTest {
        val viewModel = viewModel(ApiResult.Success(listOf(created)), roomsResult = ApiResult.NetworkError)

        viewModel.show(17)
        advanceUntilIdle()

        val summary = viewModel.state.value.events().single().summary as UiText.Resource
        assertEquals("—", summary.args.first())
    }

    @Test
    fun `no history is the empty state and a failed load is the error state`() = runTest {
        val empty = viewModel(ApiResult.Success(emptyList()))
        val failing = viewModel(ApiResult.ServerError(null, null, emptyList()))

        empty.show(17)
        failing.show(18)
        advanceUntilIdle()

        assertTrue(empty.state.value is LoadState.Empty)
        assertEquals(LoadState.Error(LoadErrorKind.Fallback), failing.state.value)
    }
}
