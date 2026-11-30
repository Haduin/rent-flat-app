package pl.chodan.mieszkania.persons

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pl.chodan.mieszkania.api.apis.PersonsApi
import pl.chodan.mieszkania.network.apiCall
import pl.chodan.mieszkania.network.map

@Module
@InstallIn(SingletonComponent::class)
object PersonsModule {

    @Provides
    fun provideLoadPersons(api: PersonsApi): LoadPersons = LoadPersons {
        apiCall { api.getAllPersons() }.map { it.toPersonItems() }
    }

    @Provides
    fun provideCreatePerson(api: PersonsApi): CreatePerson = CreatePerson { values ->
        apiCall { api.createPerson(values.toCreatedPersonDto()) }.map {}
    }

    @Provides
    fun provideUpdatePerson(api: PersonsApi): UpdatePerson = UpdatePerson { personId, values, status ->
        apiCall { api.updatePerson(personId, values.toUpdatePersonDto(status)) }
    }
}
