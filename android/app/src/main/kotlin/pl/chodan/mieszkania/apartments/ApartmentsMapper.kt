package pl.chodan.mieszkania.apartments

import pl.chodan.mieszkania.api.models.ApartmentWithRooms
import pl.chodan.mieszkania.api.models.ContractDTO
import pl.chodan.mieszkania.ui.components.BadgeTone

private const val ACTIVE_CONTRACT = "ACTIVE"
private const val OCCUPANCY_HEALTHY_RATIO = 0.7

/** Occupancy comes from the active contracts, as on web; rooms are matched by id, never by name. */
fun toApartmentItems(apartments: List<ApartmentWithRooms>, contracts: List<ContractDTO>): List<ApartmentItem> {
    val occupants = occupantsByRoomId(contracts)
    return apartments.map { apartment ->
        val rooms = apartment.rooms.map { RoomItem(id = it.roomId, name = it.roomName, occupant = occupants[it.roomId]) }
        val occupied = rooms.mapNotNull { it.occupant }
        ApartmentItem(
            id = apartment.apartmentId,
            name = apartment.apartmentName,
            rooms = rooms,
            occupiedCount = occupied.size,
            totalRent = occupied.sumOf { it.rent ?: 0.0 },
        )
    }
}

private fun occupantsByRoomId(contracts: List<ContractDTO>): Map<Int, RoomOccupant> = contracts
    .filter { ACTIVE_CONTRACT == it.status }
    .mapNotNull { contract ->
        contract.room?.let { room ->
            val tenantName = "${contract.person?.firstName.orEmpty()} ${contract.person?.lastName.orEmpty()}".trim()
            room.id to RoomOccupant(tenantName = tenantName, rent = contract.amount)
        }
    }
    .toMap()

fun occupancyTone(occupied: Int, rooms: Int): BadgeTone = when {
    0 == rooms -> BadgeTone.Neutral
    OCCUPANCY_HEALTHY_RATIO <= occupied.toDouble() / rooms -> BadgeTone.Success
    else -> BadgeTone.Warning
}
