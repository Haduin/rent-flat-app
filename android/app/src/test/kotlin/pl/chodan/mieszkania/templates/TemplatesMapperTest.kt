package pl.chodan.mieszkania.templates

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.OperationalExpenseTemplateResponse
import pl.chodan.mieszkania.expenses.CostCategory
import pl.chodan.mieszkania.expenses.CostScopeIds
import pl.chodan.mieszkania.network.apiJson
import pl.chodan.mieszkania.ui.components.BadgeTone
import pl.chodan.mieszkania.ui.format.formatPln
import pl.chodan.mieszkania.ui.state.UiText

class TemplatesMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private fun fixture(): List<TemplateItem> = json.decodeFromString<List<OperationalExpenseTemplateResponse>>(
        checkNotNull(javaClass.getResource("/templates-response.json")).readText(),
    ).toTemplateItems()

    @Test
    fun `the templates fixture decodes into template items in api order`() {
        val templates = fixture()

        assertEquals(
            TemplateItem(2, CostCategory.UtilityElectricity, 80.0, 5, true, 1, "Mieszkanie Mokotów", 3, "Pokój 1"),
            templates[1],
        )
        assertEquals(listOf(1, 2, 3), templates.map { it.id })
        assertEquals(CostCategory.TaxZus, templates[2].category)
    }

    @Test
    fun `a missing apartment or room shows a dash and the day reads as a day of the month`() {
        val general = fixture()[2]

        assertEquals("-", templatePlace(general.apartmentName))
        assertEquals("-", templatePlace(general.roomName))
        assertEquals("Pokój 1", templatePlace(fixture()[1].roomName))
        assertEquals(UiText.Resource(R.string.templates_day_of_month, listOf(20)), templateDayLabel(general.dayOfMonth))
    }

    @Test
    fun `an active template is Aktywny in success and an inactive one Nieaktywny in neutral`() {
        val (active, _, inactive) = fixture()

        assertEquals(TemplateStatusBadge(R.string.templates_status_active, BadgeTone.Success), templateStatusBadge(active))
        assertEquals(TemplateStatusBadge(R.string.templates_status_inactive, BadgeTone.Neutral), templateStatusBadge(inactive))
    }

    @Test
    fun `the disable title targets the room, else the apartment, else general, with the formatted amount`() {
        val (apartment, room, general) = fixture()

        assertEquals(UiText.Raw("Pokój 1"), templateDisableTarget(room))
        assertEquals(UiText.Raw("Mieszkanie Mokotów"), templateDisableTarget(apartment))
        assertEquals(UiText.Resource(R.string.templates_disable_general), templateDisableTarget(general))
        assertEquals("1 234,56 zł", formatPln(apartment.amount))
    }

    @Test
    fun `a general template request sends the null scope ids, which the backend requires`() {
        val request = TemplateValues(CostCategory.TaxZus, 400.0, 20, CostScopeIds(null, null)).toAddRequest()

        assertEquals(
            """{"amount":400.0,"category":"TAX_ZUS","expenseDate":"20","apartmentId":null,"roomId":null}""",
            apiJson.encodeToString(request),
        )
    }
}
