package pl.chodan.mieszkania.ui.components

import androidx.annotation.StringRes
import pl.chodan.mieszkania.R

/** One status set for rent and cost payments. Declared in the list order, so `sortedBy { it.status }` puts late items first. */
enum class SettlementStatus(@param:StringRes val label: Int, val tone: BadgeTone) {
    LATE(R.string.common_payment_status_late, BadgeTone.Danger),
    PARTIALLY_PAID(R.string.common_payment_status_partially_paid, BadgeTone.Warning),
    PENDING(R.string.common_payment_status_pending, BadgeTone.Warning),
    PAID(R.string.common_payment_status_paid, BadgeTone.Success),
    CANCELLED(R.string.common_payment_status_cancelled, BadgeTone.Neutral),
}

/** [paidAmount] is the amount already received; when absent, only a PAID item counts as settled. */
data class SettlementItem(
    val amount: Double,
    val status: SettlementStatus,
    val paidAmount: Double? = null,
)

data class SettlementTotals(
    val total: Double,
    val settled: Double,
    val outstanding: Double,
    val openCount: Int,
    val lateCount: Int,
)

/** Null for an empty month, which hides the summary; cancelled items count for nothing. */
fun summarizeSettlement(items: List<SettlementItem>): SettlementTotals? {
    if (items.isEmpty()) return null
    val billable = items.filter { SettlementStatus.CANCELLED != it.status }
    val total = billable.sumOf { it.amount }
    val settled = billable.sumOf { it.settledAmount() }
    return SettlementTotals(
        total = total,
        settled = settled,
        outstanding = total - settled,
        openCount = billable.count { SettlementStatus.PAID != it.status },
        lateCount = billable.count { SettlementStatus.LATE == it.status },
    )
}

private fun SettlementItem.settledAmount(): Double = paidAmount ?: if (SettlementStatus.PAID == status) amount else 0.0
