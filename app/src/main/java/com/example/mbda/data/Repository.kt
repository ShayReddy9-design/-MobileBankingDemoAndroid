package com.example.mbda.data

import com.example.mbda.config.AppConfig
import com.example.mbda.security.SecureStore
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import kotlin.random.Random

/** Single place for business calls. Demo mode (iOS: configuration.demo.mode) never touches the network. */
class Repository(private val store: SecureStore) {
    private val api get() = ApiFactory.create(store)
    private val demo get() = AppConfig.demoMode

    suspend fun accounts(): List<Account> =
        if (demo) listOf(
            Account("DE0012345678", "Checking", "Giro", AppConfig.currency, 2450.75),
            Account("DE0087654321", "Savings", "Sparkonto", AppConfig.currency, 10200.0),
        ) else api.getAccounts()

    suspend fun prestage(type: TxType, account: Account, amount: Double, secureCode: String, phone: String): PrestagedTx {
        val req = PrestageRequest(account.accountNumber, amount, AppConfig.currency, secureCode, phone, isMsisdn = true)
        val tx = when {
            demo -> dummyTx(type, req)                       // iOS: createDummyTransactionWithDate:codeLength:
            type == TxType.CASH_IN -> api.createDeposit(req)
            else -> api.createPrestageCashout(req)
        }
        saveLocal(tx)
        return tx
    }

    suspend fun delete(tx: PrestagedTx) {
        if (!demo) api.deletePrestagedTransaction(tx.referenceId)
        writeLocal(saved().filterNot { it.referenceId == tx.referenceId })
    }

    suspend fun locations(lat: Double?, lng: Double?): List<AtmLocation> =
        if (demo) listOf(
            AtmLocation("1", "Demo ATM Paderborn", "Heinz-Nixdorf-Ring 1", 51.7189, 8.7575),
            AtmLocation("2", "Demo ATM Berlin", "Alexanderplatz 1", 52.5219, 13.4132),
        ) else api.getLocations(LocationsRequest(lat, lng))

    suspend fun authorizePayment(end2endId: String) {
        if (!demo) api.authorizePayment(AuthorizeRequest(end2endId))
    }

    // ---- local saved transactions (iOS: saved prestaged transactions list) ----
    private val json = Json { ignoreUnknownKeys = true }
    fun saved(): List<PrestagedTx> = runCatching {
        json.decodeFromString<List<PrestagedTx>>(store.savedTransactionsJson)
    }.getOrDefault(emptyList())
    private fun writeLocal(l: List<PrestagedTx>) { store.savedTransactionsJson = json.encodeToString(l) }
    private fun saveLocal(tx: PrestagedTx) = writeLocal(saved() + tx)

    private fun dummyTx(type: TxType, r: PrestageRequest) = PrestagedTx(
        referenceId = "demo-" + Random.nextInt(100000, 999999),
        type = type.name, amount = r.amount, currency = r.currency, accountNumber = r.accountNumber,
        transactionCode = (1..8).joinToString("") { Random.nextInt(10).toString() },
        createdAt = Instant.now().toString(),
    )
}
