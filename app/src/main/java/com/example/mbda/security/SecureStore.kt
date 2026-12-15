package com.example.mbda.security

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Replaces DNKeychainWrapper: tokens and saved transactions live in Keystore-backed encrypted prefs. */
class SecureStore(ctx: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        ctx, "mbda_secure",
        MasterKey.Builder(ctx).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private fun get(k: String) = prefs.getString(k, null)
    private fun put(k: String, v: String?) = prefs.edit().apply { if (v == null) remove(k) else putString(k, v) }.apply()

    var sessionToken: String?
        get() = get("sessionToken"); set(v) = put("sessionToken", v)
    var idToken: String?
        get() = get("idToken"); set(v) = put("idToken", v)
    var consumerId: String?
        get() = get("consumerId"); set(v) = put("consumerId", v)
    var basicAuth: String?
        get() = get("basicAuth"); set(v) = put("basicAuth", v)
    var savedTransactionsJson: String
        get() = get("savedTx") ?: "[]"; set(v) = put("savedTx", v)

    fun clearSession() { sessionToken = null; idToken = null; consumerId = null; basicAuth = null }
    val isLoggedIn get() = sessionToken != null || basicAuth != null
}
