package pl.chodan.mieszkania.payments

import pl.chodan.mieszkania.api.models.PaymentConfirmationDTO
import pl.chodan.mieszkania.api.models.PaymentEdit
import pl.chodan.mieszkania.api.models.PaymentHistoryWithPersonDTO
import pl.chodan.mieszkania.api.models.PaymentSplitDTO
import pl.chodan.mieszkania.api.models.PaymentSplitEntryDTO
import pl.chodan.mieszkania.api.models.PaymentStatus
import pl.chodan.mieszkania.ui.components.SettlementItem
import pl.chodan.mieszkania.ui.components.SettlementStatus
import pl.chodan.mieszkania.ui.format.toIso

private const val NO_VALUE = "—"
private const val ROOM_SEPARATOR = " · "

/** Rent payments and costs share the api's PaymentStatus; the expenses mapper uses this mapping too. */
fun PaymentStatus.toSettlementStatus(): SettlementStatus = when (this) {
    PaymentStatus.PENDING -> SettlementStatus.PENDING
    PaymentStatus.PAID -> SettlementStatus.PAID
    PaymentStatus.LATE -> SettlementStatus.LATE
    PaymentStatus.CANCELLED -> SettlementStatus.CANCELLED
    PaymentStatus.PARTIALLY_PAID -> SettlementStatus.PARTIALLY_PAID
}

/** Sorted so who still owes comes first (late, partial, pending, paid, cancelled); the api order stays within a status. */
fun List<PaymentHistoryWithPersonDTO>.toPaymentItems(): List<PaymentItem> = map {
    PaymentItem(
        id = it.id,
        amount = it.amount,
        contractAmount = it.contractAmount,
        paidAmount = it.paidAmount,
        status = it.status.toSettlementStatus(),
        payerName = listOfNotNull(it.person?.firstName, it.person?.lastName).filter(String::isNotEmpty).joinToString(" "),
        room = it.room?.let { room -> PaymentRoom(apartment = room.apartment, number = room.number) },
        payedDate = it.payedDate,
        scopeDate = it.scopeDate,
    )
}.sortedBy { it.status }

fun List<PaymentSplitEntryDTO>.toPaymentSplits(): List<PaymentSplitEntry> =
    map { PaymentSplitEntry(id = it.id, amount = it.amount, paymentDate = it.paymentDate) }

/**
 * As on web: an open payment is split, and confirmed in one go unless it is already partially paid (so the
 * instalment history stays complete); only a paid one is edited, and a cancelled one has no actions.
 */
fun paymentActions(payment: PaymentItem): List<PaymentAction> = when (payment.status) {
    SettlementStatus.LATE, SettlementStatus.PENDING -> listOf(PaymentAction.Confirm, PaymentAction.Split)
    SettlementStatus.PARTIALLY_PAID -> listOf(PaymentAction.Split)
    SettlementStatus.PAID -> listOf(PaymentAction.Edit)
    SettlementStatus.CANCELLED -> emptyList()
}

/** The payer in dialog titles, or a dash when the payment has none. */
fun paymentPayer(payment: PaymentItem): String = payment.payerName.ifEmpty { NO_VALUE }

/** The Pokój summary row: "{apartment} · {number}", or a dash without a room. */
fun paymentRoomLabel(payment: PaymentItem): String =
    payment.room?.let { "${it.apartment}$ROOM_SEPARATOR${it.number}" } ?: NO_VALUE

/** A payment can be partly paid, so the received amount counts as settled. */
fun paymentSettlementItems(payments: List<PaymentItem>): List<SettlementItem> =
    payments.map { SettlementItem(it.amount, it.status, it.paidAmount) }

fun PaymentValues.toConfirmationDto() = PaymentConfirmationDTO(paymentId = paymentId, paymentDate = toIso(date), payedAmount = amount)

fun PaymentValues.toSplitDto() = PaymentSplitDTO(paymentId = paymentId, amount = amount, paymentDate = toIso(date))

fun PaymentValues.toEditDto() = PaymentEdit(paymentId = paymentId, amount = amount, payedDate = toIso(date))
