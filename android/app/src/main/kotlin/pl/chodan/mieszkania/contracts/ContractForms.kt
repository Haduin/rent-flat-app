package pl.chodan.mieszkania.contracts

import java.time.LocalDate
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.ui.form.FieldState
import pl.chodan.mieszkania.ui.form.SubmittableForm
import pl.chodan.mieszkania.ui.form.dateNotBefore
import pl.chodan.mieszkania.ui.form.dayOfMonth
import pl.chodan.mieszkania.ui.form.nonNegativeAmount
import pl.chodan.mieszkania.ui.form.parseAmount
import pl.chodan.mieszkania.ui.form.positiveAmount
import pl.chodan.mieszkania.ui.form.requiredDate
import pl.chodan.mieszkania.ui.form.submitFailure
import pl.chodan.mieszkania.ui.format.amountPrefillText
import pl.chodan.mieszkania.ui.format.parseIsoDate
import pl.chodan.mieszkania.ui.state.UiText
import pl.chodan.mieszkania.ui.state.UserMessage

private const val DEFAULT_PAY_DAY = 10
private const val MAX_PAY_DAY = 28

enum class ContractField { Tenant, Start, End, Room, Rent, Deposit, PayDay }

enum class TerminateField { EndDate, Note }

val CONTRACT_ADD_SERVER_FIELDS: Map<String, ContractField> = mapOf(
    "personId" to ContractField.Tenant,
    "roomId" to ContractField.Room,
    "startDate" to ContractField.Start,
    "endDate" to ContractField.End,
    "amount" to ContractField.Rent,
    "deposit" to ContractField.Deposit,
    "payedDate" to ContractField.PayDay,
)

val CONTRACT_EDIT_SERVER_FIELDS: Map<String, ContractField> =
    CONTRACT_ADD_SERVER_FIELDS - "personId" - "payedDate" + ("payedTillDayOfMonth" to ContractField.PayDay)

val CONTRACT_TERMINATE_SERVER_FIELDS: Map<String, TerminateField> = mapOf(
    "terminationDate" to TerminateField.EndDate,
    "description" to TerminateField.Note,
)

fun validateContractTenant(personId: Int?): UiText? =
    if (null == personId) UiText.Resource(R.string.contracts_tenant_required) else null

fun validateContractStart(date: LocalDate?): UiText? = requiredDate(date, UiText.Resource(R.string.contracts_start_required))

fun validateContractEnd(date: LocalDate?, start: LocalDate?): UiText? =
    dateNotBefore(date, start, UiText.Resource(R.string.contracts_end_before_start))

fun validateContractRoom(roomId: Int?): UiText? = if (null == roomId) UiText.Resource(R.string.contracts_room_required) else null

fun validateContractRent(text: String): UiText? =
    positiveAmount(parseAmount(text), UiText.Resource(R.string.contracts_rent_required))

fun validateContractDeposit(text: String): UiText? =
    nonNegativeAmount(parseAmount(text), UiText.Resource(R.string.contracts_deposit_required))

fun validateContractPayDay(text: String): UiText? =
    dayOfMonth(text.toIntOrNull(), UiText.Resource(R.string.contracts_pay_day_required), MAX_PAY_DAY)

fun validateTerminationDate(date: LocalDate?): UiText? = requiredDate(date, UiText.Resource(R.string.form_end_date_required))

// The note has no rule; it is optional and unbounded, as on web.
private val NO_RULE: (String) -> UiText? = { null }

sealed interface ContractFormTarget {
    data object New : ContractFormTarget
    data class Edit(val contract: ContractItem) : ContractFormTarget
}

sealed interface ContractRequest {
    val terms: ContractTerms

    data class Create(val personId: Int, override val terms: ContractTerms) : ContractRequest
    data class Update(val contractId: Int, override val terms: ContractTerms) : ContractRequest
}

/**
 * The Nowa umowa and Edytuj umowę forms (web `AddContractDialog`, `EditContractDialog`). The rooms offered are the
 * ones free in the chosen period, which the ViewModel loads whenever [roomPeriod] changes.
 */
