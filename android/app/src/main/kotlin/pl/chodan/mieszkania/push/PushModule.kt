package pl.chodan.mieszkania.push

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import pl.chodan.mieszkania.BuildConfig
import pl.chodan.mieszkania.api.apis.DevicesApi
import pl.chodan.mieszkania.api.models.DevicePlatform
import pl.chodan.mieszkania.api.models.RegisterDeviceRequest
import pl.chodan.mieszkania.api.models.UnregisterDeviceRequest
import pl.chodan.mieszkania.network.apiCall

/** Whether this build was configured for push notifications. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class PushEnabled

@Module
@InstallIn(SingletonComponent::class)
object PushModule {

    @Provides
    fun provideRegisterDeviceToken(api: DevicesApi): RegisterDeviceToken = RegisterDeviceToken { token ->
        apiCall { api.registerDevice(RegisterDeviceRequest(token, DevicePlatform.ANDROID)) }
    }

    @Provides
    fun provideUnregisterDeviceToken(api: DevicesApi): UnregisterDeviceToken = UnregisterDeviceToken { token ->
        apiCall { api.unregisterDevice(UnregisterDeviceRequest(token)) }
    }

    @Provides
    fun provideFcmTokenSource(source: FirebaseFcmTokenSource): FcmTokenSource = source

    @Provides
    fun provideNotificationPermissionStore(store: DataStoreNotificationPermissionStore): NotificationPermissionStore = store

    @Provides
    @PushEnabled
    fun providePushEnabled(): Boolean = BuildConfig.PUSH_ENABLED
}
