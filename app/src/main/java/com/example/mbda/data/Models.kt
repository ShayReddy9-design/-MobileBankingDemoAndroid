package com.example.mbda.data

import kotlinx.serialization.Serializable

enum class TxType { CASH_IN, CASH_OUT }

@Serializable
data class Account(
    val accountNumber: String,
    val accountType: String = "",
    val label: String = "",
    val currency: String = "EUR",
    val balance: Double? = null,
)

/** Result of createPrestageCashout / createDeposit (iOS: DNMobileCashTransaction). */
@Serializable
data class PrestagedTx(
    val referenceId: String,
    val type: String,               // TxType.name
    val amount: Double,
    val currency: String,
    val accountNumber: String,
    val transactionCode: String,
    val createdAt: String = "",
)

@Serializable
data class PrestageRequest(
    val accountNumber: String,
    val amount: Double,
    val currency: String,
    val secureCode: String? = null,
    val msisdnOrMail: String? = null,
    val isMsisdn: Boolean = true,
)

@Serializable
data class AtmLocation(
    val id: String,
    val name: String,
    val address: String = "",
    val latitude: Double,
    val longitude: Double,
)

@Serializable
data class LocationsRequest(val latitude: Double?, val longitude: Double?, val rangeKm: Int = 25)

@Serializable
data class AuthorizeRequest(val end2endId: String)
