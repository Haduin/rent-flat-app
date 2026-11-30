package pl.chodan.mieszkania.apartments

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
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.PendingConfirm
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

class ApartmentDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()

    private val freeRoom = RoomItem(id = 11, name = "Pok 2", occupant = null)
    private val chmielna = ApartmentItem(
        id = 1,
        name = "Chmielna",
        rooms = listOf(RoomItem(10, "Pok 1", RoomOccupant("Jan Kowalski", 1500.0)), freeRoom),
        occupiedCount = 1,
        totalRent = 1500.0,
    )
    private val other = ApartmentItem(id = 2, name = "Inne", rooms = emptyList(), occupiedCount = 0, totalRent = 0.0)

    private var loadCalls = 0
    private val requests = mutableListOf<String>()
    private var mutationResult: ApiResult<Unit> = ApiResult.Success(Unit)

    private fun recorded(request: String): ApiResult<Unit> {
        requests += request
        return mutationResult
    }

    private fun viewModel(overview: ApiResult<List<ApartmentItem>> = ApiResult.Success(listOf(other, chmielna))) =
        ApartmentDetailViewModel(
            loadApartmentsOverview = {
                loadCalls++
                overview
            },
            renameApartment = { id, name -> recorded("rename $id $name") },
            createRoom = { id, name -> recorded("addRoom $id $name") },
            renameRoom = { id, roomId, name -> recorded("renameRoom $id $roomId $name") },
            deleteRoom = { id, roomId -> recorded("deleteRoom $id $roomId") },
            authRepository = authRepository,
        )

    private fun TestScope.collectMessages(viewModel: ApartmentDetailViewModel): List<UserMessage> =
        mutableListOf<UserMessage>().also { messages ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.messages.toList(messages) }
        }

    @Test
    fun `the first onVisible for an id loads with Loading, the same id again reloads silently`() = runTest {
        val viewModel = viewModel()

        viewModel.onVisible(1)
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()
        assertEquals(LoadState.Content(chmielna), viewModel.state.value)

        viewModel.onVisible(1)
        assertEquals(LoadState.Content(chmielna), viewModel.state.value)
        advanceUntilIdle()

        assertEquals(2, loadCalls)
        assertEquals(LoadState.Content(chmielna), viewModel.state.value)
    }

    @Test
    fun `retry, refresh and submits before the first onVisible send nothing`() = runTest {
        val viewModel = viewModel()

        viewModel.retry()
        viewModel.refresh()
        viewModel.openAddRoom()
        viewModel.onNameChange("Pok 3")
        viewModel.submitName()
        viewModel.askDeleteRoom(freeRoom)
        viewModel.confirmDeleteRoom()
        advanceUntilIdle()

        assertEquals(0, loadCalls)
        assertEquals(emptyList<String>(), requests)
        assertEquals(LoadState.Loading, viewModel.state.value)
    }

    @Test
    fun `a new id loads that apartment with the Loading state`() = runTest {
        val viewModel = viewModel()
        viewModel.onVisible(2)
        advanceUntilIdle()
        assertEquals(LoadState.Content(other), viewModel.state.value)

        viewModel.onVisible(1)
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(LoadState.Content(chmielna), viewModel.state.value)
    }

    @Test
    fun `an apartment missing from the list is the not found state`() = runTest {
        val viewModel = viewModel(overview = ApiResult.Success(listOf(other)))

        viewModel.onVisible(1)
        advanceUntilIdle()

        assertEquals(LoadState.Empty(), viewModel.state.value)
    }

    @Test
    fun `rename, add room and rename room send the trimmed name, show Zapisano and reload`() = runTest {
        val viewModel = viewModel()
        val messages = collectMessages(viewModel)
        viewModel.onVisible(1)
        advanceUntilIdle()

        viewModel.openRenameApartment("Chmielna")
        viewModel.onNameChange(" Chmielna 2 ")
        viewModel.submitName()
        advanceUntilIdle()
        viewModel.openAddRoom()
        viewModel.onNameChange("Pok 3")
        viewModel.submitName()
        advanceUntilIdle()
        viewModel.openRenameRoom(freeRoom)
        assertEquals("Pok 2", viewModel.nameForm.value?.name?.value)
        viewModel.onNameChange("Pok 2a")
        viewModel.submitName()
        advanceUntilIdle()

        assertEquals(listOf("rename 1 Chmielna 2", "addRoom 1 Pok 3", "renameRoom 1 11 Pok 2a"), requests)
        assertEquals(List(3) { UserMessage(UiText.Resource(R.string.common_saved)) }, messages)
        assertEquals(4, loadCalls)
        assertNull(viewModel.nameForm.value)
    }

    @Test
    fun `deleting a free room shows Usunieto pokoj, closes the confirm and reloads`() = runTest {
        val viewModel = viewModel()
        val messages = collectMessages(viewModel)
        viewModel.onVisible(1)
        advanceUntilIdle()

        viewModel.askDeleteRoom(freeRoom)
        viewModel.confirmDeleteRoom()
        assertEquals(PendingConfirm(freeRoom, inProgress = true), viewModel.roomDelete.value)
        advanceUntilIdle()

        assertEquals(listOf("deleteRoom 1 11"), requests)
        assertNull(viewModel.roomDelete.value)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.apartments_room_deleted))), messages)
        assertEquals(2, loadCalls)
    }

    @Test
    fun `ROOM_IN_USE shows only its fixed text and the confirm closes on the failure`() = runTest {
        mutationResult = ApiResult.ServerError("ROOM_IN_USE", "Pokój jest używany", emptyList())
        val viewModel = viewModel()
        val messages = collectMessages(viewModel)
        viewModel.onVisible(1)
        advanceUntilIdle()

        viewModel.askDeleteRoom(freeRoom)
        viewModel.confirmDeleteRoom()
        advanceUntilIdle()

        assertNull(viewModel.roomDelete.value)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.room_delete_in_use))), messages)
        assertEquals(1, loadCalls)
    }

    @Test
    fun `another delete failure shows the summary with the detail`() = runTest {
        mutationResult = ApiResult.NetworkError
        val viewModel = viewModel()
        val messages = collectMessages(viewModel)
        viewModel.onVisible(1)
        advanceUntilIdle()

        viewModel.askDeleteRoom(freeRoom)
        viewModel.confirmDeleteRoom()
        advanceUntilIdle()

        assertEquals(
            listOf(UserMessage(UiText.Resource(R.string.apartments_room_delete_failed), UiText.Resource(R.string.network_error))),
            messages,
        )
    }
}
