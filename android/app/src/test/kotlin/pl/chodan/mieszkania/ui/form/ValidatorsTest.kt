package pl.chodan.mieszkania.ui.form

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.state.UiText

class ValidatorsTest {

    private val required = UiText.Raw("Pole jest wymagane")
    private val custom = UiText.Raw("Własny komunikat")

    @Test
    fun `requiredText trims, then checks emptiness and length`() {
        assertEquals(required, requiredText("   ", required))
        assertNull(requiredText("  Jan  ", required))
        assertNull(requiredText(" " + "a".repeat(255) + " ", required))
        assertEquals(
            UiText.Resource(R.string.form_text_too_long, listOf(255)),
            requiredText("a".repeat(256), required),
        )
    }

    @Test
    fun `requiredText uses the name-form message when given`() {
        val nameTooLong = UiText.Resource(R.string.form_name_too_long, listOf(255))
        assertEquals(nameTooLong, requiredText("a".repeat(256), required, tooLongMessage = nameTooLong))
    }

    @Test
    fun `requiredDate and dateNotBefore`() {
        val start = LocalDate.of(2026, 1, 10)
        assertEquals(required, requiredDate(null, required))
        assertNull(requiredDate(start, required))
        assertEquals(UiText.Resource(R.string.form_end_date_required), dateNotBefore(null, start, custom))
        assertEquals(custom, dateNotBefore(start.minusDays(1), start, custom))
        assertNull(dateNotBefore(start, start, custom))
        assertNull(dateNotBefore(start.minusDays(1), null, custom))
    }

    @Test
    fun `positive and non-negative amounts`() {
        assertEquals(UiText.Resource(R.string.form_amount_required), positiveAmount(null))
        assertEquals(required, positiveAmount(null, required))
        assertEquals(UiText.Resource(R.string.form_amount_positive), positiveAmount(0.0))
        assertNull(positiveAmount(0.01))
        assertEquals(required, nonNegativeAmount(null, required))
        assertEquals(UiText.Resource(R.string.form_amount_non_negative), nonNegativeAmount(-0.01, required))
        assertNull(nonNegativeAmount(0.0, required))
    }

    @Test
    fun `dayOfMonth checks 1 to max`() {
        assertEquals(UiText.Resource(R.string.form_day_required), dayOfMonth(null))
        assertEquals(UiText.Resource(R.string.form_day_range, listOf(31)), dayOfMonth(0))
        assertEquals(UiText.Resource(R.string.form_day_range, listOf(31)), dayOfMonth(32))
        assertNull(dayOfMonth(31))
        assertEquals(UiText.Resource(R.string.form_day_range, listOf(28)), dayOfMonth(29, max = 28))
        assertNull(dayOfMonth(28, max = 28))
    }

    @Test
    fun `min and max bounds report the screen message and skip a missing amount`() {
        assertEquals(custom, maxAmount(100.01, 100.0, custom))
        assertNull(maxAmount(100.0, 100.0, custom))
        assertEquals(custom, minAmount(49.99, 50.0, custom))
        assertNull(minAmount(50.0, 50.0, custom))
        assertNull(maxAmount(null, 100.0, custom))
        assertNull(minAmount(null, 50.0, custom))
    }

    @Test
    fun `firstFailure reports the first failing rule in web order`() {
        val tooMuch = UiText.Raw("Za dużo")
        val tooLittle = UiText.Raw("Za mało")
        fun validate(amount: Double?) = firstFailure(
            positiveAmount(amount),
            maxAmount(amount, 100.0, tooMuch),
            minAmount(amount, 200.0, tooLittle),
        )
        assertEquals(UiText.Resource(R.string.form_amount_positive), validate(0.0))
        assertEquals(tooMuch, validate(150.0))
        assertEquals(tooLittle, validate(50.0))
    }

    @Test
    fun `field error stays hidden until blur, then editing re-validates`() {
        val validate = { value: String -> requiredText(value, required) }
        val edited = FieldState("").edit("", validate)
        assertNull(edited.visibleError)
        assertFalse(edited.touched)

        val blurred = edited.blur(validate)
        assertTrue(blurred.touched)
        assertEquals(required, blurred.visibleError)

        assertNull(blurred.edit("Jan", validate).visibleError)
        assertEquals(required, blurred.edit("Jan", validate).edit("", validate).visibleError)
    }

    @Test
    fun `submit shows the error of an untouched field`() {
        val validate = { value: String -> requiredText(value, required) }
        assertEquals(required, FieldState("").submit(validate).visibleError)
        assertNull(FieldState("Jan").submit(validate).visibleError)
    }

    @Test
    fun `editing clears the server error`() {
        val validate = { value: String -> requiredText(value, required) }
        val server = UiText.Raw("Nazwa jest zajęta")
        val withServerError = FieldState("Jan").submit(validate).withServerError(server)
        assertEquals(server, withServerError.visibleError)
        assertNull(withServerError.edit("Janek", validate).visibleError)
    }

    @Test
    fun `min and max bounds compare in grosze, so a bound with Double drift still passes`() {
        assertNull(maxAmount(784.11, 1234.56 - 450.45, custom))
        assertNull(minAmount(0.3, 0.1 + 0.2, custom))
        assertEquals(custom, maxAmount(784.12, 1234.56 - 450.45, custom))
        assertEquals(custom, minAmount(0.29, 0.1 + 0.2, custom))
    }
}
