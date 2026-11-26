package pl.chodan.mieszkania.payments

import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.api.models.PaymentConfirmationDTO
import pl.chodan.mieszkania.api.models.PaymentEdit
import pl.chodan.mieszkania.api.models.PaymentHistoryWithPersonDTO
import pl.chodan.mieszkania.api.models.PaymentSplitDTO
import pl.chodan.mieszkania.api.models.PaymentSplitEntryDTO
import pl.chodan.mieszkania.api.models.PaymentStatus
import pl.chodan.mieszkania.ui.components.SettlementItem
import pl.chodan.mieszkania.ui.components.SettlementStatus
import pl.chodan.mieszkania.ui.components.summarizeSettlement

class PaymentsMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun fixture(): List<PaymentItem> = json.decodeFromString<List<PaymentHistoryWithPersonDTO>>(
        checkNotNull(javaClass.getResource("/payments-response.json")).readText(),
    ).toPaymentItems()

    private fun List<PaymentItem>.byId(id: Int) = first { id == it.id }

    @Test
    fun `the payments fixture decodes into payment items with the api status mapped`() {
        val payments = fixture()

        assertEquals(
            PaymentItem(
                id = 24,
                amount = 1300.0,
                contractAmount = 1300.0,
                paidAmount = 500.0,
                status = SettlementStatus.PARTIALLY_PAID,
                payerName = "Ewa Wiśniewska",
                room = PaymentRoom(apartment = "Wola", number = "3"),
                payedDate = "2026-11-10",
                scopeDate = "2026-11",
            ),
            payments.byId(24),
        )
        assertEquals(SettlementStatus.LATE, payments.byId(23).status)
        assertEquals(null, payments.byId(23).room)
        assertEquals("", payments.byId(25).payerName)
    }

    @Test
    fun `payments are sorted late, partially paid, pending, paid, cancelled, keeping the api order within a status`() {
        assertEquals(listOf(23, 24, 22, 26, 21, 25), fixture().map { it.id })
    }

    @Test
    fun `the actions follow the status as on web`() {
        val payments = fixture()

        assertEquals(listOf(PaymentAction.Confirm, PaymentAction.Split), paymentActions(payments.byId(22)))
        assertEquals(listOf(PaymentAction.Confirm, PaymentAction.Split), paymentActions(payments.byId(23)))
        assertEquals(listOf(PaymentAction.Split), paymentActions(payments.byId(24)))
        assertEquals(listOf(PaymentAction.Edit), paymentActions(payments.byId(21)))
        assertEquals(emptyList<PaymentAction>(), paymentActions(payments.byId(25)))
    }

    @Test
    fun `the room row joins apartment and number, and a missing room or payer shows a dash`() {
        val payments = fixture()

        assertEquals("Mokotów · 1", paymentRoomLabel(payments.byId(21)))
        assertEquals("—", paymentRoomLabel(payments.byId(23)))
        assertEquals("Anna Nowak", paymentPayer(payments.byId(21)))
        assertEquals("—", paymentPayer(payments.byId(25)))
    }

    @Test
    fun `settlement items count the paid amount as settled`() {
        val items = paymentSettlementItems(fixture())

        assertEquals(SettlementItem(1300.0, SettlementStatus.PARTIALLY_PAID, 500.0), items[1])
        val totals = checkNotNull(summarizeSettlement(items))
        assertEquals(1000.0 + 1300.0 + 1200.0 + 800.0 + 1500.0, totals.total, 0.001)
        assertEquals(500.0 + 1500.0, totals.settled, 0.001)
        assertEquals(4, totals.openCount)
        assertEquals(1, totals.lateCount)
    }

    @Test
    fun `splits and the three requests use the api shapes`() {
        val values = PaymentValues(paymentId = 22, date = LocalDate.of(2026, 11, 24), amount = 600.0)

        assertEquals(
            listOf(PaymentSplitEntry(id = 1, amount = 200.0, paymentDate = "2026-11-02")),
            listOf(PaymentSplitEntryDTO(id = 1, paymentId = 22, amount = 200.0, paymentDate = "2026-11-02")).toPaymentSplits(),
        )
        assertEquals(PaymentConfirmationDTO(paymentId = 22, paymentDate = "2026-11-24", payedAmount = 600.0), values.toConfirmationDto())
        assertEquals(PaymentSplitDTO(paymentId = 22, amount = 600.0, paymentDate = "2026-11-24"), values.toSplitDto())
        assertEquals(PaymentEdit(paymentId = 22, amount = 600.0, payedDate = "2026-11-24"), values.toEditDto())
    }

    @Test
    fun `every payment status maps to the settlement status of the same name`() {
        assertEquals(
            SettlementStatus.entries.map { it.name }.toSet(),
            PaymentStatus.entries.map { it.toSettlementStatus().name }.toSet(),
        )
        assertEquals(SettlementStatus.PARTIALLY_PAID, PaymentStatus.PARTIALLY_PAID.toSettlementStatus())
    }
}
