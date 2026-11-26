package pl.chodan.mieszkania.dashboard

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import pl.chodan.mieszkania.api.apis.StatisticsApi
import pl.chodan.mieszkania.network.apiCall
import pl.chodan.mieszkania.network.map

@Module
@InstallIn(SingletonComponent::class)
object DashboardModule {

    @Provides
    fun provideLoadStatistics(api: StatisticsApi): LoadStatistics = LoadStatistics {
        apiCall { api.getApartmentsStatistics() }.map { it.toDashboardItem() }
    }
}
