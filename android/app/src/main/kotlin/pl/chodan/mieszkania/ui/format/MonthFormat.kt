package pl.chodan.mieszkania.ui.format

import java.time.Month
import java.time.YearMonth
import java.time.format.DateTimeParseException

private const val API_MONTH_LENGTH = 7

// Fixed Polish names, so labels don't follow the device language and JVM tests need no resources.
private val MONTH_NAMES = listOf(
    "styczeń", "luty", "marzec", "kwiecień", "maj", "czerwiec",
    "lipiec", "sierpień", "wrzesień", "październik", "listopad", "grudzień",
)
private val SHORT_MONTH_NAMES = listOf("Sty", "Lut", "Mar", "Kwi", "Maj", "Cze", "Lip", "Sie", "Wrz", "Paź", "Lis", "Gru")

/** "listopad 2026". */
fun monthLabel(month: YearMonth): String = "${MONTH_NAMES[month.monthValue - 1]} ${month.year}"

/** "2026-11", the month format of the API's query parameters. */
fun toApiMonth(month: YearMonth): String = month.toString()

/** The label of a payment's "YYYY-MM" scope, or empty when missing or malformed. */
fun scopeMonthLabel(scopeDate: String?): String {
    if (scopeDate.isNullOrEmpty()) return ""
    return try {
        monthLabel(YearMonth.parse(scopeDate.take(API_MONTH_LENGTH)))
    } catch (_: DateTimeParseException) {
        ""
    }
}

/** "Lis": the month picker grid name. */
fun shortMonthLabel(month: Month): String = SHORT_MONTH_NAMES[month.value - 1]
