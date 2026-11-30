package pl.chodan.mieszkania.ui.format

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

private const val ISO_DATE_LENGTH = 10
private const val NO_DATE = "—"
private val PL_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

/** "2026-08-01" → "01.08.2026"; "—" when missing, the raw value when malformed. */
fun formatDatePl(iso: String?): String {
    if (iso.isNullOrEmpty()) return NO_DATE
    return parseIsoDate(iso)?.format(PL_DATE) ?: iso
}

fun parseIsoDate(iso: String?): LocalDate? {
    if (iso.isNullOrEmpty()) return null
    return try {
        LocalDate.parse(iso.take(ISO_DATE_LENGTH))
    } catch (_: DateTimeParseException) {
        null
    }
}

fun toIso(date: LocalDate): String = date.format(DateTimeFormatter.ISO_LOCAL_DATE)

// The M3 DatePicker selects UTC midnight millis, so both directions use UTC; the device zone would shift the day.
fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun pickerMillisToLocalDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
