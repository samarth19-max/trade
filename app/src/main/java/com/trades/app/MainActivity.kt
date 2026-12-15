package com.trades.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.trades.app.data.AppDatabase
import com.trades.app.ui.PortfolioViewModel
import com.trades.app.ui.RootHost
import com.trades.app.ui.theme.TradesTheme

class MainActivity : ComponentActivity() {
    // A real ViewModel survives rotation and process-level config changes, so
    // the selected stock, filters and live loop are not reset on rotation.
    private val vm: PortfolioViewModel by viewModels {
        viewModelFactory {
            initializer { PortfolioViewModel(AppDatabase.get(applicationContext)) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = LocalContext.current.getSharedPreferences("settings", MODE_PRIVATE)
            var themeMode by remember { mutableStateOf(prefs.getString("theme", "system") ?: "system") }
            val dark = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            TradesTheme(dark = dark) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RootHost(
                        vm = vm,
                        themeMode = themeMode,
                        onThemeChange = { mode ->
                            themeMode = mode
                            prefs.edit().putString("theme", mode).apply()
                        },
                    )
                }
            }
        }
    }
}
