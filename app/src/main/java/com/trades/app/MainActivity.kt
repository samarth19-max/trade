package com.trades.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.trades.app.data.AppDatabase
import com.trades.app.domain.ChartRange
import com.trades.app.domain.PortfolioFilters
import com.trades.app.ui.PortfolioViewModel
import com.trades.app.ui.screens.DashboardScreen
import com.trades.app.ui.screens.HoldingsScreen
import com.trades.app.ui.screens.StockChartScreen
import com.trades.app.ui.screens.TradingViewChartScreen
import com.trades.app.ui.theme.TradesTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

@Composable
private fun RootHost(vm: PortfolioViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    var chartRange by remember { mutableStateOf(ChartRange.ALL) }

    // Hardware back returns to the previous screen (the Holdings tab) instead
    // of finishing the activity; on the first tab it falls through to the
    // default behavior and exits the app.
    androidx.activity.compose.BackHandler(enabled = tab != 0) { tab = 0 }

    // Live loop, visible-only: runs every second while the app is in the
    // foreground (ON_RESUME), and does nothing when closed — no background work.
    val lifecycler = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycler) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                // app visible: start ticking
            } else if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                // app closed/backgrounded
            }
        }
        lifecycler.lifecycle.addObserver(observer)
        onDispose { lifecycler.lifecycle.removeObserver(observer) }
    }
    androidx.compose.runtime.LaunchedEffect(lifecycler) {
        while (true) {
            if (lifecycler.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) {
                vm.refreshTick()
                kotlinx.coroutines.delay(1_000)
            } else {
                kotlinx.coroutines.delay(500)
            }
        }
    }
    val positions by vm.positions.collectAsState()
    val filter by vm.filter.collectAsState()
    val selectedSymbol by vm.selectedSymbol.collectAsState()
    val chartSeries by vm.chartSeries.collectAsState()
    val news by vm.newsFlow.collectAsState()
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Holdings") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Dashboard") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Chart") })
        }
        when (tab) {
            0 -> HoldingsScreen(
                positions = PortfolioFilters.apply(positions, filter),
                filter = filter,
                onFilterChange = { vm.filter.value = it },
                onRenameList = { id, name -> vm.renameList(id, name) },
                onOpenStock = { vm.openChart(it); tab = 2 },
            )
            1 -> DashboardScreen(positions)
            else -> {
                val symbol = selectedSymbol
                var tvEngine by remember { mutableStateOf(false) }
                if (symbol != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            FilterChip(selected = !tvEngine, onClick = { tvEngine = false }, label = { Text("native-canvas") })
                            FilterChip(selected = tvEngine, onClick = { tvEngine = true }, label = { Text("tradingview") })
                        }
                        if (tvEngine) {
                            TradingViewChartScreen(symbol = symbol, series = chartSeries, selectedRange = chartRange)
                        } else {
                            StockChartScreen(
                                symbol = symbol,
                                series = chartSeries,
                                selectedRange = chartRange,
                                onRangeSelected = { chartRange = it; vm.loadHistory(symbol, it) },
                                onBack = { tab = 0 },
                                news = news,
                            )
                        }
                    }
                } else Text("Tap a holding to open its chart", Modifier.padding(16.dp))
            }
        }
    }
}
