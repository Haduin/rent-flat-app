package pl.chodan.mieszkania.push

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

private const val TAG = "PermissionStore"
private const val STORE_NAME = "notification_permission"
private val ASKED_KEY = booleanPreferencesKey("asked")

/** Remembers that this install has asked for the notification permission; failures are logged, never thrown. */
interface NotificationPermissionStore {
    suspend fun wasAsked(): Boolean

    suspend fun markAsked()
}

/** Separate from the session store, so logging out does not make the app ask again. */
@Singleton
class DataStoreNotificationPermissionStore @Inject constructor(
    @ApplicationContext context: Context,
) : NotificationPermissionStore {

    private val dataStore = PreferenceDataStoreFactory.create {
        context.preferencesDataStoreFile(STORE_NAME)
    }

    /** An unreadable store counts as asked: asking twice is worse than not asking. */
    override suspend fun wasAsked(): Boolean = try {
        true == dataStore.data.first()[ASKED_KEY]
    } catch (e: IOException) {
        Log.w(TAG, "Permission flag is unreadable", e)
        true
    }

    override suspend fun markAsked() {
        try {
            dataStore.edit { it[ASKED_KEY] = true }
        } catch (e: IOException) {
            Log.w(TAG, "Permission flag could not be saved", e)
        }
    }
}
