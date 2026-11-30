package pl.chodan.mieszkania.payments

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.SettlementStatus
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

class PaymentFormsTest {

    private val today = LocalDate.of(2026, 11, 24)
    private val pending = PaymentItem(
        id = 22,
        amount = 1200.0,
        contractAmount = 1500.0,
        paidAmount = 0.0,
        status = SettlementStatus.PENDING,
        payerName = "Jan Kowalski",
        room = PaymentRoom("Mokotów", "2"),
        payedDate = null,
        scopeDate = "2026-11",
    )
    private val paid = pending.copy(status = SettlementStatus.PAID, paidAmount = 1200.0, payedDate = "2026-11-05")
    private val splits = listOf(PaymentSplitEntry(1, 300.0, "2026-11-02"), PaymentSplitEntry(2, 200.0, "2026-11-09"))

    private fun amountError(form: PaymentFormState, text: String): UiText? =
        form.editAmount(text).blur(PaymentField.Amount).amount.visibleError

    @Test
    fun `the default payment date is today in the current month or without a scope, else the first of the scope month`() {
        assertEquals(today, defaultPaymentDate("2026-11", today))
        assertEquals(today, defaultPaymentDate(null, today))
        assertEquals(LocalDate.of(2026, 9, 1), defaultPaymentDate("2026-09", today))
    }

    @Test
    fun `confirm opens with the default date and the amount, and needs a date and a positive amount`() {
        val form = paymentForm(PaymentFormKind.Confirm, pending.copy(scopeDate = "2026-10"), today)

        assertEquals(LocalDate.of(2026, 10, 1), form.date.value)
        assertEquals("1200,00", form.amount.value)
        assertTrue(form.submitEnabled)
        assertEquals(
            UiText.Resource(R.string.payments_date_required),
            form.editDate(null).blur(PaymentField.Date).date.visibleError,
        )
        assertEquals(UiText.Resource(R.string.form_amount_positive), amountError(form, "0"))
        assertEquals(UiText.Resource(R.string.form_amount_required), amountError(form, ""))
        assertEquals(PaymentValues(22, LocalDate.of(2026, 10, 1), 1200.0), form.toRequest())
    }

    @Test
    fun `split derives paid and remaining from the splits, defaults to the remaining amount and caps it`() {
        val opened = paymentForm(PaymentFormKind.Split, pending, today)
        assertEquals("", opened.amount.value)
        assertFalse(opened.submitEnabled)
        assertNull(opened.toRequest())

        val form = opened.withSplits(splits)

        assertEquals(500.0, form.paid, 0.001)
        assertEquals(700.0, form.remaining, 0.001)
        assertEquals("700,00", form.amount.value)
        assertTrue(form.submitEnabled)
        assertEquals(UiText.Resource(R.string.payments_split_amount_over, listOf(formatPln(700.0))), amountError(form, "700,01"))
        assertEquals(UiText.Resource(R.string.form_amount_positive), amountError(form, "0"))
        assertEquals(0.0, opened.withSplits(splits + PaymentSplitEntry(3, 900.0, "2026-11-10")).remaining, 0.001)
    }

    @Test
    fun `edit checks the amount due in web order and falls back to the default date without a payed date`() {
        val form = paymentForm(PaymentFormKind.Edit, paid, today).withSplits(splits)

        assertEquals(LocalDate.of(2026, 11, 5), form.date.value)
        assertEquals(today, paymentForm(PaymentFormKind.Edit, paid.copy(payedDate = null), today).date.value)
        assertEquals(UiText.Resource(R.string.payments_amount_due_required), amountError(form, ""))
        assertEquals(UiText.Resource(R.string.form_amount_positive), amountError(form, "0"))
        assertEquals(
            UiText.Resource(R.string.payments_amount_over_contract, listOf(formatPln(1500.0))),
            amountError(form, "1500,01"),
        )
        assertEquals(
            UiText.Resource(R.string.payments_amount_under_paid, listOf(formatPln(500.0))),
            amountError(form, "499,99"),
        )
        assertNull(amountError(form, "1500"))
        assertEquals(PaymentValues(22, LocalDate.of(2026, 11, 5), 1200.0), form.toRequest())
    }

