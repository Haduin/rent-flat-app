package pl.chodan.mieszkania.push

import com.google.firebase.messaging.FirebaseMessaging
import javax.inject.Inject
import kotlinx.coroutines.tasks.await

interface FcmTokenSource {
    suspend fun token(): String

    suspend fun deleteToken()
}

/** Firebase is looked up on each call: without `google-services.json` it is not initialised and the lookup throws. */
class FirebaseFcmTokenSource @Inject constructor() : FcmTokenSource {

    override suspend fun token(): String = FirebaseMessaging.getInstance().token.await()

    override suspend fun deleteToken() {
        FirebaseMessaging.getInstance().deleteToken().await()
    }
}
