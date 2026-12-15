package com.example.mbda.ui

import androidx.compose.runtime.Composable
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mbda.MainViewModel
import com.example.mbda.data.TxType

/** Navigation graph = iOS MainStoryboard flow:
 *  Login -> Accounts -> SelectTransaction -> AmountSelection -> SecureCode -> ShowTxCode
 *                                         \-> QRCodeScanning (cardless authentication)
 *  Accounts -> Map, Settings */
@Composable
fun AppRoot(vm: MainViewModel, activity: FragmentActivity) {
    val nav = rememberNavController()
    NavHost(nav, startDestination = if (vm.loggedIn) "accounts" else "login") {
        composable("login") {
            LoginScreen(vm, onSettings = { nav.navigate("settings") }) {
                nav.navigate("accounts") { popUpTo("login") { inclusive = true } }
            }
        }
        composable("accounts") {
            AccountsScreen(vm,
                onSelect = { vm.select(it); nav.navigate("selectTx") },
                onMap = { nav.navigate("map") },
                onSettings = { nav.navigate("settings") },
                onLogout = { vm.logout(); nav.navigate("login") { popUpTo("accounts") { inclusive = true } } })
        }
        composable("selectTx") {
            SelectTransactionScreen(vm, onBack = { nav.popBackStack() },
                onScan = { nav.navigate("scan") },
                onPrestage = { vm.startDraft(it); nav.navigate("amount") },
                onShow = { vm.show(it); nav.navigate("txCode") })
        }
        composable("amount") { AmountScreen(vm, { nav.popBackStack() }) { nav.navigate("secureCode") } }
        composable("secureCode") {
            SecureCodeScreen(vm, { nav.popBackStack() }) {
                nav.navigate("txCode") { popUpTo("selectTx") }
            }
        }
        composable("txCode") { TxCodeScreen(vm, { nav.popBackStack("selectTx", false) }) }
        composable("scan") { ScanScreen(vm, activity) { nav.popBackStack() } }
        composable("map") { MapScreen(vm) { nav.popBackStack() } }
        composable("settings") { SettingsScreen { nav.popBackStack() } }
    }
}
