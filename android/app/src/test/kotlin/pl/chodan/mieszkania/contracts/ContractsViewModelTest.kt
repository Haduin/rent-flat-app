package pl.chodan.mieszkania.contracts

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

class ContractsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val clock = Clock.fixed(Instant.parse("2026-11-24T10:00:00Z"), ZoneOffset.UTC)

    private val room = ContractRoom(12, "TEST-android Mieszkanie 2 b", "TEST-android Pok B2")
    private val otherRoom = ContractRoom(13, "Wola", "3")
    private val active = contract(17, "ACTIVE", endDate = "2027-04-30")
    private val expiring = contract(18, "ACTIVE", endDate = "2026-12-31", expiringSoon = true)
    private val terminated = contract(19, "TERMINATED", endDate = "2026-06-30")
    private val contracts = listOf(active, terminated, expiring)
    private val tenant = TenantOption(22, "TEST-android Osoba")
    private val start = LocalDate.of(2027, 6, 1)
    private val end = LocalDate.of(2027, 7, 31)

    private var loadCalls = 0
    private val roomRequests = mutableListOf<ContractPeriod>()
    private val roomResults = mutableListOf<CompletableDeferred<ApiResult<List<ContractRoom>>>>()
    private val created = mutableListOf<Pair<Int, ContractTerms>>()
    private val updated = mutableListOf<Pair<Int, ContractTerms>>()
    private val terminations = mutableListOf<ContractTermination>()

    private fun contract(id: Int, status: String, endDate: String, expiringSoon: Boolean = false) = ContractItem(
        id = id,
        status = status,
        expiringSoon = expiringSoon,
        alreadyExpired = false,
        firstName = "TEST-android",
        lastName = "Osoba $id",
        room = room,
        startDate = "2026-01-01",
        endDate = endDate,
        terminationDate = null,
        payDay = 10,
        amount = 1000.0,
        deposit = 500.0,
        depositReturned = false,
        description = null,
    )

    private fun viewModel(
        vararg results: ApiResult<List<ContractItem>>,
        createResult: ApiResult<Unit> = ApiResult.Success(Unit),
    ): ContractsViewModel {
        val queue = ArrayDeque(results.toList())
        return ContractsViewModel(
            loadContracts = {
                loadCalls++
                queue.removeFirst()
            },
            loadNonResidents = { ApiResult.Success(listOf(tenant)) },
            loadFreeRooms = { period ->
                roomRequests += period
                CompletableDeferred<ApiResult<List<ContractRoom>>>().also { roomResults += it }.await()
            },
            createContract = { personId, terms ->
                created += personId to terms
                createResult
            },
            updateContract = { contractId, terms ->
                updated += contractId to terms
                ApiResult.Success(Unit)
            },
            terminateContract = { termination ->
                terminations += termination
                ApiResult.Success(Unit)
            },
            authRepository = authRepository,
            clock = clock,
        ).also { it.onVisible() }
    }

    private fun TestScope.collectMessages(viewModel: ContractsViewModel): List<UserMessage> =
        mutableListOf<UserMessage>().also { messages ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.messages.toList(messages) }
        }

    private fun TestScope.fillAddForm(viewModel: ContractsViewModel) {
        viewModel.openCreateForm()
        viewModel.onTenantSelect(22)
        viewModel.onStartChange(start)
        viewModel.onEndChange(end)
        advanceUntilIdle()
        roomResults.last().complete(ApiResult.Success(listOf(room)))
        advanceUntilIdle()
        viewModel.onRoomSelect(12)
        viewModel.onRentChange("1000")
        viewModel.onDepositChange("0")
    }

    @Test
    fun `the list loads the active contracts by urgency, and a search without a match is the empty state`() = runTest {
        val viewModel = viewModel(ApiResult.Success(contracts))
        val failing = viewModel(ApiResult.ServerError(null, null, emptyList()))
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(LoadState.Content(listOf(expiring, active)), viewModel.state.value)
        viewModel.onSegmentSelect(ContractSegment.All)
        advanceUntilIdle()
        assertEquals(LoadState.Content(listOf(expiring, active, terminated)), viewModel.state.value)
        viewModel.onSearchChange("nikt")
        advanceUntilIdle()
        assertEquals(LoadState.Empty(), viewModel.state.value)
        assertEquals(LoadState.Error(LoadErrorKind.Fallback), failing.state.value)
    }

    @Test
    fun `opening the add form loads the non-residents as tenants and asks for no rooms yet`() = runTest {
        val viewModel = viewModel(ApiResult.Success(contracts))
        advanceUntilIdle()

        viewModel.openCreateForm()
        advanceUntilIdle()

        assertEquals(listOf(tenant), viewModel.form.value?.tenants)
        assertEquals(emptyList<ContractPeriod>(), roomRequests)
    }

    @Test
    fun `changing the dates asks for the free rooms again and drops the answer of the previous request`() = runTest {
        val viewModel = viewModel(ApiResult.Success(contracts))
        advanceUntilIdle()
        viewModel.openCreateForm()
        viewModel.onStartChange(start)
        viewModel.onEndChange(end)
        advanceUntilIdle()
        viewModel.onEndChange(end.plusMonths(1))
        advanceUntilIdle()
        assertEquals(true, viewModel.form.value?.roomsLoading)

        roomResults[1].complete(ApiResult.Success(listOf(otherRoom)))
        roomResults[0].complete(ApiResult.Success(listOf(room)))
        advanceUntilIdle()

        assertEquals(listOf(ContractPeriod(start, end), ContractPeriod(start, end.plusMonths(1))), roomRequests)
        assertEquals(listOf(otherRoom), viewModel.form.value?.roomOptions)
        assertEquals(false, viewModel.form.value?.roomsLoading)
    }

    @Test
    fun `a new contract is sent, closes the form with the success message and reloads`() = runTest {
        val viewModel = viewModel(ApiResult.Success(contracts), ApiResult.Success(contracts))
        val messages = collectMessages(viewModel)
        advanceUntilIdle()
        fillAddForm(viewModel)

        viewModel.submitForm()
        assertEquals(true, viewModel.form.value?.inProgress)
        advanceUntilIdle()

        assertEquals(listOf(22 to ContractTerms(12, start, end, 1000.0, 0.0, 10)), created)
        assertNull(viewModel.form.value)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.contracts_created))), messages)
        assertEquals(2, loadCalls)
    }

    @Test
    fun `an occupied room shows the backend message in the banner and keeps the form open`() = runTest {
        val occupied = ApiResult.ServerError("ROOM_OCCUPIED", "Pokój jest zajęty w wybranym okresie", emptyList())
        val viewModel = viewModel(ApiResult.Success(contracts), createResult = occupied)
        val messages = collectMessages(viewModel)
        advanceUntilIdle()
        fillAddForm(viewModel)

        viewModel.submitForm()
        advanceUntilIdle()

        assertEquals(
            UserMessage(UiText.Resource(R.string.contracts_create_failed), UiText.Raw("Pokój jest zajęty w wybranym okresie")),
            viewModel.form.value?.banner,
        )
        assertEquals(false, viewModel.form.value?.inProgress)
        assertEquals(emptyList<UserMessage>(), messages)
        assertEquals(1, loadCalls)
    }

    @Test
    fun `an edit and a termination show their success copy and reload`() = runTest {
        val viewModel = viewModel(ApiResult.Success(contracts), ApiResult.Success(contracts), ApiResult.Success(contracts))
        val messages = collectMessages(viewModel)
        advanceUntilIdle()

        viewModel.openEditForm(active)
        advanceUntilIdle()
        roomResults.last().complete(ApiResult.Success(listOf(otherRoom)))
        advanceUntilIdle()
        viewModel.onRentChange("1100")
        viewModel.submitForm()
        advanceUntilIdle()
        viewModel.openTerminateForm(active)
        viewModel.onDepositReturnedChange(true)
        viewModel.onNoteChange(" Koniec ")
        viewModel.submitTerminate()
        advanceUntilIdle()

        assertEquals(listOf(17 to ContractTerms(12, LocalDate.of(2026, 1, 1), LocalDate.of(2027, 4, 30), 1100.0, 500.0, 10)), updated)
        assertEquals(listOf(ContractTermination(17, LocalDate.of(2026, 11, 24), true, false, "Koniec")), terminations)
        assertEquals(
            listOf(
                UserMessage(UiText.Resource(R.string.contracts_updated)),
                UserMessage(UiText.Resource(R.string.contracts_terminated_success)),
            ),
            messages,
        )
        assertEquals(3, loadCalls)
    }

    @Test
    fun `edit and terminate open only for an active contract`() = runTest {
        val viewModel = viewModel(ApiResult.Success(contracts))
        advanceUntilIdle()

        viewModel.openEditForm(terminated)
        viewModel.openTerminateForm(terminated)

        assertNull(viewModel.form.value)
        assertNull(viewModel.terminateForm.value)
        assertEquals(false, terminated.isActive)
        assertEquals(true, active.isActive)
    }
}
