package pl.chodan.mieszkania.expenses

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import pl.chodan.mieszkania.MainDispatcherRule
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.auth.FakeAuthRepository
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.components.SettlementStatus
import pl.chodan.mieszkania.ui.state.LoadState
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

class ExpensesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val clock = Clock.fixed(Instant.parse("2026-11-24T10:00:00Z"), ZoneOffset.UTC)
    private val november = YearMonth.of(2026, 11)
    private val october = YearMonth.of(2026, 10)

    private val rent = ExpenseItem(11, CostCategory.OwnerRent, 1234.56, SettlementStatus.PENDING, "2026-11-10", null, "Mokotów", null, null, null, true)
    private val zus = ExpenseItem(13, CostCategory.TaxZus, 400.0, SettlementStatus.LATE, "2026-10-20", null, null, null, null, null, false)

    private val loadedMonths = mutableListOf<YearMonth>()
    private val generatedMonths = mutableListOf<YearMonth>()
    private val created = mutableListOf<Pair<ExpenseValues, CostScopeIds>>()
    private val confirmed = mutableListOf<ExpenseConfirmation>()
    private val updated = mutableListOf<Pair<Int, ExpenseValues>>()
    private val deleted = mutableListOf<Int>()

    private fun viewModel(
        load: suspend (YearMonth) -> ApiResult<List<ExpenseItem>> = { ApiResult.Success(listOf(rent)) },
        generateResult: CompletableDeferred<ApiResult<Unit>> = CompletableDeferred(ApiResult.Success(Unit)),
        createResult: ApiResult<Unit> = ApiResult.Success(Unit),
        updateResult: ApiResult<Unit> = ApiResult.Success(Unit),
        deleteResult: ApiResult<Unit> = ApiResult.Success(Unit),
    ) = ExpensesViewModel(
        loadExpenses = { month ->
            loadedMonths += month
            load(month)
        },
        generateExpenses = { month ->
            generatedMonths += month
            generateResult.await()
        },
        createExpense = { values, scopeIds ->
            created += values to scopeIds
            createResult
        },
        confirmExpense = { confirmation ->
            confirmed += confirmation
            ApiResult.Success(Unit)
        },
        updateExpense = { id, values ->
            updated += id to values
            updateResult
        },
        deleteExpense = { id ->
            deleted += id
            deleteResult
        },
        loadScopeApartments = { ApiResult.Success(emptyList()) },
        authRepository = authRepository,
        clock = clock,
    )

    private fun TestScope.collectMessages(viewModel: ExpensesViewModel): List<UserMessage> =
        mutableListOf<UserMessage>().also { messages ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.messages.toList(messages) }
        }

    @Test
    fun `the first visibility loads with Loading and the same month again reloads silently`() = runTest {
        val gate = CompletableDeferred<ApiResult<List<ExpenseItem>>>()
        var calls = 0
        val viewModel = viewModel(load = { if (0 == calls++) ApiResult.Success(listOf(rent)) else gate.await() })

        viewModel.onVisible(november)
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()
        assertEquals(LoadState.Content(listOf(rent)), viewModel.state.value)

        viewModel.onVisible(november)
        advanceUntilIdle()
        assertEquals(LoadState.Content(listOf(rent)), viewModel.state.value)
        gate.complete(ApiResult.Success(listOf(rent, zus)))
        advanceUntilIdle()

        assertEquals(LoadState.Content(listOf(rent, zus)), viewModel.state.value)
        assertEquals(listOf(november, november), loadedMonths)
    }

    @Test
    fun `a new month shows Loading and cancels the load of the previous month`() = runTest {
        val novemberGate = CompletableDeferred<ApiResult<List<ExpenseItem>>>()
        val viewModel = viewModel(load = { month -> if (november == month) novemberGate.await() else ApiResult.Success(listOf(zus)) })

        viewModel.onVisible(november)
        advanceUntilIdle()
        viewModel.onVisible(october)
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()
        novemberGate.complete(ApiResult.Success(listOf(rent)))
        advanceUntilIdle()

        assertEquals(LoadState.Content(listOf(zus)), viewModel.state.value)
        assertEquals(listOf(november, october), loadedMonths)
    }

    @Test
    fun `generate is busy while running, then shows the success message and reloads the month`() = runTest {
        val generateResult = CompletableDeferred<ApiResult<Unit>>()
        val viewModel = viewModel(generateResult = generateResult)
        val messages = collectMessages(viewModel)
        viewModel.onVisible(october)
        advanceUntilIdle()

        viewModel.generate()
        viewModel.generate()
        advanceUntilIdle()
        assertEquals(true, viewModel.generating.value)
        generateResult.complete(ApiResult.Success(Unit))
        advanceUntilIdle()

        assertEquals(false, viewModel.generating.value)
        assertEquals(listOf(october), generatedMonths)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.expenses_generated))), messages)
        assertEquals(listOf(october, october), loadedMonths)
    }

    @Test
    fun `an already generated month shows the generate error with the backend message`() = runTest {
        val failure = ApiResult.ServerError("EXPENSE_ALREADY_GENERATED", "Koszty za ten miesiąc już wygenerowano", emptyList())
        val viewModel = viewModel(generateResult = CompletableDeferred(failure))
        val messages = collectMessages(viewModel)
        viewModel.onVisible(november)
        advanceUntilIdle()

        viewModel.generate()
        advanceUntilIdle()

        assertEquals(
            listOf(UserMessage(UiText.Resource(R.string.expenses_generate_failed), UiText.Raw("Koszty za ten miesiąc już wygenerowano"))),
            messages,
        )
        assertEquals(false, viewModel.generating.value)
        assertEquals(1, loadedMonths.size)
    }

    @Test
    fun `add, confirm, edit and delete each show their message and reload`() = runTest {
        val viewModel = viewModel()
        val messages = collectMessages(viewModel)
        viewModel.onVisible(october)
        advanceUntilIdle()

        viewModel.openCreateForm()
        advanceUntilIdle()
        assertEquals(LocalDate.of(2026, 10, 1), viewModel.form.value?.dueDate?.value)
        viewModel.onCategorySelect(CostCategory.TaxPit)
        viewModel.onAmountChange("300")
        viewModel.submitForm()
        advanceUntilIdle()

        viewModel.openConfirmForm(rent)
        viewModel.submitConfirm()
        advanceUntilIdle()

        viewModel.openEditForm(rent)
        viewModel.onAmountChange("1300")
        viewModel.submitForm()
        advanceUntilIdle()

        viewModel.askDelete(zus)
        viewModel.confirmDelete()
        assertEquals(true, viewModel.delete.value?.inProgress)
        advanceUntilIdle()

        assertEquals(listOf(ExpenseValues(CostCategory.TaxPit, 300.0, LocalDate.of(2026, 10, 1), null, null) to CostScopeIds(null, null)), created)
        assertEquals(listOf(ExpenseConfirmation(11, LocalDate.of(2026, 11, 24), 1234.56)), confirmed)
        assertEquals(listOf(11 to ExpenseValues(CostCategory.OwnerRent, 1300.0, LocalDate.of(2026, 11, 10), null, null)), updated)
        assertEquals(listOf(13), deleted)
        assertNull(viewModel.form.value)
        assertNull(viewModel.confirmForm.value)
        assertNull(viewModel.delete.value)
        assertEquals(
            listOf(R.string.expenses_created, R.string.expenses_confirmed, R.string.expenses_updated, R.string.expenses_deleted)
                .map { UserMessage(UiText.Resource(it)) },
            messages,
        )
        assertEquals(5, loadedMonths.size)
    }

    @Test
    fun `a failed delete closes the confirm and shows the delete error without reloading`() = runTest {
        val failure = ApiResult.ServerError("INTERNAL_ERROR", "Błąd serwera", emptyList())
        val viewModel = viewModel(deleteResult = failure)
        val messages = collectMessages(viewModel)
        viewModel.onVisible(october)
        advanceUntilIdle()

        viewModel.askDelete(zus)
        viewModel.confirmDelete()
        advanceUntilIdle()

        assertEquals(listOf(13), deleted)
        assertNull(viewModel.delete.value)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.expenses_delete_failed), UiText.Raw("Błąd serwera"))), messages)
        assertEquals(1, loadedMonths.size)
    }

    @Test
    fun `a failed add keeps the form open with the mapped field error and the banner`() = runTest {
        val failure = ApiResult.ServerError("VALIDATION_FAILED", "Nieprawidłowe dane", listOf("amount: Kwota poza zakresem"))
        val viewModel = viewModel(createResult = failure)
        val messages = collectMessages(viewModel)
        viewModel.onVisible(november)
        advanceUntilIdle()

        viewModel.openCreateForm()
        viewModel.onCategorySelect(CostCategory.Other)
        viewModel.onAmountChange("10")
        viewModel.submitForm()
        advanceUntilIdle()

        val form = checkNotNull(viewModel.form.value)
        assertEquals(false, form.inProgress)
        assertEquals(UiText.Raw("Kwota poza zakresem"), form.amount.visibleError)
        assertEquals(UserMessage(UiText.Resource(R.string.expenses_create_failed), UiText.Raw("Nieprawidłowe dane")), form.banner)
        assertTrue(messages.isEmpty())
        assertEquals(1, loadedMonths.size)
    }

    @Test
    fun `an edit rejected as already generated shows the backend message in the banner`() = runTest {
        val failure = ApiResult.ServerError("EXPENSE_ALREADY_GENERATED", "Koszt z szablonu już istnieje w tym miesiącu", emptyList())
        val viewModel = viewModel(updateResult = failure)
        viewModel.onVisible(november)
        advanceUntilIdle()

        viewModel.openEditForm(rent)
        viewModel.submitForm()
        advanceUntilIdle()

        assertEquals(
            UserMessage(UiText.Resource(R.string.expenses_update_failed), UiText.Raw("Koszt z szablonu już istnieje w tym miesiącu")),
            viewModel.form.value?.banner,
        )
    }
}
