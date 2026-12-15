@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.mbda.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.mbda.MainViewModel
import com.example.mbda.R
import com.example.mbda.config.AppConfig
import com.example.mbda.data.Account
import com.example.mbda.data.PrestagedTx
import com.example.mbda.data.TxType

@Composable
fun ScreenScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = {
                if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            },
            actions = actions,
        )
    }) { pad -> Column(Modifier.padding(pad).padding(16.dp).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp), content = content) }
}

@Composable
private fun Status(vm: MainViewModel) {
    if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

// ---------------------------------------------------------------- Login
@Composable
fun LoginScreen(vm: MainViewModel, onSettings: () -> Unit, onDone: () -> Unit) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.let { vm.onOidcResult(it, onDone) }
    }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { if (AppConfig.demoMode) onDone() }
    ScreenScaffold(stringResource(R.string.app_name), actions = {
        IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, null) }
    }) {
        if (AppConfig.useOAuth) {
            Button(onClick = { vm.beginOidc { launcher.launch(it) } }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.button_authenticate))
            }
        } else {
            OutlinedTextField(user, { user = it }, label = { Text(stringResource(R.string.app_username)) },
                singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(pass, { pass = it }, label = { Text(stringResource(R.string.app_password)) },
                singleLine = true, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
            Button(onClick = { vm.basicLogin(user, pass, onDone) }, enabled = user.isNotBlank() && pass.isNotBlank(),
                modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.app_login)) }
        }
        Status(vm)
    }
}

// ---------------------------------------------------------------- Accounts
@Composable
fun AccountsScreen(vm: MainViewModel, onSelect: (Account) -> Unit, onMap: () -> Unit, onSettings: () -> Unit, onLogout: () -> Unit) {
    LaunchedEffect(Unit) { vm.loadAccounts() }
    ScreenScaffold(stringResource(R.string.app_accounts), actions = {
        IconButton(onClick = onMap) { Icon(Icons.Default.LocationOn, stringResource(R.string.app_map)) }
        IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, stringResource(R.string.app_settings)) }
        IconButton(onClick = onLogout) { Icon(Icons.Default.ExitToApp, stringResource(R.string.app_logout)) }
    }) {
        Status(vm)
        if (vm.accounts.isEmpty() && !vm.busy) Text(stringResource(R.string.app_no_accounts))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.accounts) { a ->
                Card(Modifier.fillMaxWidth().clickable { onSelect(a) }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(a.label.ifBlank { a.accountType }, style = MaterialTheme.typography.titleMedium)
                        Text(a.accountNumber)
                        a.balance?.let { Text("%,.2f %s".format(it, a.currency)) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Select transaction (iOS "cardless" action sheet)
@Composable
fun SelectTransactionScreen(
    vm: MainViewModel, onBack: () -> Unit, onScan: () -> Unit,
    onPrestage: (TxType) -> Unit, onShow: (PrestagedTx) -> Unit,
) {
    ScreenScaffold(stringResource(R.string.cardless_actionsheet_title), onBack) {
        Text(vm.selected?.accountNumber.orEmpty())
        Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cardless_actionsheet_cardless)) }
        Button(onClick = { onPrestage(TxType.CASH_IN) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.cardless_actionsheet_prestage_cashin))
        }
        Button(onClick = { onPrestage(TxType.CASH_OUT) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.cardless_actionsheet_prestage_cashout))
        }
        Status(vm)
        if (vm.saved.isNotEmpty()) {
            Text(stringResource(R.string.app_saved_tx), style = MaterialTheme.typography.titleMedium)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.saved) { tx ->
                    Card(Modifier.fillMaxWidth().clickable { onShow(tx) }) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (tx.type == TxType.CASH_IN.name) stringResource(R.string.transaction_name_cash_deposit)
                                     else stringResource(R.string.transaction_name_withdrawal))
                                Text("%.2f %s".format(tx.amount, tx.currency))
                            }
                            IconButton(onClick = { vm.delete(tx) }) { Icon(Icons.Default.Delete, stringResource(R.string.app_delete)) }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Amount selection
