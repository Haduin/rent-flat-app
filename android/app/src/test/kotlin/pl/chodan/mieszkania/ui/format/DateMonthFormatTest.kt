package pl.chodan.mieszkania.ui.format

import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DateMonthFormatTest {

    @Test
    fun `formatDatePl shows dd_MM_yyyy from the first 10 characters`() {
        assertEquals("01.08.2026", formatDatePl("2026-08-01"))
        assertEquals("19.11.2026", formatDatePl("2026-11-19T14:05:00Z"))
    }

    @Test
    fun `formatDatePl gives a dash for null or empty and the raw value when malformed`() {
        assertEquals("—", formatDatePl(null))
        assertEquals("—", formatDatePl(""))
        assertEquals("nie-data", formatDatePl("nie-data"))
    }

    @Test
    fun `parseIsoDate and toIso round trip`() {
        assertEquals(LocalDate.of(2026, 8, 1), parseIsoDate("2026-08-01"))
        assertNull(parseIsoDate(null))
        assertNull(parseIsoDate("2026-13-01"))
        assertEquals("2026-08-01", toIso(LocalDate.of(2026, 8, 1)))
    }

    @Test
    fun `DatePicker millis convert through UTC without a day shift`() {
        val date = LocalDate.of(2026, 3, 29)
        val millis = date.toPickerMillis()
        assertEquals(1_774_742_400_000L, millis)
        assertEquals(date, pickerMillisToLocalDate(millis))
        assertEquals(date, pickerMillisToLocalDate(millis + 23 * 3_600_000L))
    }

    @Test
    fun `month labels, API month and short names`() {
        assertEquals("listopad 2026", monthLabel(YearMonth.of(2026, 11)))
        assertEquals("styczeń 2027", monthLabel(YearMonth.of(2027, 1)))
        assertEquals("2026-03", toApiMonth(YearMonth.of(2026, 3)))
        assertEquals("październik 2026", scopeMonthLabel("2026-10"))
        assertEquals("", scopeMonthLabel(null))
        assertEquals("", scopeMonthLabel("zły"))
        assertEquals(
            listOf("Sty", "Lut", "Mar", "Kwi", "Maj", "Cze", "Lip", "Sie", "Wrz", "Paź", "Lis", "Gru"),
            Month.entries.map(::shortMonthLabel),
        )
    }

    @Test
    fun `formatDateTime converts instants and offsets into the device zone`() {
        val warsaw = ZoneId.of("Europe/Warsaw")
        assertEquals("19 lis 2026, 14:05", formatDateTime("2026-11-19T13:05:00Z", warsaw))
        assertEquals("19 lis 2026, 14:05", formatDateTime("2026-11-19T15:05:00+02:00", warsaw))
    }

    @Test
    fun `formatDateTime keeps a local date-time and returns unparseable values raw`() {
        val warsaw = ZoneId.of("Europe/Warsaw")
        assertEquals("5 maj 2026, 09:30", formatDateTime("2026-05-05T09:30:00", warsaw))
        assertEquals("wczoraj", formatDateTime("wczoraj", warsaw))
    }
}
