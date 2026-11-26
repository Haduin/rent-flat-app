package pl.chodan.mieszkania.ui.format

import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.util.Locale

/**
 * "19 lis 2026, 14:05" (web `toLocaleString("pl-PL", medium/short)`). An instant or offset date-time is shown in
 * [zone]; a local date-time as is; anything else raw.
 */
fun formatDateTime(value: String, zone: ZoneId = ZoneId.systemDefault()): String {
    val dateTime = parseInstantInZone(value, zone) ?: parseLocalDateTime(value) ?: return value
    val shortMonth = shortMonthLabel(dateTime.month).lowercase()
    return "%d %s %d, %02d:%02d".format(
        Locale.ROOT,
        dateTime.dayOfMonth,
        shortMonth,
        dateTime.year,
        dateTime.hour,
        dateTime.minute,
    )
}

private fun parseInstantInZone(value: String, zone: ZoneId): LocalDateTime? = try {
    OffsetDateTime.parse(value).atZoneSameInstant(zone).toLocalDateTime()
} catch (_: DateTimeParseException) {
    null
}

private fun parseLocalDateTime(value: String): LocalDateTime? = try {
    LocalDateTime.parse(value)
} catch (_: DateTimeParseException) {
    null
}
