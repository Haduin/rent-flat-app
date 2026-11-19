package pl.chodan.mieszkania.apartments

import pl.chodan.mieszkania.api.models.ApartmentWithRooms

/** Relies only on rooms being nested inside their apartment; `RoomDetails.apartmentId` is never read. */
fun ApartmentWithRooms.toApartmentItem(): ApartmentItem = ApartmentItem(
    id = apartmentId,
    name = apartmentName,
    rooms = rooms.map { it.roomName },
)
