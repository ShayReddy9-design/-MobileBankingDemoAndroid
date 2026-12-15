package com.example.mbda

import android.app.Application
import com.example.mbda.config.AppConfig
import com.example.mbda.security.SecureStore

class MbdaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppConfig.init(this)
        // iOS pref "delete.saved.transactions.at.startup" (default true)
        if (AppConfig.deleteSavedAtStartup) SecureStore(this).savedTransactionsJson = "[]"
    }
}
