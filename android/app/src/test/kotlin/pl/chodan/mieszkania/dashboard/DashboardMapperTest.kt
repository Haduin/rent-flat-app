package pl.chodan.mieszkania.dashboard

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.ApartmentsStatisticsResponse
import pl.chodan.mieszkania.ui.components.BadgeTone

class DashboardMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val overview = DashboardOverview(
        totalApartments = 1,
        totalRooms = 3,
        occupiedRooms = 2,
        occupancyPercent = 66.7,
        activeMonthlyRent = 0.0,
        incomeCollected = 0.0,
        costs = 0.0,
        netResult = 0.0,
    )

    @Test
    fun `the statistics fixture maps to the overview and the apartment cards`() {
        val body = checkNotNull(javaClass.getResource("/statistics-response.json")).readText()

        val item = json.decodeFromString<ApartmentsStatisticsResponse>(body).toDashboardItem()

        assertEquals(
            DashboardOverview(
                totalApartments = 2,
                totalRooms = 5,
                occupiedRooms = 3,
                occupancyPercent = 60.0,
                activeMonthlyRent = 4500.0,
                incomeCollected = 3000.0,
                costs = 3250.75,
                netResult = -250.75,
            ),
            item.overview,
        )
        assertEquals(
            DashboardApartment(
                id = 2,
                name = "Miedzynarodowa",
                totalRooms = 2,
                occupiedRooms = 0,
                occupancyPercent = 0.0,
                activeMonthlyRent = 0.0,
                netResult = -2050.75,
            ),
            item.apartments[1],
        )
        assertEquals(listOf(1, 2), item.apartments.map { it.id })
    }

    @Test
    fun `occupancy is neutral without rooms, success from 70 percent and a warning below`() {
        assertEquals(BadgeTone.Neutral, occupancyTone(totalRooms = 0, percent = 0.0))
        assertEquals(BadgeTone.Success, occupancyTone(totalRooms = 10, percent = 70.0))
        assertEquals(BadgeTone.Warning, occupancyTone(totalRooms = 10, percent = 69.9))
    }

    @Test
    fun `percentages are rounded to whole numbers`() {
        assertEquals("67%", percentText(66.7))
        assertEquals("70%", percentText(69.5))
        assertEquals("0%", percentText(0.0))
    }

    @Test
    fun `a negative net result adds the below zero caption in the danger tone`() {
        assertEquals(R.string.dashboard_net_caption, netCaption(0.0))
        assertEquals(BadgeTone.Neutral, netCaptionTone(0.0))
        assertEquals(R.string.dashboard_net_caption_negative, netCaption(-0.01))
        assertEquals(BadgeTone.Danger, netCaptionTone(-0.01))
    }

    @Test
    fun `an apartment net result is success from zero up and danger below`() {
        assertEquals(BadgeTone.Success, netTone(0.0))
        assertEquals(BadgeTone.Success, netTone(1800.0))
        assertEquals(BadgeTone.Danger, netTone(-2050.75))
    }

    @Test
    fun `the counts subtitle picks the polish noun form for each count`() {
        assertEquals(
            DashboardSubtitle(1, R.string.apartments_count_one, 3, R.string.rooms_count_few, 2),
            overview.subtitle(),
        )
        assertEquals(
            DashboardSubtitle(5, R.string.apartments_count_many, 12, R.string.rooms_count_many, 0),
            overview.copy(totalApartments = 5, totalRooms = 12, occupiedRooms = 0).subtitle(),
        )
        assertEquals(
            DashboardSubtitle(22, R.string.apartments_count_few, 1, R.string.rooms_count_one, 1),
            overview.copy(totalApartments = 22, totalRooms = 1, occupiedRooms = 1).subtitle(),
        )
    }
}
