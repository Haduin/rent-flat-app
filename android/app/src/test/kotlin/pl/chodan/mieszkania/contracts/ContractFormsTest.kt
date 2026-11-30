package pl.chodan.mieszkania.contracts

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.api.models.DeleteContractDTO
import pl.chodan.mieszkania.api.models.NewContractDTO
import pl.chodan.mieszkania.api.models.UpdateContractDetails
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.state.UiText

class ContractFormsTest {

    private val start = LocalDate.of(2027, 6, 1)
    private val end = LocalDate.of(2027, 7, 31)
    private val ownRoom = ContractRoom(12, "TEST-android Mieszkanie 2 b", "TEST-android Pok B2")
    private val freeRoom = ContractRoom(13, "Wola", "3")
    private val contract = ContractItem(
        id = 17,
        status = "ACTIVE",
        expiringSoon = false,
        alreadyExpired = false,
        firstName = "TEST-android",
        lastName = "Osoba",
        room = ownRoom,
        startDate = "2027-03-01",
        endDate = "2027-04-30",
        terminationDate = null,
        payDay = 12,
        amount = 1000.0,
        deposit = 500.0,
        depositReturned = false,
        description = null,
    )

    private fun res(id: Int, vararg args: Any) = UiText.Resource(id, args.toList())

    private fun filledAdd() = contractForm(ContractFormTarget.New)
        .selectTenant(22)
        .editStart(start)
        .editEnd(end)
        .withFreeRooms(listOf(ownRoom, freeRoom))
        .selectRoom(12)
        .editRent("1000,50")
        .editDeposit("0")

    @Test
    fun `a submitted empty add form shows each required message, with the pay day defaulting to 10`() {
        val form = contractForm(ContractFormTarget.New).submit()

        assertEquals(res(R.string.contracts_tenant_required), form.tenant.visibleError)
        assertEquals(res(R.string.contracts_start_required), form.start.visibleError)
        assertEquals(res(R.string.form_end_date_required), form.end.visibleError)
        assertEquals(res(R.string.contracts_room_required), form.room.visibleError)
        assertEquals(res(R.string.contracts_rent_required), form.rent.visibleError)
        assertEquals(res(R.string.contracts_deposit_required), form.deposit.visibleError)
        assertEquals("10", form.payDay.value)
        assertNull(form.payDay.visibleError)
        assertNull(form.toRequest())
    }

    @Test
    fun `the end may not be before the start, the rent must be positive and the pay day within 1 to 28`() {
        val form = filledAdd().editEnd(start.minusDays(1)).editRent("0").editPayDay("29").submit()

        assertEquals(res(R.string.contracts_end_before_start), form.end.visibleError)
        assertEquals(res(R.string.form_amount_positive), form.rent.visibleError)
        assertEquals(res(R.string.form_day_range, 28), form.payDay.visibleError)
        assertNull(form.deposit.visibleError)

        val touchedEnd = filledAdd().editEnd(start.minusDays(1)).blur(ContractField.End)
        assertEquals(res(R.string.contracts_end_before_start), touchedEnd.end.visibleError)
        assertNull(touchedEnd.editStart(start.minusDays(5)).end.visibleError)
    }

    @Test
    fun `free rooms are asked for only once both dates are set and the end is not before the start`() {
        val empty = contractForm(ContractFormTarget.New)

        assertNull(empty.roomPeriod)
        assertNull(empty.editStart(start).roomPeriod)
        assertNull(empty.editStart(start).editEnd(start.minusDays(1)).roomPeriod)
        assertEquals(ContractPeriod(start, start), empty.editStart(start).editEnd(start).roomPeriod)
        assertEquals(ContractPeriod(start, end), empty.editStart(start).editEnd(end).roomPeriod)
    }

    @Test
    fun `a chosen room is cleared when the reloaded free rooms no longer have it`() {
        val form = filledAdd()

        val loading = form.loadingRooms()
        assertEquals(12, loading.room.value)
        assertEquals(true, loading.roomsLoading)
        assertEquals(emptyList<ContractRoom>(), loading.roomOptions)

        assertEquals(12, loading.withFreeRooms(listOf(ownRoom)).room.value)
        val cleared = loading.withFreeRooms(listOf(freeRoom))
        assertNull(cleared.room.value)
        assertEquals(false, cleared.roomsLoading)
        assertEquals(listOf(freeRoom), cleared.roomOptions)
    }

