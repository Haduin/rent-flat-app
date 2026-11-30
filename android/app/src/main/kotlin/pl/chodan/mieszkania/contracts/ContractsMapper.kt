package pl.chodan.mieszkania.contracts

import pl.chodan.mieszkania.api.models.ContractDTO
import pl.chodan.mieszkania.api.models.ContractHistoryDTO
import pl.chodan.mieszkania.api.models.DeleteContractDTO
import pl.chodan.mieszkania.api.models.NewContractDTO
import pl.chodan.mieszkania.api.models.PersonDTO
import pl.chodan.mieszkania.api.models.RoomWithApartmentDTO
import pl.chodan.mieszkania.api.models.UpdateContractDetails
import pl.chodan.mieszkania.ui.format.toIso

fun List<ContractDTO>.toContractItems(): List<ContractItem> = map {
    ContractItem(
        id = it.id,
        status = it.status,
        expiringSoon = it.expiringSoon,
        alreadyExpired = it.alreadyExpired,
        firstName = it.person?.firstName,
        lastName = it.person?.lastName,
        room = it.room?.toContractRoom(),
        startDate = it.startDate,
        endDate = it.endDate,
        terminationDate = it.terminationDate,
        payDay = parsePayDay(it.payedTillDayOfMonth),
        amount = it.amount,
        deposit = it.deposit,
        depositReturned = true == it.depositReturned,
        description = it.description,
    )
}

/** The backend sends the pay day as text. */
fun parsePayDay(text: String?): Int? = text?.toIntOrNull()

fun RoomWithApartmentDTO.toContractRoom() = ContractRoom(id = id, apartment = apartment, number = number)

fun List<RoomWithApartmentDTO>.toContractRooms(): List<ContractRoom> = map { it.toContractRoom() }

fun List<PersonDTO>.toTenantOptions(): List<TenantOption> = map { TenantOption(it.id, "${it.firstName} ${it.lastName}") }

fun ContractTerms.toNewContractDto(personId: Int) = NewContractDTO(
    personId = personId,
    roomId = roomId,
    startDate = toIso(startDate),
    endDate = toIso(endDate),
    amount = amount,
    deposit = deposit,
    payedDate = payDay,
)

fun ContractTerms.toUpdateDto(contractId: Int) = UpdateContractDetails(
    contractId = contractId,
    roomId = roomId,
    amount = amount,
    deposit = deposit,
    startDate = toIso(startDate),
    endDate = toIso(endDate),
    payedTillDayOfMonth = payDay.toString(),
)

fun ContractTermination.toDeleteDto() = DeleteContractDTO(
    contractId = contractId,
    terminationDate = toIso(terminationDate),
    depositReturned = depositReturned,
    positiveCancel = positiveCancel,
    description = description,
)

fun List<ContractHistoryDTO>.toHistoryEntries(): List<HistoryEntry> = map {
    HistoryEntry(
        id = it.id,
        changeType = it.changeType,
        changedAt = it.changedAt,
        roomId = it.roomId,
        amount = it.amount,
        deposit = it.deposit,
        startDate = it.startDate,
        endDate = it.endDate,
        status = it.status,
        payDay = it.payedTillDayOfMonth,
        terminationDate = it.terminationDate,
        description = it.description,
    )
}