data class ContractFormState(
    val target: ContractFormTarget,
    val tenant: FieldState<Int?>,
    val start: FieldState<LocalDate?>,
    val end: FieldState<LocalDate?>,
    val room: FieldState<Int?>,
    val rent: FieldState<String>,
    val deposit: FieldState<String>,
    val payDay: FieldState<String>,
    val tenants: List<TenantOption> = emptyList(),
    val freeRooms: List<ContractRoom> = emptyList(),
    val roomsLoading: Boolean = false,
    override val inProgress: Boolean = false,
    val banner: UserMessage? = null,
) : SubmittableForm<ContractFormState, ContractRequest> {

    val isNew: Boolean get() = ContractFormTarget.New == target

    /** The period to look up free rooms for: both dates set and the end not before the start. */
    val roomPeriod: ContractPeriod?
        get() {
            val startDate = start.value ?: return null
            val endDate = end.value ?: return null
            return if (endDate.isBefore(startDate)) null else ContractPeriod(startDate, endDate)
        }

    /** Edit offers the contract's own room first, then the free rooms without it. */
    val roomOptions: List<ContractRoom>
        get() = when (target) {
            ContractFormTarget.New -> freeRooms
            is ContractFormTarget.Edit -> {
                val ownRoom = target.contract.room
                listOfNotNull(ownRoom) + freeRooms.filter { ownRoom?.id != it.id }
            }
        }

    // The chosen room may not be free in a new period, so submit waits for its free rooms.
    val submitEnabled: Boolean get() = !roomsLoading

    fun selectTenant(personId: Int) = copy(tenant = tenant.edit(personId, ::validateContractTenant))

    // A touched end date is checked again, since its rule depends on the start.
    fun editStart(value: LocalDate?): ContractFormState {
        val changed = copy(start = start.edit(value, ::validateContractStart))
        return if (end.touched) changed.copy(end = end.copy(error = validateContractEnd(end.value, value))) else changed
    }

    fun editEnd(value: LocalDate?) = copy(end = end.edit(value) { validateContractEnd(it, start.value) })

    fun selectRoom(roomId: Int) = copy(room = room.edit(roomId, ::validateContractRoom))

    fun editRent(text: String) = copy(rent = rent.edit(text, ::validateContractRent))

    fun editDeposit(text: String) = copy(deposit = deposit.edit(text, ::validateContractDeposit))

    fun editPayDay(text: String) = copy(payDay = payDay.edit(text, ::validateContractPayDay))

    fun withTenants(options: List<TenantOption>) = copy(tenants = options)

    /** While the free rooms load the list is empty, but the chosen room stays until the answer arrives. */
    fun loadingRooms() = copy(freeRooms = emptyList(), roomsLoading = true)

    // A room picked for one period may be taken in another, so the choice is dropped once the new list lacks it.
    fun withFreeRooms(rooms: List<ContractRoom>): ContractFormState {
        val loaded = copy(freeRooms = rooms, roomsLoading = false)
        val chosen = room.value
        val stillOffered = null == chosen || loaded.roomOptions.any { chosen == it.id }
        return if (stillOffered) loaded else loaded.copy(room = room.copy(value = null))
    }

    fun blur(field: ContractField) = when (field) {
        ContractField.Tenant -> copy(tenant = tenant.blur(::validateContractTenant))
        ContractField.Start -> copy(start = start.blur(::validateContractStart))
        ContractField.End -> copy(end = end.blur { validateContractEnd(it, start.value) })
        ContractField.Room -> copy(room = room.blur(::validateContractRoom))
        ContractField.Rent -> copy(rent = rent.blur(::validateContractRent))
        ContractField.Deposit -> copy(deposit = deposit.blur(::validateContractDeposit))
        ContractField.PayDay -> copy(payDay = payDay.blur(::validateContractPayDay))
    }

    override fun submit() = copy(
        tenant = if (isNew) tenant.submit(::validateContractTenant) else tenant,
        start = start.submit(::validateContractStart),
        end = end.submit { validateContractEnd(it, start.value) },
        room = room.submit(::validateContractRoom),
        rent = rent.submit(::validateContractRent),
        deposit = deposit.submit(::validateContractDeposit),
        payDay = payDay.submit(::validateContractPayDay),
    )

    override fun toRequest(): ContractRequest? {
        if (!submitEnabled) return null
        val startDate = start.value ?: return null
        val endDate = end.value ?: return null
        val roomId = room.value ?: return null
        val invalid = listOf(
            validateContractEnd(endDate, startDate),
            validateContractRent(rent.value),
            validateContractDeposit(deposit.value),
            validateContractPayDay(payDay.value),
        ).any { null != it }
        if (invalid) return null
        val terms = ContractTerms(
            roomId = roomId,
            startDate = startDate,
            endDate = endDate,
            amount = checkNotNull(parseAmount(rent.value)),
            deposit = checkNotNull(parseAmount(deposit.value)),
            payDay = payDay.value.toInt(),
        )
        return when (target) {
            ContractFormTarget.New -> tenant.value?.let { ContractRequest.Create(it, terms) }
            is ContractFormTarget.Edit -> ContractRequest.Update(target.contract.id, terms)
        }
    }

    override fun sending() = copy(inProgress = true, banner = null)

    override fun failed(result: ApiResult.Failure): ContractFormState {
        val failure = if (isNew) {
            submitFailure(UiText.Resource(R.string.contracts_create_failed), result, CONTRACT_ADD_SERVER_FIELDS)
        } else {
            submitFailure(UiText.Resource(R.string.contracts_update_failed), result, CONTRACT_EDIT_SERVER_FIELDS)
        }
        val errors = failure.fieldErrors
        return copy(
            inProgress = false,
            banner = failure.banner,
            tenant = errors[ContractField.Tenant]?.let(tenant::withServerError) ?: tenant,
            start = errors[ContractField.Start]?.let(start::withServerError) ?: start,
            end = errors[ContractField.End]?.let(end::withServerError) ?: end,
            room = errors[ContractField.Room]?.let(room::withServerError) ?: room,
            rent = errors[ContractField.Rent]?.let(rent::withServerError) ?: rent,
            deposit = errors[ContractField.Deposit]?.let(deposit::withServerError) ?: deposit,
            payDay = errors[ContractField.PayDay]?.let(payDay::withServerError) ?: payDay,
        )
    }
}

