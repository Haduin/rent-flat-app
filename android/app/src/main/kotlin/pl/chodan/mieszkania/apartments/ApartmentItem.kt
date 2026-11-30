package pl.chodan.mieszkania.apartments

/** UI model of one apartment; generated API types are mapped into it in [toApartmentItems] and never reach the UI. */
data class ApartmentItem(
    val id: Int,
    val name: String,
    val rooms: List<RoomItem>,
    val occupiedCount: Int,
    val totalRent: Double,
)

/** [occupant] is null for a free room. */
data class RoomItem(val id: Int, val name: String, val occupant: RoomOccupant?)

data class RoomOccupant(val tenantName: String, val rent: Double?)
