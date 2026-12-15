package com.example.mbda.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.example.mbda.config.AppConfig
import com.example.mbda.security.SecureStore
import net.openid.appauth.*
import org.json.JSONObject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

/** Port of DNOpenIdConnectWrapper / DNOpenIdConfigProvider on top of AppAuth-Android (same library family as iOS). */
class OidcManager(ctx: Context, private val store: SecureStore) {
    private val service = AuthorizationService(ctx)
    private var config: AuthorizationServiceConfiguration? = null

    private suspend fun discover(): AuthorizationServiceConfiguration {
        config?.let { return it }
        val issuer = AppConfig.oauthServer
        require(issuer.isNotBlank()) { "OAuth2 login enabled, but no OAuth2 server URL set!" }
        return suspendCoroutine { c ->
            // fetches <issuer>/.well-known/openid-configuration
            AuthorizationServiceConfiguration.fetchFromIssuer(Uri.parse(issuer)) { cfg, ex ->
                if (cfg != null) { config = cfg; c.resume(cfg) }
                else c.resumeWithException(ex ?: IllegalStateException("OpenID discovery failed"))
            }
        }
    }

    suspend fun loginIntent(): Intent {
        val req = AuthorizationRequest.Builder(
            discover(), AppConfig.oauthClientId, ResponseTypeValues.CODE, Uri.parse(AppConfig.oauthRedirect)
        ).setScopes(AuthorizationRequest.Scope.OPENID, AuthorizationRequest.Scope.PROFILE).build()
        return service.getAuthorizationRequestIntent(req)
    }

    suspend fun handleLoginResult(data: Intent) = suspendCoroutine<Unit> { c ->
        val resp = AuthorizationResponse.fromIntent(data)
        val ex = AuthorizationException.fromIntent(data)
        if (resp == null) { c.resumeWithException(ex ?: IllegalStateException("Login cancelled")); return@suspendCoroutine }
        val auth: ClientAuthentication =
            if (AppConfig.oauthSecret.isBlank()) NoClientAuthentication.INSTANCE else ClientSecretBasic(AppConfig.oauthSecret)
        service.performTokenRequest(resp.createTokenExchangeRequest(), auth) { tr, e ->
            if (tr == null) { c.resumeWithException(e ?: IllegalStateException("Token exchange failed")); return@performTokenRequest }
            // ASSUMPTION: the ID token is the session token (iOS refers to the "openID token"). Switch to
            // tr.accessToken if your tm-om-api expects that.
            store.idToken = tr.idToken
            store.sessionToken = tr.idToken ?: tr.accessToken
            store.consumerId = tr.idToken?.let { claim(it, AppConfig.consumerIdClaim) }
            c.resume(Unit)
        }
    }

    suspend fun logoutIntent(): Intent? {
        val hint = store.idToken ?: return null
        val req = EndSessionRequest.Builder(discover())
            .setIdTokenHint(hint)
            .setPostLogoutRedirectUri(Uri.parse("mbda://localhost/OpenIdLogoutLanding.jsf"))
            .build()
        return service.getEndSessionRequestIntent(req)
    }

    fun dispose() = service.dispose()

    companion object {
        /** iOS DNJWTParser equivalent. */
        fun claim(jwt: String, name: String): String? = runCatching {
            val body = jwt.split(".")[1]
            val json = String(Base64.decode(body, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP))
            JSONObject(json).optString(name).takeIf { it.isNotEmpty() }
        }.getOrNull()
    }
}
