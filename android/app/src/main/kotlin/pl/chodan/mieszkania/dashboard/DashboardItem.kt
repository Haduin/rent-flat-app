package pl.chodan.mieszkania.dashboard

/** UI model of `GET /statistics/apartments`; the figures are always the current month, whatever month the shell shows. */
data class DashboardItem(
    val overview: DashboardOverview,
    val apartments: List<DashboardApartment>,
)

data class DashboardOverview(
    val totalApartments: Int,
    val totalRooms: Int,
    val occupiedRooms: Int,
    val occupancyPercent: Double,
    val activeMonthlyRent: Double,
    val incomeCollected: Double,
    val costs: Double,
    val netResult: Double,
)

data class DashboardApartment(
    val id: Int,
    val name: String,
    val totalRooms: Int,
    val occupiedRooms: Int,
    val occupancyPercent: Double,
    val activeMonthlyRent: Double,
    val netResult: Double,
)
