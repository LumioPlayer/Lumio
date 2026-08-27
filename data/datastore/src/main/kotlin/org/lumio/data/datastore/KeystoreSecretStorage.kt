package org.lumio.data.datastore

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hardware-backed encrypted credential store using Android Keystore MasterKey.
 * Stores sensitive network credentials (e.g. SMB credentials).
 */
@Singleton
class KeystoreSecretStorage @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val encryptedPrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            "lumio_secure_secrets",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun saveSecret(key: String, secret: String) {
        encryptedPrefs.edit().putString(key, secret).apply()
    }

    fun getSecret(key: String): String? {
        return encryptedPrefs.getString(key, null)
    }

    fun removeSecret(key: String) {
        encryptedPrefs.edit().remove(key).apply()
    }

    fun clearAllSecrets() {
        encryptedPrefs.edit().clear().apply()
    }
}
