package pl.chodan.mieszkania.contracts

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pl.chodan.mieszkania.api.apis.ContractsApi
import pl.chodan.mieszkania.api.apis.PersonsApi
import pl.chodan.mieszkania.api.apis.RoomsApi
import pl.chodan.mieszkania.network.apiCall
import pl.chodan.mieszkania.network.map
import pl.chodan.mieszkania.ui.format.toIso

@Module
@InstallIn(SingletonComponent::class)
object ContractsModule {

    @Provides
    fun provideLoadContracts(api: ContractsApi): LoadContracts = LoadContracts {
        apiCall { api.getAllContracts() }.map { it.toContractItems() }
    }

    @Provides
    fun provideLoadNonResidents(api: PersonsApi): LoadNonResidents = LoadNonResidents {
        apiCall { api.getNonResidentPersons() }.map { it.toTenantOptions() }
    }

    @Provides
    fun provideLoadFreeRooms(api: RoomsApi): LoadFreeRooms = LoadFreeRooms { period ->
        apiCall { api.getNonOccupiedRooms(toIso(period.start), toIso(period.end)) }.map { it.toContractRooms() }
    }

    @Provides
    fun provideLoadHistory(api: ContractsApi): LoadHistory = LoadHistory { contractId ->
        apiCall { api.getContractHistory(contractId) }.map { it.toHistoryEntries() }
    }

    @Provides
    fun provideLoadAllRooms(api: RoomsApi): LoadAllRooms = LoadAllRooms {
        apiCall { api.getAllRooms() }.map { it.toContractRooms() }
    }

    @Provides
    fun provideCreateContract(api: ContractsApi): CreateContract = CreateContract { personId, terms ->
        apiCall { api.createContract(terms.toNewContractDto(personId)) }.map {}
    }

    @Provides
    fun provideUpdateContract(api: ContractsApi): UpdateContract = UpdateContract { contractId, terms ->
        apiCall { api.updateContract(terms.toUpdateDto(contractId)) }
    }

    // The generated call already sends the termination details as the DELETE body.
    @Provides
    fun provideTerminateContract(api: ContractsApi): TerminateContract = TerminateContract { termination ->
        apiCall { api.deleteContract(termination.toDeleteDto()) }
    }
}