    @Test
    fun `failed splits keep the submit of edit disabled`() {
        val banner = UserMessage(UiText.Resource(R.string.payments_splits_load_failed))
        val failed = paymentForm(PaymentFormKind.Edit, paid, today).splitsFailed(banner)

        assertFalse(failed.submitEnabled)
        assertNull(failed.toRequest())
        assertEquals(banner, failed.banner)
    }

    @Test
    fun `every form maps its own server fields`() {
        assertEquals(
            mapOf("paymentDate" to PaymentField.Date, "payedAmount" to PaymentField.Amount),
            paymentServerFields(PaymentFormKind.Confirm),
        )
        assertEquals(
            mapOf("paymentDate" to PaymentField.Date, "amount" to PaymentField.Amount),
            paymentServerFields(PaymentFormKind.Split),
        )
        assertEquals(
            mapOf("payedDate" to PaymentField.Date, "amount" to PaymentField.Amount),
            paymentServerFields(PaymentFormKind.Edit),
        )
    }

    @Test
    fun `split accepts its own prefilled remainder when the amounts don't add up exactly in Double`() {
        val payment = pending.copy(amount = 1234.56)
        val form = paymentForm(PaymentFormKind.Split, payment, today)
            .withSplits(listOf(PaymentSplitEntry(1, 450.45, "2026-11-02")))

        assertEquals("784,11", form.amount.value)
        assertNull(form.submit().amount.visibleError)
        assertEquals(PaymentValues(22, today, 784.11), form.toRequest())
        assertNull(amountError(form, "784,11"))
        assertEquals(
            UiText.Resource(R.string.payments_split_amount_over, listOf(formatPln(784.11))),
            amountError(form, "784,12"),
        )
    }

    @Test
    fun `edit accepts amounts exactly at the paid and contract bounds`() {
        val form = paymentForm(PaymentFormKind.Edit, paid.copy(contractAmount = 1234.56), today)
            .withSplits(listOf(PaymentSplitEntry(1, 0.1, "2026-11-02"), PaymentSplitEntry(2, 0.2, "2026-11-03")))

        assertEquals(0.3, form.paid, 0.0)
        assertNull(amountError(form, "0,30"))
        assertNull(amountError(form, "1234,56"))
        assertEquals(
            UiText.Resource(R.string.payments_amount_under_paid, listOf(formatPln(0.3))),
            amountError(form, "0,29"),
        )
    }

    @Test
    fun `loaded splits keep an amount the user already entered and check it again`() {
        val typed = paymentForm(PaymentFormKind.Split, pending, today).editAmount("800").blur(PaymentField.Amount)
        assertNull(typed.amount.visibleError)

        val split = typed.withSplits(splits)
        assertEquals("800", split.amount.value)
        assertEquals(UiText.Resource(R.string.payments_split_amount_over, listOf(formatPln(700.0))), split.amount.visibleError)

        val edit = paymentForm(PaymentFormKind.Edit, paid, today).editAmount("400").blur(PaymentField.Amount)
        assertNull(edit.amount.visibleError)
        assertEquals(
            UiText.Resource(R.string.payments_amount_under_paid, listOf(formatPln(500.0))),
            edit.withSplits(splits).amount.visibleError,
        )
    }

    @Test
    fun `split prefills the remaining amount after splits load even when the empty amount was touched`() {
        val touched = paymentForm(PaymentFormKind.Split, pending, today).blur(PaymentField.Amount)
        assertTrue(touched.amount.touched)

        val form = touched.withSplits(splits)

        assertEquals("700,00", form.amount.value)
        assertNull(form.amount.visibleError)
        assertEquals(PaymentValues(22, today, 700.0), form.toRequest())
    }
}
