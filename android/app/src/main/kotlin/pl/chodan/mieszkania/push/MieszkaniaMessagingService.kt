package pl.chodan.mieszkania.push

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import pl.chodan.mieszkania.MainActivity
import pl.chodan.mieszkania.R
import pl.chodan.mieszkania.ui.format.toApiMonth

private const val TAG = "MessagingService"

/** The backend sends data-only messages, so every notification is built here, in the foreground too. */
@AndroidEntryPoint
class MieszkaniaMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var pushRegistrar: PushRegistrar

    @Inject
    lateinit var pushDisplayGate: PushDisplayGate

    override fun onNewToken(token: String) {
        pushRegistrar.onNewToken(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val push = parsePaymentConfirmed(message.data)
        if (null == push) {
            // Only the type is logged: the rest of the data names a tenant.
            Log.w(TAG, "Push ignored, type=${message.data["type"]}")
            return
        }
        // Blocking is intended: this runs on an FCM worker thread, and the process may be dropped once it returns.
        if (runBlocking { pushDisplayGate.mayShow() }) {
            show(push)
        } else {
            Log.i(TAG, "Push dropped, there is no live session")
        }
    }

    /** Without the notification permission the system drops the notification silently. */
    private fun show(push: PaymentConfirmedPush) {
        val body = paymentConfirmedBody(push)
        val text = getString(body.id, *body.args.toTypedArray())
        val notification = NotificationCompat.Builder(this, PAYMENTS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.notifications_payment_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openPaymentsIntent(push))
            .setAutoCancel(true)
            .build()
        getSystemService(NotificationManager::class.java).notify(push.paymentId, notification)
    }

    private fun openPaymentsIntent(push: PaymentConfirmedPush): PendingIntent {
        // With singleTop, CLEAR_TOP hands the tap to the running activity (onNewIntent) even when something such as
        // the permission dialog lies over it, instead of dropping the intent or stacking a second activity.
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(EXTRA_OPEN_PAYMENTS, true)
            .putExtra(EXTRA_MONTH, toApiMonth(push.month))
        return PendingIntent.getActivity(
            this,
            push.paymentId,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }
}
