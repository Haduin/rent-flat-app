package pl.chodan.mieszkania.contracts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.BadgeTone

class ContractStateTest {

    private fun contract(
        id: Int,
        status: String = "ACTIVE",
        expiringSoon: Boolean = false,
        alreadyExpired: Boolean = false,
        firstName: String? = "Jan",
        lastName: String? = "Kowalski",
        room: ContractRoom? = ContractRoom(1, "Chmielna", "Pok 1"),
        endDate: String? = "2026-12-31",
    ) = ContractItem(
        id = id,
        status = status,
        expiringSoon = expiringSoon,
        alreadyExpired = alreadyExpired,
        firstName = firstName,
        lastName = lastName,
        room = room,
        startDate = "2026-01-01",
        endDate = endDate,
        terminationDate = null,
        payDay = 10,
        amount = 1500.0,
        deposit = 1500.0,
        depositReturned = false,
        description = null,
    )

    @Test
    fun `the state gives the web label, tone and urgency, with ended never shown as danger`() {
        val ended = contractState(contract(1, status = "TERMINATED", alreadyExpired = true))
        val overdue = contractState(contract(2, alreadyExpired = true, expiringSoon = true))
        val expiring = contractState(contract(3, expiringSoon = true))
        val active = contractState(contract(4))

        assertEquals(Triple(R.string.contracts_status_ended, BadgeTone.Ended, 3), Triple(ended.label, ended.tone, ended.urgency))
        assertEquals(Triple(R.string.contracts_status_overdue, BadgeTone.Danger, 0), Triple(overdue.label, overdue.tone, overdue.urgency))
        assertEquals(
            Triple(R.string.contracts_status_expiring, BadgeTone.Warning, 1),
            Triple(expiring.label, expiring.tone, expiring.urgency),
        )
        assertEquals(Triple(R.string.contracts_status_active, BadgeTone.Success, 2), Triple(active.label, active.tone, active.urgency))
    }

    @Test
    fun `contracts sort by urgency, then by end date as text with a missing date first`() {
        val contracts = listOf(
            contract(1, endDate = "2026-12-31"),
            contract(2, status = "TERMINATED", endDate = "2020-01-01"),
            contract(3, expiringSoon = true, endDate = "2026-12-01"),
            contract(4, endDate = null),
            contract(5, alreadyExpired = true, endDate = "2026-10-31"),
            contract(6, endDate = "2026-06-30"),
        )

        val all = ContractsFilter(segment = ContractSegment.All).apply(contracts)

        assertEquals(listOf(5, 3, 4, 6, 1, 2), all.map { it.id })
    }

    @Test
    fun `the segments show active by default, then terminated or every contract`() {
        val contracts = listOf(contract(1), contract(2, status = "TERMINATED"), contract(3, status = "ARCHIVED"))

        assertEquals(ContractSegment.Active, ContractsFilter().segment)
        assertEquals(listOf(1), ContractsFilter().apply(contracts).map { it.id })
        assertEquals(listOf(2), ContractsFilter(segment = ContractSegment.Terminated).apply(contracts).map { it.id })
        assertEquals(listOf(1, 2, 3), ContractsFilter(segment = ContractSegment.All).apply(contracts).map { it.id })
    }

    @Test
    fun `the search is trimmed and lower-cased and matches first, last, apartment and number joined`() {
        val contracts = listOf(
            contract(1),
            contract(2, firstName = "Anna", lastName = null, room = ContractRoom(2, "Wola", "3")),
            contract(3, firstName = "Ewa", lastName = "Nowak", room = null),
        )

        fun search(text: String) = ContractsFilter(search = text).apply(contracts).map { it.id }

        assertEquals(listOf(1), search("  KOWALSKI chmielna "))
        assertEquals(listOf(2), search("anna  wola"))
        assertEquals(listOf(2), search("wola 3"))
        assertEquals(listOf(3), search("nowak"))
        assertEquals(listOf(1, 2, 3), search("   "))
    }

    @Test
    fun `the empty text depends on whether a search is typed`() {
        assertEquals(R.string.contracts_empty, ContractsFilter(search = "  ").emptyText)
        assertEquals(R.string.contracts_empty_search, ContractsFilter(search = "x").emptyText)
    }

    @Test
    fun `the pay day text becomes a number, or null when missing or not a number`() {
        assertEquals(10, parsePayDay("10"))
        assertNull(parsePayDay(null))
        assertNull(parsePayDay("abc"))
    }

    @Test
    fun `the tenant name and room label fall back to a dash`() {
        assertEquals("Jan Kowalski", contract(1).tenantName)
        assertEquals("Anna", contract(2, firstName = "Anna", lastName = "").tenantName)
        assertEquals("—", contract(3, firstName = null, lastName = null).tenantName)
        assertEquals("Chmielna · Pok 1", contract(4).roomLabel)
        assertEquals("—", contract(5, room = null).roomLabel)
    }
}
