package pl.chodan.mieszkania.apartments

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pl.chodan.mieszkania.MainDispatcherRule
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.ApartmentWithRooms
import pl.chodan.mieszkania.api.models.ContractDTO
import pl.chodan.mieszkania.api.models.RoomDetails
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.state.LoadErrorKind
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

class ApartmentsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()

    private val apartments = listOf(
        ApartmentItem(id = 1, name = "Chmielna", rooms = listOf(RoomItem(1, "A", null)), occupiedCount = 0, totalRent = 0.0),
        ApartmentItem(id = 2, name = "Miedzynarodowa", rooms = emptyList(), occupiedCount = 0, totalRent = 0.0),
    )

    private var loadCalls = 0
    private val createdNames = mutableListOf<String>()

    private fun viewModel(
        vararg results: ApiResult<List<ApartmentItem>>,
        createResult: ApiResult<Int> = ApiResult.Success(42),
    ): ApartmentsViewModel {
        val queue = ArrayDeque(results.toList())
        return viewModel(
            load = {
                loadCalls++
                queue.removeFirst()
            },
            createResult = createResult,
        )
    }

    private fun viewModel(load: LoadApartmentsOverview, createResult: ApiResult<Int> = ApiResult.Success(42)) =
        ApartmentsViewModel(
            loadApartmentsOverview = load,
            createApartment = { name ->
                createdNames += name
                createResult
            },
            authRepository = authRepository,
        ).also { it.onVisible() }

    private fun TestScope.collectMessages(viewModel: ApartmentsViewModel): List<UserMessage> =
        mutableListOf<UserMessage>().also { messages ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.messages.toList(messages) }
        }

    private fun TestScope.collectOpenedApartments(viewModel: ApartmentsViewModel): List<Int> =
        mutableListOf<Int>().also { opened ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.openApartment.toList(opened) }
        }

    @Test
    fun `the first visibility loads and shows the apartments`() = runTest {
        val viewModel = viewModel(ApiResult.Success(apartments))

        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(LoadState.Content(apartments), viewModel.state.value)
    }

    @Test
    fun `an empty list is the empty state`() = runTest {
        val viewModel = viewModel(ApiResult.Success(emptyList()))
        advanceUntilIdle()

        assertEquals(LoadState.Empty(), viewModel.state.value)
    }

    @Test
    fun `both queries are required and either failing is the error state`() = runTest {
        val apartmentsDto = listOf(ApartmentWithRooms(1, "Chmielna", listOf(RoomDetails(1, "A", 1))))
        val contractsFail = viewModel(load = {
            loadOverview({ ApiResult.Success(apartmentsDto) }, { ApiResult.NetworkError })
        })
        val apartmentsFail = viewModel(load = {
            loadOverview({ ApiResult.ServerError(null, "Błąd", emptyList()) }, { ApiResult.Success(emptyList<ContractDTO>()) })
        })
        advanceUntilIdle()

        assertEquals(LoadState.Error(LoadErrorKind.Network), contractsFail.state.value)
        assertEquals(LoadState.Error(LoadErrorKind.Message("Błąd")), apartmentsFail.state.value)
    }

    @Test
    fun `retry from an error goes back to loading and then shows the content`() = runTest {
        val viewModel = viewModel(ApiResult.ServerError(code = null, message = null, details = emptyList()), ApiResult.Success(apartments))
        advanceUntilIdle()
        assertEquals(LoadState.Error(LoadErrorKind.Fallback), viewModel.state.value)

        viewModel.retry()

        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()
        assertEquals(LoadState.Content(apartments), viewModel.state.value)
    }

    @Test
    fun `an expired session expires it once`() = runTest {
        viewModel(ApiResult.SessionExpired)
        advanceUntilIdle()

        assertEquals(1, authRepository.expireSessionCalls)
    }

    @Test
    fun `becoming visible again reloads silently and a failure keeps the list with a snackbar`() = runTest {
        val viewModel = viewModel(ApiResult.Success(apartments), ApiResult.NetworkError)
        val messages = collectMessages(viewModel)
        advanceUntilIdle()

        viewModel.onVisible()
        advanceUntilIdle()

        assertEquals(LoadState.Content(apartments), viewModel.state.value)
        assertEquals(
            listOf(UserMessage(UiText.Resource(R.string.common_refresh_failed), UiText.Resource(R.string.network_error))),
            messages,
        )
    }

    @Test
    fun `a created apartment shows Zapisano, reloads and opens its detail`() = runTest {
        val viewModel = viewModel(ApiResult.Success(apartments), ApiResult.Success(apartments))
        val messages = collectMessages(viewModel)
        val opened = collectOpenedApartments(viewModel)
        advanceUntilIdle()

        viewModel.openCreateForm()
        viewModel.onNameChange("  TEST-android Mieszkanie ")
        viewModel.submitName()
        assertEquals(true, viewModel.nameForm.value?.inProgress)
        advanceUntilIdle()

        assertEquals(listOf("TEST-android Mieszkanie"), createdNames)
        assertNull(viewModel.nameForm.value)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.common_saved))), messages)
        assertEquals(2, loadCalls)
        assertEquals(listOf(42), opened)
    }

    @Test
    fun `a create validation failure maps name to the field and keeps the form open with the banner`() = runTest {
        val failure = ApiResult.ServerError("VALIDATION_FAILED", "Nieprawidłowe dane", listOf("name: Nazwa jest za długa"))
        val viewModel = viewModel(ApiResult.Success(apartments), createResult = failure)
        val opened = collectOpenedApartments(viewModel)
        advanceUntilIdle()

        viewModel.openCreateForm()
        viewModel.onNameChange("Nowe")
        viewModel.submitName()
        advanceUntilIdle()

        val form = checkNotNull(viewModel.nameForm.value)
        assertEquals(false, form.inProgress)
        assertEquals(UiText.Raw("Nazwa jest za długa"), form.name.visibleError)
        assertEquals(
            UserMessage(UiText.Resource(R.string.apartments_name_save_failed), UiText.Raw("Nieprawidłowe dane")),
            form.banner,
        )
        assertEquals(1, loadCalls)
        assertTrue(opened.isEmpty())
    }

    @Test
    fun `an invalid name is not sent`() = runTest {
        val viewModel = viewModel(ApiResult.Success(apartments))
        advanceUntilIdle()

        viewModel.openCreateForm()
        viewModel.submitName()
        advanceUntilIdle()

        assertTrue(createdNames.isEmpty())
        assertEquals(UiText.Resource(R.string.apartments_name_required), viewModel.nameForm.value?.name?.visibleError)
    }
}
