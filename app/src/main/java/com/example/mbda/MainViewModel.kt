package com.example.mbda

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.fragment.app.FragmentActivity
import com.example.mbda.auth.OidcManager
import com.example.mbda.config.AppConfig
import com.example.mbda.data.*
import com.example.mbda.security.BiometricAuth
import com.example.mbda.security.SecureStore
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SecureStore(app)
    private val repo = Repository(store)
    private val oidc = OidcManager(app, store)

    var loggedIn by mutableStateOf(AppConfig.demoMode || store.isLoggedIn)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var info by mutableStateOf<String?>(null)

    var accounts by mutableStateOf<List<Account>>(emptyList())
    var selected by mutableStateOf<Account?>(null)

    // draft transaction (AmountSelection -> SecureCode -> ShowTxCode)
    var draftType by mutableStateOf(TxType.CASH_OUT)
    var amount by mutableStateOf("")
    var phone by mutableStateOf(AppConfig.ownerPhone)
    var secureCode by mutableStateOf("")
    var result by mutableStateOf<PrestagedTx?>(null)
    var saved by mutableStateOf<List<PrestagedTx>>(emptyList())
    var locations by mutableStateOf<List<AtmLocation>>(emptyList())

    private fun work(block: suspend () -> Unit) = viewModelScope.launch {
        busy = true; error = null
        try { block() } catch (e: Exception) { error = e.message ?: e.toString() } finally { busy = false }
    }

    // ---- login ----
    fun beginOidc(launch: (Intent) -> Unit) { work { launch(oidc.loginIntent()) } }
    fun onOidcResult(data: Intent, done: () -> Unit) { work { oidc.handleLoginResult(data); loggedIn = true; done() } }
    fun basicLogin(user: String, pass: String, done: () -> Unit) {
        store.basicAuth = ApiFactory.basicToken(user, pass); store.consumerId = user
        loggedIn = true; done()
    }
    fun logout() { store.clearSession(); accounts = emptyList(); selected = null; loggedIn = false }

    // ---- accounts / transactions ----
    fun loadAccounts() { work { accounts = repo.accounts() } }
    fun select(a: Account) { selected = a; saved = repo.saved().filter { it.accountNumber == a.accountNumber } }
    fun startDraft(type: TxType) { draftType = type; amount = ""; secureCode = ""; phone = AppConfig.ownerPhone }

    fun createPrestage(done: () -> Unit) {
        val acc = selected ?: return
        val value = amount.replace(',', '.').toDoubleOrNull() ?: run { error = "Invalid amount"; return }
        work {
            result = repo.prestage(draftType, acc, value, secureCode, phone)
            saved = repo.saved().filter { it.accountNumber == acc.accountNumber }
            done()
        }
    }
    fun show(tx: PrestagedTx) { result = tx }
    fun delete(tx: PrestagedTx) { work { repo.delete(tx); saved = saved.filterNot { it.referenceId == tx.referenceId } } }

    // ---- cardless authentication: scanned ATM QR -> biometric -> authorize ----
    fun authorizeScanned(activity: FragmentActivity, payload: String, title: String, okMessage: String, done: () -> Unit) {
        val go = { work { repo.authorizePayment(payload); info = okMessage; done() }; Unit }
        if (AppConfig.biometricAuth) BiometricAuth.prompt(activity, title) { ok -> if (ok) go() } else go()
    }

    fun loadLocations(lat: Double?, lng: Double?) { work { locations = repo.locations(lat, lng) } }

    override fun onCleared() { oidc.dispose() }
}
