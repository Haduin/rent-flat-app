package pl.chodan.mieszkania.push

import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.state.UiText

class PaymentNotificationsTest {

    private val data = mapOf(
        "type" to "PAYMENT_CONFIRMED",
        "paymentId" to "42",
        "tenantName" to "Jan Kowalski",
        "amount" to "1500.00",
        "apartmentName" to "Długa 5",
        "roomName" to "Pokój 2",
        "month" to "2026-11",
    )

    private val push = PaymentConfirmedPush(
        paymentId = 42,
        tenantName = "Jan Kowalski",
        amount = 1500.0,
        instalmentAmount = null,
        apartmentName = "Długa 5",
        roomName = "Pokój 2",
        month = YearMonth.of(2026, 11),
    )

    @Test
    fun `a confirmed payment shows tenant, amount, apartment and month`() {
        assertEquals(
            UiText.Resource(
                R.string.notifications_payment_body,
                listOf("Jan Kowalski", formatPln(1500.0), "Długa 5", "listopad 2026"),
            ),
            paymentConfirmedBody(checkNotNull(parsePaymentConfirmed(data))),
        )
    }

    @Test
    fun `a payment completed by a split shows the instalment and the total`() {
        val split = checkNotNull(parsePaymentConfirmed(data + ("instalmentAmount" to "450.00")))

        assertEquals(
            UiText.Resource(
                R.string.notifications_payment_split_body,
                listOf("Jan Kowalski", formatPln(450.0), formatPln(1500.0), "Długa 5", "listopad 2026"),
            ),
            paymentConfirmedBody(split),
        )
    }

    @Test
    fun `a payment without an apartment is located by its room`() {
        val withoutApartment = checkNotNull(parsePaymentConfirmed(data - "apartmentName"))

        assertEquals(
            UiText.Resource(
                R.string.notifications_payment_body,
                listOf("Jan Kowalski", formatPln(1500.0), "Pokój 2", "listopad 2026"),
            ),
            paymentConfirmedBody(withoutApartment),
        )
    }

    @Test
    fun `any plain decimal amount parses, another type or incomplete data does not`() {
        listOf("1500", "1500.0", "1500.00").forEach { amount ->
            assertEquals(amount, push, parsePaymentConfirmed(data + ("amount" to amount)))
        }

        assertNull(parsePaymentConfirmed(data + ("type" to "CONTRACT_ENDED")))
        listOf("type", "paymentId", "tenantName", "amount", "roomName", "month").forEach { key ->
            assertNull(key, parsePaymentConfirmed(data - key))
        }
        listOf("amount" to "NaN", "instalmentAmount" to "abc", "month" to "2026-13").forEach { malformed ->
            assertNull(malformed.first, parsePaymentConfirmed(data + malformed))
        }
    }
}
