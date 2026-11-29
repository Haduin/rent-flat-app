package pl.chodan.model.notifications.service

import java.math.BigDecimal
import java.math.RoundingMode

/** Something users are notified about; [data] is the structured payload the client formats. */
interface NotificationEvent {
    val type: String
    val data: Map<String, String>
}

data class PaymentConfirmed(
    val paymentId: Int,
    val tenantName: String,
    val amount: BigDecimal,
    val instalmentAmount: BigDecimal? = null,
    val apartmentName: String?,
    val roomName: String,
    val month: String,
) : NotificationEvent {
    override val type = "PAYMENT_CONFIRMED"

    override val data: Map<String, String>
        get() = buildMap {
            put("type", type)
            put("paymentId", paymentId.toString())
            put("tenantName", tenantName)
            put("amount", amount.toMoneyString())
            instalmentAmount?.let { put("instalmentAmount", it.toMoneyString()) }
            apartmentName?.let { put("apartmentName", it) }
            put("roomName", roomName)
            put("month", month)
        }

    // same scale and rounding as the decimal(10,2) column the amount is stored in
    private fun BigDecimal.toMoneyString() = setScale(2, RoundingMode.HALF_UP).toPlainString()
}
