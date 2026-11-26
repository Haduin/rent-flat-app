package pl.chodan.mieszkania.contracts

import java.time.ZoneOffset
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.ContractHistoryDTO
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.state.UiText

class ContractHistoryDiffTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val rooms = listOf(
        ContractRoom(12, "TEST-android Mieszkanie 2 b", "TEST-android Pok B2"),
        ContractRoom(13, "Wola", "3"),
    )

    private fun events(): List<HistoryEvent> = historyEvents(
        entries = json.decodeFromString<List<ContractHistoryDTO>>(
            checkNotNull(javaClass.getResource("/contract-history-response.json")).readText(),
        ).toHistoryEntries(),
        rooms = rooms,
        zone = ZoneOffset.UTC,
    )

    private fun raw(text: String) = UiText.Raw(text)

    private fun summary(room: String, amount: Double, deposit: Double) =
        UiText.Resource(R.string.contracts_history_summary, listOf(room, formatPln(amount), formatPln(deposit)))

    @Test
    fun `events are listed newest first with the time formatted`() {
        val events = events()

        assertEquals(listOf(5, 4, 3, 2, 1), events.map { it.id })
        assertEquals("20 lis 2026, 10:15", events.last().time)
    }

    @Test
    fun `each change type has its marker, and an unknown one shows raw with the neutral circle`() {
        val markers = events().associate { it.id to it.marker }

        assertEquals(
            HistoryMarker(UiText.Resource(R.string.contracts_history_created), HistoryMarkerTone.Paid, R.drawable.ic_plus),
            markers[1],
        )
        assertEquals(
            HistoryMarker(UiText.Resource(R.string.contracts_history_updated), HistoryMarkerTone.Accent, R.drawable.ic_pencil),
            markers[2],
        )
        assertEquals(
            HistoryMarker(UiText.Resource(R.string.contracts_history_terminated), HistoryMarkerTone.Ended, R.drawable.ic_check),
            markers[4],
        )
        assertEquals(HistoryMarker(raw("RENEWED"), HistoryMarkerTone.Neutral, R.drawable.ic_circle), markers[5])
    }

    @Test
    fun `the diff lists only the changed fields in the web order`() {
        val update = events().first { 2 == it.id }

        assertEquals(
            listOf(
                HistoryDiff(R.string.contracts_rent, raw(formatPln(1000.0)), raw(formatPln(1100.0))),
                HistoryDiff(R.string.contracts_pay_day, raw("10"), raw("12")),
                HistoryDiff(R.string.contracts_room, raw("TEST-android Mieszkanie 2 b · TEST-android Pok B2"), raw("Wola · 3")),
            ),
            update.diffs,
        )
        assertNull(update.summary)
    }

    @Test
    fun `status, termination date and note use their labels, with a blank note and an unknown room as a dash`() {
        val events = events()

        assertEquals(
            listOf(
                HistoryDiff(
                    R.string.contracts_status,
                    UiText.Resource(R.string.contracts_status_active),
                    UiText.Resource(R.string.contracts_status_ended),
                ),
                HistoryDiff(R.string.contracts_termination_date, raw("—"), raw("30.11.2026")),
                HistoryDiff(R.string.contracts_note, raw("—"), raw("Wyprowadzka")),
            ),
            events.first { 4 == it.id }.diffs,
        )
        assertEquals(
            listOf(
                HistoryDiff(R.string.contracts_room, raw("Wola · 3"), raw("—")),
                HistoryDiff(R.string.contracts_note, raw("Wyprowadzka"), raw("—")),
            ),
            events.first { 5 == it.id }.diffs,
        )
    }

    @Test
    fun `the oldest event and one without changes show the room, rent and deposit instead`() {
        val events = events()

        val unchanged = events.first { 3 == it.id }
        assertEquals(emptyList<HistoryDiff>(), unchanged.diffs)
        assertEquals(summary("Wola · 3", 1100.0, 500.0), unchanged.summary)
        assertEquals(
            summary("TEST-android Mieszkanie 2 b · TEST-android Pok B2", 1000.0, 500.0),
            events.first { 1 == it.id }.summary,
        )
    }
}
