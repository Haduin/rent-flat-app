package pl.chodan.mieszkania.expenses

import androidx.annotation.StringRes
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.form.FieldState
import pl.chodan.mieszkania.ui.state.UiText

// Ported from web `cost-scope.ts` and `CostScopeFields.tsx`: what a cost or template applies to.

/** The "Dotyczy" choice, in the web segment order. */
enum class CostScope(@StringRes val label: Int) {
    General(R.string.cost_scope_general),
    Property(R.string.cost_scope_property),
    Room(R.string.cost_scope_room),
}

data class ScopeRoom(val id: Int, val name: String)

data class ScopeApartment(val id: Int, val name: String, val rooms: List<ScopeRoom>)

data class CostScopeIds(val apartmentId: Int?, val roomId: Int?)

fun costScopeApartmentError(scope: CostScope, apartmentId: Int?): UiText? =
    if (CostScope.General != scope && null == apartmentId) UiText.Resource(R.string.cost_scope_apartment_required) else null

fun costScopeRoomError(scope: CostScope, roomId: Int?): UiText? =
    if (CostScope.Room == scope && null == roomId) UiText.Resource(R.string.cost_scope_room_required) else null

/** The ids to send: a narrower scope drops the ids its wider choice left selected. */
fun costScopeIds(scope: CostScope, apartmentId: Int?, roomId: Int?) = CostScopeIds(
    apartmentId = if (CostScope.General == scope) null else apartmentId,
    roomId = if (CostScope.Room == scope) roomId else null,
)

fun prefillCostScope(apartmentId: Int?, roomId: Int?): CostScope = when {
    null != roomId -> CostScope.Room
    null != apartmentId -> CostScope.Property
    else -> CostScope.General
}

/** The scope fields of a form, with the apartments its selects offer (empty until they load). */
data class CostScopeState(
    val scope: CostScope = CostScope.General,
    val apartment: FieldState<Int?> = FieldState(null),
    val room: FieldState<Int?> = FieldState(null),
    val apartments: List<ScopeApartment> = emptyList(),
) {
    val ids: CostScopeIds get() = costScopeIds(scope, apartment.value, room.value)

    val isValid: Boolean get() = null == apartmentError(apartment.value) && null == roomError(room.value)

    val roomOptions: List<ScopeRoom> get() = apartments.firstOrNull { apartment.value == it.id }?.rooms.orEmpty()

    /** The rules depend on the scope, so a field that already shows an error is checked again. */
    fun selectScope(scope: CostScope): CostScopeState {
        val changed = copy(scope = scope)
        return changed.copy(
            apartment = changed.apartment.revalidate(changed::apartmentError),
            room = changed.room.revalidate(changed::roomError),
        )
    }

    fun selectApartment(apartmentId: Int) =
        copy(apartment = apartment.edit(apartmentId, ::apartmentError)).clearForeignRoom()

    fun selectRoom(roomId: Int) = copy(room = room.edit(roomId, ::roomError))

    fun withApartments(apartments: List<ScopeApartment>) = copy(apartments = apartments).clearForeignRoom()

    fun blurApartment() = copy(apartment = apartment.blur(::apartmentError))

    fun blurRoom() = copy(room = room.blur(::roomError))

    fun submit() = copy(apartment = apartment.submit(::apartmentError), room = room.submit(::roomError))

    fun withServerErrors(apartmentError: UiText?, roomError: UiText?) = copy(
        apartment = apartmentError?.let(apartment::withServerError) ?: apartment,
        room = roomError?.let(room::withServerError) ?: room,
    )

    private fun apartmentError(apartmentId: Int?) = costScopeApartmentError(scope, apartmentId)

    private fun roomError(roomId: Int?) = costScopeRoomError(scope, roomId)

    // A room picked for the previous apartment would otherwise stay selected and be sent with the new one.
    // Before the apartments load, the room of an edited template cannot be checked yet, so it is kept (as on web).
    private fun clearForeignRoom(): CostScopeState {
        val roomId = room.value ?: return this
        if (apartments.isEmpty() || roomOptions.any { roomId == it.id }) return this
        return copy(room = room.edit(null, ::roomError))
    }
}

fun costScopeState(apartmentId: Int? = null, roomId: Int? = null) =
    CostScopeState(prefillCostScope(apartmentId, roomId), FieldState(apartmentId), FieldState(roomId))

private fun <T> FieldState<T>.revalidate(validate: (T) -> UiText?): FieldState<T> =
    if (touched) copy(error = validate(value)) else this
