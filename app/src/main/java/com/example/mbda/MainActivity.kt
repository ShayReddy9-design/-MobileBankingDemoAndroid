package com.example.mbda

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.fragment.app.FragmentActivity
import com.example.mbda.ui.AppRoot

// FragmentActivity (not plain ComponentActivity) because BiometricPrompt requires it.
class MainActivity : FragmentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme()) { AppRoot(vm, this) }
        }
    }
}