@Composable
fun AmountScreen(vm: MainViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    val title = if (vm.draftType == TxType.CASH_IN) R.string.prestage_chashin_amount_selection_title
                else R.string.prestage_chashout_amount_selection_title
    ScreenScaffold(stringResource(title), onBack) {
        OutlinedTextField(vm.amount, { vm.amount = it }, label = { Text("${stringResource(R.string.prestage_amount)} (${AppConfig.currency})") },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(vm.phone, { vm.phone = it }, label = { Text(stringResource(R.string.prestage_phone_number)) },
            supportingText = { Text(stringResource(R.string.prestage_phone_number_hint)) },
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Phone),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = onNext, enabled = (vm.amount.replace(',', '.').toDoubleOrNull() ?: 0.0) > 0.0,
            modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.button_next)) }
    }
}

// ---------------------------------------------------------------- Secure code (4 digits)
@Composable
fun SecureCodeScreen(vm: MainViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    val title = if (vm.draftType == TxType.CASH_IN) R.string.prestage_cashin_secure_code_title
                else R.string.prestage_cashout_secure_code_title
    ScreenScaffold(stringResource(R.string.prestage_secure_code), onBack) {
        Text(stringResource(title))
        OutlinedTextField(vm.secureCode, { if (it.length <= 4 && it.all(Char::isDigit)) vm.secureCode = it },
            label = { Text(stringResource(R.string.prestage_secure_code_hint)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(onClick = { vm.createPrestage(onDone) }, enabled = vm.secureCode.length == 4 && !vm.busy,
            modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.prestage_button_confirm)) }
        Status(vm)
    }
}

// ---------------------------------------------------------------- Show transaction code (QR + digits)
@Composable
fun TxCodeScreen(vm: MainViewModel, onFinish: () -> Unit) {
    val tx = vm.result
    ScreenScaffold(stringResource(R.string.prestage_your_transaction_code), onFinish) {
        if (tx != null) {
            val bmp = remember(tx.transactionCode) { QrCode.bitmap(tx.transactionCode, 640) }
            androidx.compose.foundation.Image(bmp.asImageBitmap(), null, Modifier.size(260.dp).align(Alignment.CenterHorizontally))
            Text(tx.transactionCode, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text("%.2f %s".format(tx.amount, tx.currency), modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(stringResource(R.string.prestage_please_remember_code))
        }
        Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.button_finish)) }
    }
}

// ---------------------------------------------------------------- Map / ATM locations
@Composable
fun MapScreen(vm: MainViewModel, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        var lat: Double? = null; var lng: Double? = null
        if (granted) {
            val lm = ctx.getSystemService(android.content.Context.LOCATION_SERVICE) as android.location.LocationManager
            @Suppress("MissingPermission")
            lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }?.let { lat = it.latitude; lng = it.longitude }
        }
        vm.loadLocations(lat, lng)
    }
    LaunchedEffect(Unit) { permission.launch(android.Manifest.permission.ACCESS_FINE_LOCATION) }
    ScreenScaffold(stringResource(R.string.app_map), onBack) {
        Status(vm)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.locations) { l ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(l.name, style = MaterialTheme.typography.titleMedium); Text(l.address) }
                        TextButton(onClick = {
                            // iOS opened maps.apple.com/?daddr=lat,lng ; Android equivalent:
                            val uri = Uri.parse("geo:${l.latitude},${l.longitude}?q=${l.latitude},${l.longitude}(${Uri.encode(l.name)})")
                            ctx.startActivity(Intent(Intent.ACTION_VIEW, uri))
                        }) { Text(stringResource(R.string.app_directions)) }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Settings (iOS Settings.bundle)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    ScreenScaffold(stringResource(R.string.app_settings), onBack) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AppConfig.specs) { s ->
                when (s.kind) {
                    AppConfig.Kind.TOGGLE -> {
                        var v by remember { mutableStateOf(AppConfig.bool(s.key)) }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(s.title, Modifier.weight(1f))
                            Switch(v, { v = it; AppConfig.putBool(s.key, it) })
                        }
                    }
                    AppConfig.Kind.TEXT -> {
                        var v by remember { mutableStateOf(AppConfig.string(s.key)) }
                        OutlinedTextField(v, { v = it; AppConfig.putString(s.key, it) }, label = { Text(s.title) },
                            singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}
