package pl.chodan.mieszkania.contracts

import androidx.annotation.StringRes
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.components.BadgeTone

internal const val ACTIVE_STATUS = "ACTIVE"
internal const val TERMINATED_STATUS = "TERMINATED"

/** One status per contract (web `contract-status.ts`); [urgency] orders the list, most urgent first. */
enum class ContractState(@StringRes val label: Int, val tone: BadgeTone, val urgency: Int) {
    Overdue(R.string.contracts_status_overdue, BadgeTone.Danger, 0),
    ExpiringSoon(R.string.contracts_status_expiring, BadgeTone.Warning, 1),
    Active(R.string.contracts_status_active, BadgeTone.Success, 2),
    Ended(R.string.contracts_status_ended, BadgeTone.Ended, 3),
}

// An active contract past its end date is "Po terminie", not "Aktywna".
fun contractState(contract: ContractItem): ContractState = when {
    !contract.isActive -> ContractState.Ended
    contract.alreadyExpired -> ContractState.Overdue
    contract.expiringSoon -> ContractState.ExpiringSoon
    else -> ContractState.Active
}

/** The segmented filter; [status] null shows every contract. */
enum class ContractSegment(@StringRes val label: Int, val status: String?) {
    Active(R.string.contracts_segment_active, ACTIVE_STATUS),
    Terminated(R.string.contracts_segment_terminated, TERMINATED_STATUS),
    All(R.string.contracts_segment_all, null),
}

/** The search box and segment of web `ContractsPage`, applied with its sort by urgency, then end date. */
data class ContractsFilter(val search: String = "", val segment: ContractSegment = ContractSegment.Active) {
    private val needle: String get() = search.trim().lowercase()

    fun apply(contracts: List<ContractItem>): List<ContractItem> = contracts
        .filter { null == segment.status || segment.status == it.status }
        .sortedWith(compareBy({ contractState(it).urgency }, { it.endDate.orEmpty() }))
        .filter(::matches)

    @get:StringRes
    val emptyText: Int get() = if (needle.isEmpty()) R.string.contracts_empty else R.string.contracts_empty_search

    private fun matches(contract: ContractItem): Boolean = needle.isEmpty() ||
        listOf(contract.firstName, contract.lastName, contract.room?.apartment, contract.room?.number)
            .joinToString(" ") { it.orEmpty() }
            .lowercase()
            .contains(needle)
}
