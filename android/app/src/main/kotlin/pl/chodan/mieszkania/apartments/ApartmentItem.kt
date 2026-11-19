package pl.chodan.mieszkania.apartments

/** UI model of one apartment; generated API types are mapped into it in [toApartmentItem] and never reach the UI. */
data class ApartmentItem(
    val id: Int,
    val name: String,
    val rooms: List<String>,
)
