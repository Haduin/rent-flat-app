package pl.chodan.mieszkania.apartments

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import pl.chodan.mieszkania.api.apis.ApartmentsApi
import pl.chodan.mieszkania.api.apis.ContractsApi
import pl.chodan.mieszkania.api.models.ApartmentWithRooms
import pl.chodan.mieszkania.api.models.ContractDTO
import pl.chodan.mieszkania.api.models.SaveNameRequest
import pl.chodan.mieszkania.network.ApiResult
import pl.chodan.mieszkania.network.apiCall
import pl.chodan.mieszkania.network.map

@Module
@InstallIn(SingletonComponent::class)
object ApartmentsModule {

    @Provides
    fun provideLoadApartmentsOverview(apartmentsApi: ApartmentsApi, contractsApi: ContractsApi): LoadApartmentsOverview =
        LoadApartmentsOverview {
            loadOverview(
                loadApartments = { apiCall { apartmentsApi.getAllApartments() } },
                loadContracts = { apiCall { contractsApi.getAllContracts() } },
            )
        }

    @Provides
    fun provideCreateApartment(api: ApartmentsApi): CreateApartment = CreateApartment { name ->
        apiCall { api.createApartment(SaveNameRequest(name)) }.map { it.id }
    }

    @Provides
    fun provideRenameApartment(api: ApartmentsApi): RenameApartment = RenameApartment { apartmentId, name ->
        apiCall { api.renameApartment(apartmentId, SaveNameRequest(name)) }
    }

    @Provides
    fun provideCreateRoom(api: ApartmentsApi): CreateRoom = CreateRoom { apartmentId, name ->
        apiCall { api.createRoom(apartmentId, SaveNameRequest(name)) }.map {}
    }

    @Provides
    fun provideRenameRoom(api: ApartmentsApi): RenameRoom = RenameRoom { apartmentId, roomId, name ->
        apiCall { api.renameRoom(apartmentId, roomId, SaveNameRequest(name)) }
    }

    @Provides
    fun provideDeleteRoom(api: ApartmentsApi): DeleteRoom = DeleteRoom { apartmentId, roomId ->
        apiCall { api.deleteRoom(apartmentId, roomId) }
    }
}

/** Both queries run together and both are required, as web shows the error when either fails. */
internal suspend fun loadOverview(
    loadApartments: suspend () -> ApiResult<List<ApartmentWithRooms>>,
    loadContracts: suspend () -> ApiResult<List<ContractDTO>>,
): ApiResult<List<ApartmentItem>> = coroutineScope {
    val contracts = async { loadContracts() }
    when (val apartments = loadApartments()) {
        is ApiResult.Success -> contracts.await().map { toApartmentItems(apartments.data, it) }
        is ApiResult.ServerError -> apartments.also { contracts.cancel() }
        ApiResult.SessionExpired -> ApiResult.SessionExpired.also { contracts.cancel() }
        ApiResult.NetworkError -> ApiResult.NetworkError.also { contracts.cancel() }
    }
}
