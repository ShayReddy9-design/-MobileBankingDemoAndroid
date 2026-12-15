package com.example.mbda.data

import com.example.mbda.config.AppConfig
import com.example.mbda.security.SecureStore
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.*
import android.util.Base64

/**
 * Port of the iOS TMOMApi client (base URL default ".../tm-om-api/v4").
 *
 * !! The HTTP paths below are ASSUMED. The compiled iOS binary exposes the operation names and the
 * !! "Dn-Tm-Omapi-*" header names, but not the URL templates. Compare each @GET/@POST path with your
 * !! server's OpenAPI spec and adjust. Operation names are kept identical to the iOS selectors.
 */
interface TmOmApi {
    @GET("accounts") suspend fun getAccounts(): List<Account>
    @POST("prestaged/deposits") suspend fun createDeposit(@Body r: PrestageRequest): PrestagedTx
    @POST("prestaged/cashouts") suspend fun createPrestageCashout(@Body r: PrestageRequest): PrestagedTx
    @GET("prestaged") suspend fun getPrestagedTransactions(@Query("accountNumber") account: String): List<PrestagedTx>
    @DELETE("prestaged/{ref}") suspend fun deletePrestagedTransaction(@Path("ref") referenceId: String)
    @POST("locations/search") suspend fun getLocations(@Body r: LocationsRequest): List<AtmLocation>
    @POST("payments/authorize") suspend fun authorizePayment(@Body r: AuthorizeRequest)
}

object ApiFactory {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    fun create(store: SecureStore): TmOmApi {
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val b = chain.request().newBuilder()
            // Same header names as iOS
            if (AppConfig.oauthSecret.isNotBlank()) b.header("Dn-Tm-Omapi-Client-Secret", AppConfig.oauthSecret)
            store.sessionToken?.let { b.header("Dn-Tm-Omapi-Session-Token", it) }
            store.consumerId?.let { b.header("Dn-Tm-Omapi-Consumer-Id", it) }
            store.basicAuth?.let { b.header("Authorization", "Basic $it") }
            chain.proceed(b.build())
        }.build()
        val base = AppConfig.serverUrl.trimEnd('/') + "/"
        return Retrofit.Builder().baseUrl(base).client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build().create(TmOmApi::class.java)
    }

    /** iOS createBasicAuthTokenWithUsername:password: */
    fun basicToken(user: String, pass: String): String =
        Base64.encodeToString("$user:$pass".toByteArray(), Base64.NO_WRAP)
}