fun contractForm(target: ContractFormTarget): ContractFormState {
    val contract = (target as? ContractFormTarget.Edit)?.contract
    return ContractFormState(
        target = target,
        tenant = FieldState(null),
        start = FieldState(parseIsoDate(contract?.startDate)),
        end = FieldState(parseIsoDate(contract?.endDate)),
        room = FieldState(contract?.room?.id),
        rent = FieldState(contract?.amount?.let(::amountPrefillText).orEmpty()),
        deposit = FieldState(contract?.deposit?.let(::amountPrefillText).orEmpty()),
        payDay = FieldState(
            when (target) {
                ContractFormTarget.New -> DEFAULT_PAY_DAY.toString()
                is ContractFormTarget.Edit -> target.contract.payDay?.toString().orEmpty()
            },
        ),
    )
}

/** The Zakończ umowę form (web `TerminateContractDialog`). */
data class ContractTerminateFormState(
    val contract: ContractItem,
    val date: FieldState<LocalDate?>,
    val depositReturned: Boolean = false,
    val positiveCancel: Boolean = false,
    val note: FieldState<String> = FieldState(""),
    override val inProgress: Boolean = false,
    val banner: UserMessage? = null,
) : SubmittableForm<ContractTerminateFormState, ContractTermination> {

    fun editDate(value: LocalDate?) = copy(date = date.edit(value, ::validateTerminationDate))

    fun setDepositReturned(value: Boolean) = copy(depositReturned = value)

    fun setPositiveCancel(value: Boolean) = copy(positiveCancel = value)

    fun editNote(text: String) = copy(note = note.edit(text, NO_RULE))

    fun blur(field: TerminateField) = when (field) {
        TerminateField.EndDate -> copy(date = date.blur(::validateTerminationDate))
        TerminateField.Note -> copy(note = note.blur(NO_RULE))
    }

    override fun submit() = copy(date = date.submit(::validateTerminationDate))

    override fun toRequest(): ContractTermination? {
        val terminationDate = date.value ?: return null
        return ContractTermination(
            contractId = contract.id,
            terminationDate = terminationDate,
            depositReturned = depositReturned,
            positiveCancel = positiveCancel,
            description = note.value.trim().takeUnless(String::isEmpty),
        )
    }

    override fun sending() = copy(inProgress = true, banner = null)

    override fun failed(result: ApiResult.Failure): ContractTerminateFormState {
        val failure =
            submitFailure(UiText.Resource(R.string.contracts_terminate_failed), result, CONTRACT_TERMINATE_SERVER_FIELDS)
        val errors = failure.fieldErrors
        return copy(
            inProgress = false,
            banner = failure.banner,
            date = errors[TerminateField.EndDate]?.let(date::withServerError) ?: date,
            note = errors[TerminateField.Note]?.let(note::withServerError) ?: note,
        )
    }
}

fun terminateForm(contract: ContractItem, today: LocalDate) = ContractTerminateFormState(contract = contract, date = FieldState(today))
