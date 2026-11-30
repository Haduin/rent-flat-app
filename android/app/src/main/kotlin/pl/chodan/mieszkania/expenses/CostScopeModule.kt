package pl.chodan.mieszkania.expenses

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pl.chodan.mieszkania.api.apis.ApartmentsApi
import pl.chodan.mieszkania.api.models.ApartmentWithRooms
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.network.apiCall
import pl.chodan.mieszkania.network.map

/** The apartments and rooms the cost scope selects offer, loaded when a cost or template form opens. */
fun interface LoadScopeApartments {
    suspend operator fun invoke(): ApiResult<List<ScopeApartment>>
}

@Module
@InstallIn(SingletonComponent::class)
object CostScopeModule {

    @Provides
    fun provideLoadScopeApartments(api: ApartmentsApi): LoadScopeApartments = LoadScopeApartments {
        apiCall { api.getAllApartments() }.map { apartments -> apartments.map { it.toScopeApartment() } }
    }
}

private fun ApartmentWithRooms.toScopeApartment() = ScopeApartment(
    id = apartmentId,
    name = apartmentName,
    rooms = rooms.map { ScopeRoom(it.roomId, it.roomName) },
)
