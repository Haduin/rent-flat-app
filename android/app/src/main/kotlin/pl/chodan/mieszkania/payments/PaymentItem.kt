package pl.chodan.mieszkania.payments

import java.time.LocalDate
import pl.chodan.mieszkania.ui.components.SettlementStatus

data class PaymentRoom(val apartment: String, val number: String)

/** UI model of one tenant's rent payment for a month; [scopeDate] is that month as "YYYY-MM". */
data class PaymentItem(
    val id: Int,
    val amount: Double,
    val contractAmount: Double,
    val paidAmount: Double,
    val status: SettlementStatus,
    val payerName: String,
    val room: PaymentRoom?,
    val payedDate: String?,
    val scopeDate: String?,
)

/** One partial payment ("rata") already received. */
data class PaymentSplitEntry(val id: Int, val amount: Double, val paymentDate: String)

enum class PaymentAction { Confirm, Split, Edit }

/** What the confirm, split and edit requests all send: the payment, a date and an amount. */
data class PaymentValues(val paymentId: Int, val date: LocalDate, val amount: Double)
