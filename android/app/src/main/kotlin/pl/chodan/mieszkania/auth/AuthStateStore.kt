package pl.chodan.mieszkania.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import pl.chodan.mieszkania.network.apiJson

/** Where the session tokens outlive the process; failures are logged, never thrown. */
interface TokenStore {
    /** The stored tokens, or null when there are none or they are unreadable (which also clears them). */
    suspend fun read(): AuthTokens?

    suspend fun write(tokens: AuthTokens)

    suspend fun clear()
}

/** Persists the session tokens as AES-256-GCM ciphertext (IV first) under a non-exportable Keystore key. */
@Singleton
class AuthStateStore @Inject constructor(@ApplicationContext context: Context) : TokenStore {

    private val dataStore = PreferenceDataStoreFactory.create {
        context.preferencesDataStoreFile(STORE_NAME)
    }

    override suspend fun read(): AuthTokens? = withContext(Dispatchers.IO) {
        try {
            dataStore.data.first()[AUTH_STATE_KEY]?.let { apiJson.decodeFromString<AuthTokens>(decrypt(it)) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Stored session is unreadable, clearing it: ${e::class.simpleName}")
            clear()
            null
        }
    }

    override suspend fun write(tokens: AuthTokens) {
        withContext(Dispatchers.IO) {
            try {
                val encrypted = encrypt(apiJson.encodeToString(tokens))
                dataStore.edit { it[AUTH_STATE_KEY] = encrypted }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Session could not be persisted, it lasts until the process ends", e)
            }
        }
    }

    override suspend fun clear() {
        withContext(Dispatchers.IO) {
            try {
                dataStore.edit { it.remove(AUTH_STATE_KEY) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Stored session could not be cleared", e)
            }
        }
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey) }
        return Base64.getEncoder().encodeToString(cipher.iv + cipher.doFinal(plainText.toByteArray()))
    }

    private fun decrypt(encoded: String): String {
        val bytes = Base64.getDecoder().decode(encoded)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, bytes, 0, GCM_IV_BYTES))
        }
        return String(cipher.doFinal(bytes, GCM_IV_BYTES, bytes.size - GCM_IV_BYTES))
    }

    private val secretKey: SecretKey by lazy { loadOrCreateKey() }

    private fun loadOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as SecretKey?)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            .apply { init(spec) }
            .generateKey()
    }

    private companion object {
        const val TAG = "AuthStateStore"
        const val STORE_NAME = "auth_state"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "auth_state_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
        val AUTH_STATE_KEY = stringPreferencesKey("auth_state")
    }
}
