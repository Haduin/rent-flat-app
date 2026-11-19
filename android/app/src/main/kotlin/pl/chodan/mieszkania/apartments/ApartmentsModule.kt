package pl.chodan.mieszkania.apartments

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pl.chodan.mieszkania.api.apis.ApartmentsApi
import pl.chodan.mieszkania.network.apiCall
import pl.chodan.mieszkania.network.map

@Module
@InstallIn(SingletonComponent::class)
object ApartmentsModule {

    @Provides
    fun provideLoadApartments(api: ApartmentsApi): LoadApartments = LoadApartments {
        apiCall { api.getAllApartments() }.map { apartments -> apartments.map { it.toApartmentItem() } }
    }
}
