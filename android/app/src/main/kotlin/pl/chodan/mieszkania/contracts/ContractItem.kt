package pl.chodan.mieszkania.contracts

import java.time.LocalDate

internal const val NO_VALUE = "—"

/** A room as contracts show it: "{apartment} · {number}". */
data class ContractRoom(val id: Int, val apartment: String, val number: String) {
    val label: String get() = "$apartment · $number"
}

/** A person without an active contract, offered as the tenant of a new one. */
data class TenantOption(val id: Int, val name: String)

/** UI model of one contract; [status] is the backend's untyped value ("ACTIVE", "TERMINATED"). */
data class ContractItem(
    val id: Int,
    val status: String,
    val expiringSoon: Boolean,
    val alreadyExpired: Boolean,
    val firstName: String?,
    val lastName: String?,
    val room: ContractRoom?,
    val startDate: String?,
    val endDate: String?,
    val terminationDate: String?,
    val payDay: Int?,
    val amount: Double?,
    val deposit: Double?,
    val depositReturned: Boolean,
    val description: String?,
) {
    val isActive: Boolean get() = ACTIVE_STATUS == status

    val tenantName: String
        get() = listOfNotNull(firstName, lastName).filter(String::isNotEmpty).joinToString(" ").ifEmpty { NO_VALUE }

    val roomLabel: String get() = room?.label ?: NO_VALUE
}

data class ContractPeriod(val start: LocalDate, val end: LocalDate)

/** The terms the add and edit forms send; the mapper names [payDay] per endpoint. */
data class ContractTerms(
    val roomId: Int,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val amount: Double,
    val deposit: Double,
    val payDay: Int,
)

data class ContractTermination(
    val contractId: Int,
    val terminationDate: LocalDate,
    val depositReturned: Boolean,
    val positiveCancel: Boolean,
    val description: String?,
)
