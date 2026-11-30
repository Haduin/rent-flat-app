package pl.chodan.mieszkania.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettlementSummaryTest {

    @Test
    fun `cancelled items are left out of every figure`() {
        val totals = summarize(
            SettlementItem(amount = 100.0, status = SettlementStatus.PENDING),
            SettlementItem(amount = 900.0, status = SettlementStatus.CANCELLED),
        )

        assertEquals(100.0, totals.total, DELTA)
        assertEquals(1, totals.openCount)
    }

    @Test
    fun `outstanding is the total minus the settled amount`() {
        val totals = summarize(
            SettlementItem(amount = 1500.0, status = SettlementStatus.PAID),
            SettlementItem(amount = 800.0, status = SettlementStatus.PENDING),
        )

        assertEquals(2300.0, totals.total, DELTA)
        assertEquals(1500.0, totals.settled, DELTA)
        assertEquals(800.0, totals.outstanding, DELTA)
    }

    @Test
    fun `open counts every item not paid and late counts only late items`() {
        val totals = summarize(
            SettlementItem(amount = 10.0, status = SettlementStatus.PAID),
            SettlementItem(amount = 10.0, status = SettlementStatus.PENDING),
            SettlementItem(amount = 10.0, status = SettlementStatus.PARTIALLY_PAID),
            SettlementItem(amount = 10.0, status = SettlementStatus.LATE),
            SettlementItem(amount = 10.0, status = SettlementStatus.LATE),
        )

        assertEquals(4, totals.openCount)
        assertEquals(2, totals.lateCount)
    }

    @Test
    fun `a paid amount counts as settled whatever the status`() {
        val totals = summarize(
            SettlementItem(amount = 1000.0, status = SettlementStatus.PARTIALLY_PAID, paidAmount = 400.0),
            SettlementItem(amount = 500.0, status = SettlementStatus.PENDING, paidAmount = 0.0),
        )

        assertEquals(400.0, totals.settled, DELTA)
        assertEquals(1100.0, totals.outstanding, DELTA)
    }

    @Test
    fun `without a paid amount only paid items count as settled`() {
        val totals = summarize(
            SettlementItem(amount = 300.0, status = SettlementStatus.PAID),
            SettlementItem(amount = 200.0, status = SettlementStatus.LATE),
        )

        assertEquals(300.0, totals.settled, DELTA)
    }

    @Test
    fun `an empty list hides the summary`() {
        assertNull(summarizeSettlement(emptyList()))
    }

    @Test
    fun `a list of only cancelled items still shows a zero summary`() {
        val totals = summarize(SettlementItem(amount = 100.0, status = SettlementStatus.CANCELLED))

        assertEquals(0.0, totals.total, DELTA)
        assertEquals(0, totals.openCount)
    }

    private fun summarize(vararg items: SettlementItem): SettlementTotals =
        checkNotNull(summarizeSettlement(items.toList())) { "a non-empty list must give a summary" }

    private companion object {
        const val DELTA = 0.001
    }
}
