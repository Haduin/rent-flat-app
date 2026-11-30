package pl.chodan.mieszkania

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import pl.chodan.mieszkania.push.PAYMENTS_CHANNEL_ID
import pl.chodan.mieszkania.push.PushRegistrar

@HiltAndroidApp
class MieszkaniaApplication : Application() {

    @Inject
    lateinit var pushRegistrar: PushRegistrar

    override fun onCreate() {
        super.onCreate()
        createPaymentsChannel()
        if (BuildConfig.PUSH_ENABLED) pushRegistrar.start()
    }

    private fun createPaymentsChannel() {
        val channel = NotificationChannel(
            PAYMENTS_CHANNEL_ID,
            getString(R.string.notifications_channel_payments),
            NotificationManager.IMPORTANCE_HIGH,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