    @Test
    fun `the edit form is prefilled and lists the contract's own room first without a duplicate`() {
        val form = contractForm(ContractFormTarget.Edit(contract)).withFreeRooms(listOf(freeRoom, ownRoom))

        assertEquals(listOf(ownRoom, freeRoom), form.roomOptions)
        assertEquals(12, form.room.value)
        assertEquals(LocalDate.of(2027, 3, 1), form.start.value)
        assertEquals(LocalDate.of(2027, 4, 30), form.end.value)
        assertEquals("1000,00", form.rent.value)
        assertEquals("500,00", form.deposit.value)
        assertEquals("12", form.payDay.value)
        assertEquals(12, form.withFreeRooms(emptyList()).room.value)
    }

    @Test
    fun `add sends payedDate as a number and edit sends payedTillDayOfMonth as text`() {
        val create = filledAdd().editPayDay("5").toRequest() as ContractRequest.Create
        assertEquals(
            NewContractDTO(
                personId = 22,
                roomId = 12,
                startDate = "2027-06-01",
                endDate = "2027-07-31",
                amount = 1000.5,
                deposit = 0.0,
                payedDate = 5,
            ),
            create.terms.toNewContractDto(create.personId),
        )

        val update = contractForm(ContractFormTarget.Edit(contract)).editRent("1100").toRequest() as ContractRequest.Update
        assertEquals(
            UpdateContractDetails(
                contractId = 17,
                roomId = 12,
                amount = 1100.0,
                deposit = 500.0,
                startDate = "2027-03-01",
                endDate = "2027-04-30",
                payedTillDayOfMonth = "12",
            ),
            update.terms.toUpdateDto(update.contractId),
        )
    }

    @Test
    fun `the terminate form defaults to today and sends the note trimmed, or null when blank`() {
        val today = LocalDate.of(2026, 11, 24)
        val form = terminateForm(contract, today)

        assertEquals(today, form.date.value)
        assertEquals(false, form.depositReturned)
        assertEquals(false, form.positiveCancel)
        assertEquals(
            DeleteContractDTO(17, "2026-11-24", depositReturned = false, positiveCancel = false, description = null),
            form.editNote("   ").toRequest()?.toDeleteDto(),
        )
        assertEquals(
            DeleteContractDTO(17, "2026-11-30", depositReturned = true, positiveCancel = true, description = "Wyprowadzka"),
            form.editDate(LocalDate.of(2026, 11, 30))
                .setDepositReturned(true)
                .setPositiveCancel(true)
                .editNote("  Wyprowadzka ")
                .toRequest()
                ?.toDeleteDto(),
        )
    }

    @Test
    fun `each form maps its own server field names`() {
        assertEquals(
            mapOf(
                "personId" to ContractField.Tenant,
                "roomId" to ContractField.Room,
                "startDate" to ContractField.Start,
                "endDate" to ContractField.End,
                "amount" to ContractField.Rent,
                "deposit" to ContractField.Deposit,
                "payedDate" to ContractField.PayDay,
            ),
            CONTRACT_ADD_SERVER_FIELDS,
        )
        assertEquals(ContractField.PayDay, CONTRACT_EDIT_SERVER_FIELDS["payedTillDayOfMonth"])
        assertNull(CONTRACT_EDIT_SERVER_FIELDS["payedDate"])
        assertNull(CONTRACT_EDIT_SERVER_FIELDS["personId"])
        assertEquals(
            mapOf("terminationDate" to TerminateField.EndDate, "description" to TerminateField.Note),
            CONTRACT_TERMINATE_SERVER_FIELDS,
        )

        val failure = ApiResult.ServerError("VALIDATION_FAILED", "Nieprawidłowe dane", listOf("payedTillDayOfMonth: Za duży"))
        val failed = contractForm(ContractFormTarget.Edit(contract)).sending().failed(failure)
        assertEquals(UiText.Raw("Za duży"), failed.payDay.visibleError)
        assertEquals(res(R.string.contracts_update_failed), failed.banner?.summary)
    }

    @Test
    fun `submit waits while the free rooms of a new period load`() {
        val loading = filledAdd().loadingRooms()

        assertEquals(false, loading.submitEnabled)
        assertNull(loading.toRequest())

        val loaded = loading.withFreeRooms(listOf(ownRoom))
        assertEquals(true, loaded.submitEnabled)
        assertEquals(12, (loaded.toRequest() as ContractRequest.Create).terms.roomId)
    }
}
