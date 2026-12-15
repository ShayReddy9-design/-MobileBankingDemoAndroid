package com.example.mbda.config

import android.content.Context
import android.content.SharedPreferences

/**
 * Port of iOS Settings.bundle/Root.plist. Same preference keys, same defaults.
 * On iOS these appear in the system Settings app; on Android they are edited in-app (SettingsScreen).
 */
object AppConfig {
    private lateinit var prefs: SharedPreferences
    fun init(ctx: Context) { prefs = ctx.getSharedPreferences("mbda_config", Context.MODE_PRIVATE) }

    enum class Kind { TEXT, TOGGLE }
    data class Spec(val key: String, val title: String, val kind: Kind, val default: Any)

    const val OWNER_PHONE = "configuration.owner.phone.number"
    const val EXTERNAL_CUSTOMER_ID = "configuration.external.customer.id"
    const val DEMO_MODE = "configuration.demo.mode"
    const val REGISTER_PUSH = "configuration.register.for.remote.notifications"
    const val SERVER_URL = "configuration.server.url"
    const val USE_OAUTH = "configuration.use.oauth2.based.login"
    const val OAUTH_SERVER = "configuration.oauth2.server.url"
    const val OAUTH_SECRET = "configuration.oauth2.client.secret"
    const val OAUTH_CLIENT_ID = "configuration.oauth2.client.id"
    const val OAUTH_REDIRECT = "configuration.oauth2.redirect.url"
    const val CONSUMER_ID_CLAIM = "configuration.tm-om.consumer.id"
    const val DIAGNOSTICS = "enable.diagnostic.data.preference"
    const val BIOMETRIC_AUTH = "enable.touch.id.autorization.preference"
    const val DELETE_SAVED = "delete.saved.transactions.at.startup"
    const val CURRENCY = "configuration.client.currency"

    val specs = listOf(
        Spec(OWNER_PHONE, "Own phone number", Kind.TEXT, "0000"),
        Spec(EXTERNAL_CUSTOMER_ID, "External CustomerID", Kind.TEXT, "4711"),
        Spec(DEMO_MODE, "Demo mode", Kind.TOGGLE, false),
        Spec(REGISTER_PUSH, "Register for remote notifications", Kind.TOGGLE, true),
        Spec(SERVER_URL, "TE server URL", Kind.TEXT, "https://as.blackscience.de/tm-om-api/v4"),
        Spec(USE_OAUTH, "Use openID login", Kind.TOGGLE, false),
        Spec(OAUTH_SERVER, "openId provider URL", Kind.TEXT,
            "https://login.microsoftonline.com/52846f0f-bc96-4a36-939b-f4d04bb473a0/v2.0"),
        Spec(OAUTH_SECRET, "openId Client Secret", Kind.TEXT, ""),
        Spec(OAUTH_CLIENT_ID, "openId provider client or app ID", Kind.TEXT, "f0581b82-9c33-4553-bf28-d40f4326ab9c"),
        Spec(OAUTH_REDIRECT, "openId redirect URL", Kind.TEXT, "mbda://localhost/OpenIdAuthenticationLanding.jsf"),
        Spec(CONSUMER_ID_CLAIM, "openId claim for consumerId", Kind.TEXT, "preferred_username"),
        Spec(CURRENCY, "Client currency", Kind.TEXT, "EUR"),
        Spec(DIAGNOSTICS, "Collect diagnostic data", Kind.TOGGLE, false),
        Spec(BIOMETRIC_AUTH, "Use biometric authorization", Kind.TOGGLE, true),
        Spec(DELETE_SAVED, "Delete saved data at startup", Kind.TOGGLE, true),
    )

    private fun spec(key: String) = specs.first { it.key == key }
    fun string(key: String): String = prefs.getString(key, spec(key).default as String) ?: ""
    fun bool(key: String): Boolean = prefs.getBoolean(key, spec(key).default as Boolean)
    fun putString(key: String, v: String) = prefs.edit().putString(key, v).apply()
    fun putBool(key: String, v: Boolean) = prefs.edit().putBoolean(key, v).apply()

    val ownerPhone get() = string(OWNER_PHONE)
    val externalCustomerId get() = string(EXTERNAL_CUSTOMER_ID)
    val demoMode get() = bool(DEMO_MODE)
    val serverUrl get() = string(SERVER_URL)
    val useOAuth get() = bool(USE_OAUTH)
    val oauthServer get() = string(OAUTH_SERVER)
    val oauthSecret get() = string(OAUTH_SECRET)
    val oauthClientId get() = string(OAUTH_CLIENT_ID)
    val oauthRedirect get() = string(OAUTH_REDIRECT)
    val consumerIdClaim get() = string(CONSUMER_ID_CLAIM)
    val currency get() = string(CURRENCY)
    val biometricAuth get() = bool(BIOMETRIC_AUTH)
    val deleteSavedAtStartup get() = bool(DELETE_SAVED)
}
