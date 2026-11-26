package pl.chodan.mieszkania.payments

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
import org.junit.Assert.assertFalse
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

class PaymentsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val authRepository = FakeAuthRepository()
    private val clock = Clock.fixed(Instant.parse("2026-11-24T10:00:00Z"), ZoneOffset.UTC)
    private val november = YearMonth.of(2026, 11)
    private val october = YearMonth.of(2026, 10)

    private val pending =
        PaymentItem(22, 1200.0, 1200.0, 0.0, SettlementStatus.PENDING, "Jan Kowalski", PaymentRoom("Mokotów", "2"), null, "2026-11")
    private val paid = PaymentItem(21, 1500.0, 1500.0, 1500.0, SettlementStatus.PAID, "Anna Nowak", null, "2026-11-05", "2026-11")
    private val splits = listOf(PaymentSplitEntry(1, 500.0, "2026-11-02"))

    private val loadedMonths = mutableListOf<YearMonth>()
    private val generatedMonths = mutableListOf<YearMonth>()
    private val confirmed = mutableListOf<PaymentValues>()
    private val split = mutableListOf<PaymentValues>()
    private val edited = mutableListOf<PaymentValues>()

    private fun viewModel(
        load: suspend (YearMonth) -> ApiResult<List<PaymentItem>> = { ApiResult.Success(listOf(pending, paid)) },
        generateResult: CompletableDeferred<ApiResult<Unit>> = CompletableDeferred(ApiResult.Success(Unit)),
        splitsResult: ApiResult<List<PaymentSplitEntry>> = ApiResult.Success(splits),
        confirmResult: ApiResult<Unit> = ApiResult.Success(Unit),
        splitResult: ApiResult<Unit> = ApiResult.Success(Unit),
        editResult: ApiResult<Unit> = ApiResult.Success(Unit),
    ) = PaymentsViewModel(
        loadPayments = { month ->
            loadedMonths += month
            load(month)
        },
        generatePayments = { month ->
            generatedMonths += month
            generateResult.await()
        },
        loadPaymentSplits = { splitsResult },
        confirmPayment = { values ->
            confirmed += values
            confirmResult
        },
        splitPayment = { values ->
            split += values
            splitResult
        },
        editPayment = { values ->
            edited += values
            editResult
        },
        authRepository = authRepository,
        clock = clock,
    )

    private fun TestScope.collectMessages(viewModel: PaymentsViewModel): List<UserMessage> =
        mutableListOf<UserMessage>().also { messages ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.messages.toList(messages) }
        }

    @Test
    fun `the first visibility loads with Loading, the same month reloads silently and a new month shows Loading`() = runTest {
        val gate = CompletableDeferred<ApiResult<List<PaymentItem>>>()
        val viewModel = viewModel(load = { month -> if (october == month) gate.await() else ApiResult.Success(listOf(pending)) })

        viewModel.onVisible(november)
        assertEquals(LoadState.Loading, viewModel.state.value)
        advanceUntilIdle()
        viewModel.onVisible(november)
        advanceUntilIdle()
        assertEquals(LoadState.Content(listOf(pending)), viewModel.state.value)

        viewModel.onVisible(october)
        assertEquals(LoadState.Loading, viewModel.state.value)
        gate.complete(ApiResult.Success(listOf(paid)))
        advanceUntilIdle()

        assertEquals(LoadState.Content(listOf(paid)), viewModel.state.value)
        assertEquals(listOf(november, november, october), loadedMonths)
    }

    @Test
    fun `generate runs once for the shown month and then shows the success message`() = runTest {
        val generateResult = CompletableDeferred<ApiResult<Unit>>()
        val viewModel = viewModel(load = { ApiResult.Success(emptyList()) }, generateResult = generateResult)
        val messages = collectMessages(viewModel)
        viewModel.onVisible(october)
        advanceUntilIdle()

        viewModel.generate()
        viewModel.generate()
        advanceUntilIdle()
        assertTrue(viewModel.generating.value)
        generateResult.complete(ApiResult.Success(Unit))
        advanceUntilIdle()

        assertFalse(viewModel.generating.value)
        assertEquals(listOf(october), generatedMonths)
        assertEquals(listOf(UserMessage(UiText.Resource(R.string.payments_generated))), messages)
        assertEquals(listOf(october, october), loadedMonths)
    }

    @Test
    fun `a failed generate shows the error copy with the backend message`() = runTest {
        val failure = ApiResult.ServerError("CONFLICT", "Płatności już istnieją", emptyList())
        val viewModel = viewModel(generateResult = CompletableDeferred(failure))
        val messages = collectMessages(viewModel)
        viewModel.onVisible(november)
        advanceUntilIdle()

        viewModel.generate()
        advanceUntilIdle()

        assertEquals(
            listOf(UserMessage(UiText.Resource(R.string.payments_generate_failed), UiText.Raw("Płatności już istnieją"))),
            messages,
        )
        assertEquals(1, loadedMonths.size)
    }

    @Test
    fun `confirm, split and edit each send their values, show their message and reload`() = runTest {
        val viewModel = viewModel()
        val messages = collectMessages(viewModel)
        viewModel.onVisible(november)
        advanceUntilIdle()

        viewModel.openConfirmForm(pending)
        viewModel.submitForm()
        advanceUntilIdle()

        viewModel.openSplitForm(pending)
        advanceUntilIdle()
        assertEquals("700,00", viewModel.form.value?.amount?.value)
        viewModel.submitForm()
        advanceUntilIdle()

        viewModel.openEditForm(paid)
        advanceUntilIdle()
        viewModel.onAmountChange("1400")
        viewModel.submitForm()
        advanceUntilIdle()

        assertEquals(listOf(PaymentValues(22, LocalDate.of(2026, 11, 24), 1200.0)), confirmed)
        assertEquals(listOf(PaymentValues(22, LocalDate.of(2026, 11, 24), 700.0)), split)
        assertEquals(listOf(PaymentValues(21, LocalDate.of(2026, 11, 5), 1400.0)), edited)
        assertNull(viewModel.form.value)
        assertEquals(
            listOf(R.string.payments_confirmed, R.string.payments_split_saved, R.string.payments_updated)
                .map { UserMessage(UiText.Resource(it)) },
            messages,
        )
        assertEquals(4, loadedMonths.size)
    }

    @Test
    fun `failed confirm and edit keep the form open with the corrected error copy`() = runTest {
        val failure = ApiResult.ServerError("VALIDATION_FAILED", "Nieprawidłowe dane", listOf("payedAmount: Za duża kwota"))
        val viewModel = viewModel(confirmResult = failure, editResult = ApiResult.NetworkError)
        val messages = collectMessages(viewModel)
        viewModel.onVisible(november)
        advanceUntilIdle()

        viewModel.openConfirmForm(pending)
        viewModel.submitForm()
        advanceUntilIdle()
        val confirmForm = checkNotNull(viewModel.form.value)
        assertEquals(UiText.Raw("Za duża kwota"), confirmForm.amount.visibleError)
        assertEquals(UserMessage(UiText.Resource(R.string.payments_confirm_failed), UiText.Raw("Nieprawidłowe dane")), confirmForm.banner)
        viewModel.dismissForm()

        viewModel.openEditForm(paid)
        advanceUntilIdle()
        viewModel.submitForm()
        advanceUntilIdle()

        assertEquals(UiText.Resource(R.string.payments_update_failed), viewModel.form.value?.banner?.summary)
        assertTrue(messages.isEmpty())
        assertEquals(1, loadedMonths.size)
    }

    @Test
    fun `a splits load failure shows the banner and disables the submit of split and edit`() = runTest {
        val viewModel = viewModel(splitsResult = ApiResult.NetworkError)
        viewModel.onVisible(november)
        advanceUntilIdle()
        val openers = listOf({ viewModel.openSplitForm(pending) }, { viewModel.openEditForm(paid) })

        openers.forEach { open ->
            open()
            advanceUntilIdle()
            val form = checkNotNull(viewModel.form.value)
            assertEquals(UiText.Resource(R.string.payments_splits_load_failed), form.banner?.summary)
            assertFalse(form.submitEnabled)
            viewModel.submitForm()
            advanceUntilIdle()
            viewModel.dismissForm()
        }

        assertTrue(split.isEmpty())
        assertTrue(edited.isEmpty())
    }

    @Test
    fun `an overpaid split shows the backend message in the banner`() = runTest {
        val failure = ApiResult.ServerError("PAYMENT_OVERPAID", "Suma wpłat przekracza należność", emptyList())
        val viewModel = viewModel(splitResult = failure)
        viewModel.onVisible(november)
        advanceUntilIdle()

        viewModel.openSplitForm(pending)
        advanceUntilIdle()
        viewModel.submitForm()
        advanceUntilIdle()

        assertEquals(
            UserMessage(UiText.Resource(R.string.payments_split_failed), UiText.Raw("Suma wpłat przekracza należność")),
            viewModel.form.value?.banner,
        )
    }

    @Test
    fun `a new month cancels the pending load of the previous month`() = runTest {
        val gate = CompletableDeferred<ApiResult<List<PaymentItem>>>()
        val viewModel = viewModel(load = { month -> if (october == month) gate.await() else ApiResult.Success(listOf(pending)) })

        viewModel.onVisible(october)
        advanceUntilIdle()
        viewModel.onVisible(november)
        advanceUntilIdle()
        gate.complete(ApiResult.Success(listOf(paid)))
        advanceUntilIdle()

        assertEquals(LoadState.Content(listOf(pending)), viewModel.state.value)
    }
}
