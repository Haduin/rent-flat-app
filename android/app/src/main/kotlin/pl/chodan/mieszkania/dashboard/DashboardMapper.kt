package pl.chodan.mieszkania.dashboard

import androidx.annotation.StringRes
import kotlin.math.roundToInt
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.ApartmentStatisticsDTO
import pl.chodan.mieszkania.api.models.ApartmentsStatisticsResponse
import pl.chodan.mieszkania.ui.APARTMENT_FORMS
import pl.chodan.mieszkania.ui.ROOM_FORMS
import pl.chodan.mieszkania.ui.components.BadgeTone
import pl.chodan.mieszkania.ui.forCount

private const val OCCUPANCY_HEALTHY_PERCENT = 70.0

fun ApartmentsStatisticsResponse.toDashboardItem(): DashboardItem = DashboardItem(
    overview = DashboardOverview(
        totalApartments = overview.totalApartments,
        totalRooms = overview.totalRooms,
        occupiedRooms = overview.totalOccupiedRooms,
        occupancyPercent = overview.overallOccupancyRatePercent,
        activeMonthlyRent = overview.totalActiveMonthlyRent,
        incomeCollected = overview.currentMonthIncomeCollected,
        costs = overview.currentMonthCosts,
        netResult = overview.netResultCurrentMonth,
    ),
    apartments = apartments.map { it.toDashboardApartment() },
)

private fun ApartmentStatisticsDTO.toDashboardApartment(): DashboardApartment = DashboardApartment(
    id = apartmentId,
    name = apartmentName,
    totalRooms = totalRooms,
    occupiedRooms = occupiedRooms,
    occupancyPercent = occupancyRatePercent,
    activeMonthlyRent = activeMonthlyRent,
    netResult = netResultCurrentMonth,
)

/** The tone comes from the unrounded percentage, as on web: 69.6% shows "70%" yet stays a warning. */
fun occupancyTone(totalRooms: Int, percent: Double): BadgeTone = when {
    0 == totalRooms -> BadgeTone.Neutral
    OCCUPANCY_HEALTHY_PERCENT <= percent -> BadgeTone.Success
    else -> BadgeTone.Warning
}

fun percentText(percent: Double): String = "${percent.roundToInt()}%"

@StringRes
fun netCaption(netResult: Double): Int =
    if (0.0 > netResult) R.string.dashboard_net_caption_negative else R.string.dashboard_net_caption

fun netCaptionTone(netResult: Double): BadgeTone = if (0.0 > netResult) BadgeTone.Danger else BadgeTone.Neutral

fun netTone(netResult: Double): BadgeTone = if (0.0 > netResult) BadgeTone.Danger else BadgeTone.Success

/** "{n} mieszkania · {m} pokoi · {k} wynajętych": the counts with their Polish noun forms. */
data class DashboardSubtitle(
    val apartments: Int,
    @StringRes val apartmentsNoun: Int,
    val rooms: Int,
    @StringRes val roomsNoun: Int,
    val occupiedRooms: Int,
)

fun DashboardOverview.subtitle(): DashboardSubtitle = DashboardSubtitle(
    apartments = totalApartments,
    apartmentsNoun = APARTMENT_FORMS.forCount(totalApartments),
    rooms = totalRooms,
    roomsNoun = ROOM_FORMS.forCount(totalRooms),
    occupiedRooms = occupiedRooms,
)
