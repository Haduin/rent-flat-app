package pl.chodan.mieszkania.templates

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
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.expenses.CostCategory
import pl.chodan.mieszkania.expenses.CostScope
import pl.chodan.mieszkania.expenses.CostScopeIds
import pl.chodan.mieszkania.expenses.ScopeApartment
import pl.chodan.mieszkania.expenses.ScopeRoom
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.state.LoadErrorKind
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

class TemplatesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()

    private val rent = TemplateItem(1, CostCategory.OwnerRent, 1234.56, 10, true, 1, "Mokotów", null, null)
    private val zus = TemplateItem(3, CostCategory.TaxZus, 400.0, 20, false, null, null, null, null)
    private val templates = listOf(rent, zus)
    private val apartments = listOf(ScopeApartment(1, "Mokotów", listOf(ScopeRoom(3, "Pokój 1"))))

    private var loadCalls = 0
    private var apartmentLoads = 0
    private val created = mutableListOf<TemplateValues>()
    private val updated = mutableListOf<Pair<Int, TemplateValues>>()
    private val disabled = mutableListOf<Int>()

    private fun viewModel(
        vararg results: ApiResult<List<TemplateItem>>,
        createResult: ApiResult<Unit> = ApiResult.Success(Unit),
        updateResult: ApiResult<Unit> = ApiResult.Success(Unit),
        disableResult: ApiResult<Unit> = ApiResult.Success(Unit),
    ): TemplatesViewModel {
        val queue = ArrayDeque(results.toList())
        return TemplatesViewModel(
            loadTemplates = {
                loadCalls++
                queue.removeFirst()
            },
            createTemplate = { values ->
                created += values
                createResult
            },
            updateTemplate = { id, values ->
                updated += id to values
                updateResult
            },
            disableTemplate = { id ->
                disabled += id
                disableResult
            },
            loadScopeApartments = {
                apartmentLoads++
                ApiResult.Success(apartments)
            },
            authRepository = authRepository,
        ).also { it.onVisible() }
    }

    private fun TestScope.collectMessages(viewModel: TemplatesViewModel): List<UserMessage> =
        mutableListOf<UserMessage>().also { messages ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.messages.toList(messages) }
        }

    @Test
    fun `the first visibility loads the templates, an empty list is empty and a failure is the error`() = runTest {
        val viewModel = viewModel(ApiResult.Success(templates))
        val empty = viewModel(ApiResult.Success(emptyList()))
        val failing = viewModel(ApiResult.ServerError(null, null, emptyList()))
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()

        assertEquals(LoadState.Content(templates), viewModel.state.value)
        assertEquals(LoadState.Empty(), empty.state.value)
        assertEquals(LoadState.Error(LoadErrorKind.Fallback), failing.state.value)
    }

    @Test
    fun `opening the form loads the scope apartments and a created template shows the message and reloads`() = runTest {
        val viewModel = viewModel(ApiResult.Success(templates), ApiResult.Success(templates))
        val messages = collectMessages(viewModel)
        advanceUntilIdle()

        viewModel.openCreateForm()
        advanceUntilIdle()
        assertEquals(apartments, viewModel.form.value?.scope?.apartments)
        assertEquals(1, apartmentLoads)

        viewModel.onCategorySelect(CostCategory.UtilityGas)
        viewModel.onAmountChange("55,5")
        viewModel.onScopeSelect(CostScope.Room)
        viewModel.onApartmentSelect(1)
        viewModel.onRoomSelect(3)
        viewModel.submitForm()
        assertEquals(true, viewModel.form.value?.inProgress)
        advanceUntilIdle()

        assertEquals(listOf(TemplateValues(CostCategory.UtilityGas, 55.5, 10, CostScopeIds(1, 3))), created)
        assertNull(viewModel.form.value)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.templates_created))), messages)
        assertEquals(2, loadCalls)
    }

    @Test
    fun `an edited template shows the update message`() = runTest {
        val viewModel = viewModel(ApiResult.Success(templates), ApiResult.Success(templates))
        val messages = collectMessages(viewModel)
        advanceUntilIdle()

        viewModel.openEditForm(rent)
        viewModel.onDayChange("12")
        viewModel.submitForm()
        advanceUntilIdle()

        assertEquals(listOf(1 to TemplateValues(CostCategory.OwnerRent, 1234.56, 12, CostScopeIds(1, null))), updated)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.templates_updated))), messages)
    }

    @Test
    fun `an inactive template edit keeps the form open with the backend message in the banner`() = runTest {
        val inactive = ApiResult.ServerError("EXPENSE_TEMPLATE_INACTIVE", "Szablon jest nieaktywny", emptyList())
        val viewModel = viewModel(ApiResult.Success(templates), updateResult = inactive)
        val messages = collectMessages(viewModel)
        advanceUntilIdle()

        viewModel.openEditForm(rent)
        viewModel.submitForm()
        advanceUntilIdle()

        val form = checkNotNull(viewModel.form.value)
        assertEquals(false, form.inProgress)
        assertEquals(
            UserMessage(UiText.Resource(R.string.templates_update_failed), UiText.Raw("Szablon jest nieaktywny")),
            form.banner,
        )
        assertTrue(messages.isEmpty())
    }

    @Test
    fun `a disabled template closes the confirm, shows the message and reloads`() = runTest {
        val viewModel = viewModel(ApiResult.Success(templates), ApiResult.Success(templates))
        val messages = collectMessages(viewModel)
        advanceUntilIdle()

        viewModel.askDisable(rent)
        viewModel.confirmDisable()
        assertEquals(true, viewModel.disable.value?.inProgress)
        advanceUntilIdle()

        assertEquals(listOf(1), disabled)
        assertNull(viewModel.disable.value)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.templates_disabled))), messages)
        assertEquals(2, loadCalls)
    }

    @Test
    fun `a failed disable closes the confirm and shows the error snackbar`() = runTest {
        val failure = ApiResult.ServerError("EXPENSE_TEMPLATE_NOT_FOUND", "Nie znaleziono szablonu", emptyList())
        val viewModel = viewModel(ApiResult.Success(templates), disableResult = failure)
        val messages = collectMessages(viewModel)
        advanceUntilIdle()

        viewModel.askDisable(rent)
        viewModel.confirmDisable()
        advanceUntilIdle()

        assertNull(viewModel.disable.value)
        assertEquals(
            listOf(UserMessage(UiText.Resource(R.string.templates_disable_failed), UiText.Raw("Nie znaleziono szablonu"))),
            messages,
        )
        assertEquals(1, loadCalls)
    }
}
