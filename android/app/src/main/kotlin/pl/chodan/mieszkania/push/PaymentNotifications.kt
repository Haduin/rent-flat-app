package pl.chodan.mieszkania.push

import java.time.YearMonth
import java.time.format.DateTimeParseException
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.format.monthLabel
import pl.chodan.mieszkania.ui.state.UiText

const val PAYMENTS_CHANNEL_ID = "payments"

/** Extras of the intent a tapped payment notification starts the app with; the month is "yyyy-MM". */
const val EXTRA_OPEN_PAYMENTS = "pl.chodan.mieszkania.extra.OPEN_PAYMENTS"
const val EXTRA_MONTH = "month"

private const val TYPE_PAYMENT_CONFIRMED = "PAYMENT_CONFIRMED"
private val PLAIN_DECIMAL = Regex("""\d+(\.\d+)?""")

/** [amount] is the whole payment; [instalmentAmount] is set when a partial payment completed it. */
data class PaymentConfirmedPush(
    val paymentId: Int,
    val tenantName: String,
    val amount: Double,
    val instalmentAmount: Double?,
    val apartmentName: String?,
    val roomName: String,
    val month: YearMonth,
)

/** Null when the data is of another type, incomplete or malformed. */
fun parsePaymentConfirmed(data: Map<String, String>): PaymentConfirmedPush? {
    if (TYPE_PAYMENT_CONFIRMED != data["type"]) return null
    val instalment = data["instalmentAmount"]
    return PaymentConfirmedPush(
        paymentId = data["paymentId"]?.toIntOrNull() ?: return null,
        tenantName = data["tenantName"] ?: return null,
        amount = data["amount"]?.let(::parseAmount) ?: return null,
        instalmentAmount = instalment?.let { parseAmount(it) ?: return null },
        apartmentName = data["apartmentName"],
        roomName = data["roomName"] ?: return null,
        month = data["month"]?.let(::parseMonth) ?: return null,
    )
}

fun paymentConfirmedBody(push: PaymentConfirmedPush): UiText.Resource {
    val place = push.apartmentName ?: push.roomName
    val month = monthLabel(push.month)
    val total = formatPln(push.amount)
    return if (null == push.instalmentAmount) {
        UiText.Resource(R.string.notifications_payment_body, listOf(push.tenantName, total, place, month))
    } else {
        UiText.Resource(
            R.string.notifications_payment_split_body,
            listOf(push.tenantName, formatPln(push.instalmentAmount), total, place, month),
        )
    }
}

private fun parseAmount(text: String): Double? = text.takeIf(PLAIN_DECIMAL::matches)?.toDouble()

/** Null when [text] is not a "yyyy-MM" month. */
fun parseMonth(text: String): YearMonth? = try {
    YearMonth.parse(text)
} catch (_: DateTimeParseException) {
    null
}
