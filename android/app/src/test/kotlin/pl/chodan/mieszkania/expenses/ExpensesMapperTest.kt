package pl.chodan.mieszkania.expenses

import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.ExpenseCategory
import pl.chodan.mieszkania.api.models.ExpenseConfirmationDTO
import pl.chodan.mieszkania.api.models.NewOperationalExpenseDTO
import pl.chodan.mieszkania.api.models.OperationalExpenseDTO
import pl.chodan.mieszkania.api.models.PaymentStatus
import pl.chodan.mieszkania.api.models.UpdateOperationalExpenseDTO
import pl.chodan.mieszkania.ui.components.SettlementItem
import pl.chodan.mieszkania.ui.components.SettlementStatus
import pl.chodan.mieszkania.ui.components.summarizeSettlement
import pl.chodan.mieszkania.ui.state.UiText

class ExpensesMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun fixture(): List<ExpenseItem> = json.decodeFromString<List<OperationalExpenseDTO>>(
        checkNotNull(javaClass.getResource("/expenses-response.json")).readText(),
    ).toExpenseItems()

    @Test
    fun `the expenses fixture decodes into expense items in api order`() {
        val expenses = fixture()

        assertEquals(listOf(11, 12, 13, 14), expenses.map { it.id })
        assertEquals(
            ExpenseItem(
                id = 12,
                category = CostCategory.UtilityElectricity,
                amount = 80.0,
                status = SettlementStatus.PAID,
                dueDate = "2026-11-05",
                paidDate = "2026-11-06",
                apartmentName = "Mieszkanie Mokotów",
                roomName = "Pokój 1",
                invoiceNumber = "FV/11/2026",
                description = "Licznik w pokoju",
                fromTemplate = false,
            ),
            expenses[1],
        )
        assertTrue(expenses[0].fromTemplate)
        assertEquals(null, expenses[3].invoiceNumber)
    }

    @Test
    fun `a missing apartment, room or invoice shows a dash and the target joins apartment and room or is general`() {
        val (apartmentOnly, room, general) = fixture()

        assertEquals("-", expensePlace(general.apartmentName))
        assertEquals("-", expensePlace(apartmentOnly.roomName))
        assertEquals("-", expensePlace(general.invoiceNumber))
        assertEquals("Pokój 1", expensePlace(room.roomName))
        assertEquals(UiText.Raw("Mieszkanie Mokotów · Pokój 1"), expenseTarget(room))
        assertEquals(UiText.Raw("Mieszkanie Mokotów"), expenseTarget(apartmentOnly))
        assertEquals(UiText.Resource(R.string.expenses_target_general), expenseTarget(general))
    }

    @Test
    fun `only an expense that is neither paid nor cancelled can be confirmed`() {
        val (pending, paid, cancelled, late) = fixture()

        assertTrue(canConfirmExpense(pending))
        assertTrue(canConfirmExpense(late))
        assertFalse(canConfirmExpense(paid))
        assertFalse(canConfirmExpense(cancelled))
    }

    @Test
    fun `the source is from a template when the expense has a template id, else added by hand`() {
        val (generated, manual) = fixture()

        assertEquals(R.string.expenses_source_template, expenseSource(generated))
        assertEquals(R.string.expenses_source_manual, expenseSource(manual))
    }

    @Test
    fun `settlement items count the amount as settled only when paid`() {
        val items = expenseSettlementItems(fixture())

        assertEquals(SettlementItem(80.0, SettlementStatus.PAID), items[1])
        val totals = checkNotNull(summarizeSettlement(items))
        assertEquals(1234.56 + 80.0 + 55.5, totals.total, 0.001)
        assertEquals(80.0, totals.settled, 0.001)
        assertEquals(2, totals.openCount)
    }

    @Test
    fun `the requests carry the form values in the api shape`() {
        val values = ExpenseValues(CostCategory.UtilityGas, 99.9, LocalDate.of(2026, 11, 3), "FV 1", null)

        assertEquals(
            NewOperationalExpenseDTO(
                insertDate = "2026-11-03",
                amount = 99.9,
                category = ExpenseCategory.UTILITY_GAS,
                status = PaymentStatus.PENDING,
                apartmentId = 1,
                roomId = 3,
                invoiceNumber = "FV 1",
                description = null,
            ),
            values.toNewExpenseDto(CostScopeIds(1, 3)),
        )
        assertEquals(
            UpdateOperationalExpenseDTO(
                id = 12,
                insertDate = "2026-11-03",
                amount = 99.9,
                category = ExpenseCategory.UTILITY_GAS,
                invoiceNumber = "FV 1",
                description = null,
            ),
            values.toUpdateDto(12),
        )
        assertEquals(
            ExpenseConfirmationDTO(expenseId = 11, paidDate = "2026-11-24", payedAmount = 10.0),
            ExpenseConfirmation(11, LocalDate.of(2026, 11, 24), 10.0).toConfirmationDto(),
        )
    }
}
