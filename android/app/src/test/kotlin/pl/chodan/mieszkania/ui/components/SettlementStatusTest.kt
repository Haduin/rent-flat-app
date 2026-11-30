package pl.chodan.mieszkania.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.R

class SettlementStatusTest {

    @Test
    fun `every status has the web label`() {
        assertEquals(R.string.common_payment_status_pending, SettlementStatus.PENDING.label)
        assertEquals(R.string.common_payment_status_paid, SettlementStatus.PAID.label)
        assertEquals(R.string.common_payment_status_late, SettlementStatus.LATE.label)
        assertEquals(R.string.common_payment_status_cancelled, SettlementStatus.CANCELLED.label)
        assertEquals(R.string.common_payment_status_partially_paid, SettlementStatus.PARTIALLY_PAID.label)
    }

    @Test
    fun `every status has the web badge tone`() {
        assertEquals(BadgeTone.Warning, SettlementStatus.PENDING.tone)
        assertEquals(BadgeTone.Success, SettlementStatus.PAID.tone)
        assertEquals(BadgeTone.Danger, SettlementStatus.LATE.tone)
        assertEquals(BadgeTone.Neutral, SettlementStatus.CANCELLED.tone)
        assertEquals(BadgeTone.Warning, SettlementStatus.PARTIALLY_PAID.tone)
    }

    @Test
    fun `sorting by status puts late first and cancelled last`() {
        val sorted = listOf(
            SettlementStatus.PAID,
            SettlementStatus.CANCELLED,
            SettlementStatus.PENDING,
            SettlementStatus.LATE,
            SettlementStatus.PARTIALLY_PAID,
        ).sorted()

        assertEquals(
            listOf(
                SettlementStatus.LATE,
                SettlementStatus.PARTIALLY_PAID,
                SettlementStatus.PENDING,
                SettlementStatus.PAID,
                SettlementStatus.CANCELLED,
            ),
            sorted,
        )
    }

    @Test
    fun `sorting by status keeps the original order within one status`() {
        val items = listOf("a" to SettlementStatus.PAID, "b" to SettlementStatus.LATE, "c" to SettlementStatus.PAID)

        assertEquals(listOf("b", "a", "c"), items.sortedBy { it.second }.map { it.first })
    }
}
