package pl.chodan.mieszkania.contracts

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import java.time.ZoneId
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.format.formatDatePl
import pl.chodan.mieszkania.ui.format.formatDateTime
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.state.UiText

/** One saved version of a contract; [payDay] stays the backend's text, as web shows it. */
data class HistoryEntry(
    val id: Int,
    val changeType: String,
    val changedAt: String,
    val roomId: Int,
    val amount: Double,
    val deposit: Double,
    val startDate: String,
    val endDate: String,
    val status: String,
    val payDay: String,
    val terminationDate: String?,
    val description: String?,
)

enum class HistoryMarkerTone { Paid, Accent, Ended, Neutral }

data class HistoryMarker(val title: UiText, val tone: HistoryMarkerTone, @DrawableRes val icon: Int)

/** "Label: from → to" for one changed field. */
data class HistoryDiff(@StringRes val label: Int, val from: UiText, val to: UiText)

/** A timeline row: its [diffs] against the previous version, or the [summary] when nothing changed (or it is the first). */
data class HistoryEvent(
    val id: Int,
    val marker: HistoryMarker,
    val time: String,
    val diffs: List<HistoryDiff>,
    val summary: UiText?,
)

fun historyMarker(changeType: String): HistoryMarker = when (changeType) {
    "CREATED" -> HistoryMarker(UiText.Resource(R.string.contracts_history_created), HistoryMarkerTone.Paid, R.drawable.ic_plus)
    "UPDATED" -> HistoryMarker(UiText.Resource(R.string.contracts_history_updated), HistoryMarkerTone.Accent, R.drawable.ic_pencil)
    "TERMINATED" ->
        HistoryMarker(UiText.Resource(R.string.contracts_history_terminated), HistoryMarkerTone.Ended, R.drawable.ic_check)
    else -> HistoryMarker(UiText.Raw(changeType), HistoryMarkerTone.Neutral, R.drawable.ic_circle)
}

/** The API lists versions oldest first; the timeline shows them newest first, each compared with the one before it. */
fun historyEvents(
    entries: List<HistoryEntry>,
    rooms: List<ContractRoom>,
    zone: ZoneId = ZoneId.systemDefault(),
): List<HistoryEvent> {
    val roomLabels = rooms.associate { it.id to it.label }
    val roomLabel = { id: Int -> roomLabels[id] ?: NO_VALUE }
    val newestFirst = entries.reversed()
    return newestFirst.mapIndexed { index, entry ->
        val diffs = newestFirst.getOrNull(index + 1)?.let { previous -> historyDiffs(entry, previous, roomLabel) }.orEmpty()
        HistoryEvent(
            id = entry.id,
            marker = historyMarker(entry.changeType),
            time = formatDateTime(entry.changedAt, zone),
            diffs = diffs,
            summary = if (diffs.isEmpty()) historySummary(entry, roomLabel) else null,
        )
    }
}

private fun historyDiffs(current: HistoryEntry, previous: HistoryEntry, roomLabel: (Int) -> String): List<HistoryDiff> =
    listOf(
        diff(R.string.contracts_rent, previous, current) { UiText.Raw(formatPln(it.amount)) },
        diff(R.string.contracts_deposit, previous, current) { UiText.Raw(formatPln(it.deposit)) },
        diff(R.string.contracts_start, previous, current) { UiText.Raw(formatDatePl(it.startDate)) },
        diff(R.string.contracts_end, previous, current) { UiText.Raw(formatDatePl(it.endDate)) },
        diff(R.string.contracts_pay_day, previous, current) { UiText.Raw(it.payDay) },
        diff(R.string.contracts_room, previous, current) { UiText.Raw(roomLabel(it.roomId)) },
        diff(R.string.contracts_status, previous, current) { statusLabel(it.status) },
        diff(R.string.contracts_termination_date, previous, current) { UiText.Raw(formatDatePl(it.terminationDate)) },
        diff(R.string.contracts_note, previous, current) { UiText.Raw(it.description?.takeUnless(String::isBlank) ?: NO_VALUE) },
    ).filter { it.from != it.to }

private fun diff(@StringRes label: Int, previous: HistoryEntry, current: HistoryEntry, value: (HistoryEntry) -> UiText) =
    HistoryDiff(label, value(previous), value(current))

private fun statusLabel(status: String): UiText = when (status) {
    ACTIVE_STATUS -> UiText.Resource(R.string.contracts_status_active)
    TERMINATED_STATUS -> UiText.Resource(R.string.contracts_status_ended)
    else -> UiText.Raw(status)
}

private fun historySummary(entry: HistoryEntry, roomLabel: (Int) -> String): UiText = UiText.Resource(
    R.string.contracts_history_summary,
    listOf(roomLabel(entry.roomId), formatPln(entry.amount), formatPln(entry.deposit)),
)
