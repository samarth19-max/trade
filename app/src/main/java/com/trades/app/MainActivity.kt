package com.trades.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.trades.app.data.AppDatabase
import com.trades.app.ui.PortfolioViewModel
import com.trades.app.ui.RootHost
import com.trades.app.ui.theme.TradesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val db = AppDatabase.get(this)
        val vm = PortfolioViewModel(db)
        setContent {
            TradesTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RootHost(vm)
                }
            }
        }
    }
}
