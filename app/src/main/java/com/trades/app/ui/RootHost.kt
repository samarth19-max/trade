package com.trades.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.trades.app.domain.PortfolioFilters
import com.trades.app.domain.PortfolioMath
import com.trades.app.ui.components.SnackMessages
import com.trades.app.ui.screens.AddHoldingDialog
import com.trades.app.ui.screens.DashboardScreen
import com.trades.app.ui.screens.HoldingsScreen
import com.trades.app.ui.screens.StockDetailScreen
import com.trades.app.ui.screens.WatchlistScreen

enum class RootTab(val label: String) { HOLDINGS("Holdings"), DASHBOARD("Overview"), LISTS("Lists") }

/**
 * Root navigator: three tabs (holdings / overview / lists), with the stock
 * detail as a full-screen destination on top of the holdings tab.
 */
@Composable
fun RootHost(vm: PortfolioViewModel) {
    val positions by vm.positions.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val summary = remember(positions) { PortfolioMath.summarize(positions) }
    val lists by vm.watchlists.collectAsStateWithLifecycle()
    val selected by vm.selectedSymbol.collectAsStateWithLifecycle()
    val chart by vm.chart.collectAsStateWithLifecycle()
    val selectedPosition by vm.selectedPosition.collectAsStateWithLifecycle()
    val news by vm.newsFlow.collectAsStateWithLifecycle()
    val refreshing by vm.refreshing.collectAsStateWithLifecycle()
    val marketOpen by vm.marketOpen.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    var tab by remember { mutableStateOf(RootTab.HOLDINGS) }
    var showAdd by remember { mutableStateOf(false) }

    // Refresh quotes whenever the app is (re)opened, then keep them fresh.
    LaunchedEffect(Unit) { vm.startLiveQuotes() }

    BackHandler(enabled = selected != null || tab != RootTab.HOLDINGS) {
        if (selected != null) vm.clearChartSelection() else tab = RootTab.HOLDINGS
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (selected != null) {
            StockDetailScreen(
                state = chart,
                position = selectedPosition,
                news = news,
                onRangeSelected = { vm.loadChart(selected!!, it) },
                onBack = { vm.clearChartSelection() },
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            )
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        RootTab.entries.forEach { entry ->
                            NavigationBarItem(
                                selected = tab == entry,
                                onClick = { tab = entry },
                                icon = {
                                    Icon(
                                        when (entry) {
                                            RootTab.HOLDINGS -> Icons.Rounded.AccountBalanceWallet
                                            RootTab.DASHBOARD -> Icons.Rounded.Insights
                                            RootTab.LISTS -> Icons.AutoMirrored.Rounded.ListAlt
                                        },
                                        contentDescription = entry.label,
                                    )
                                },
                                label = { Text(entry.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                },
            ) { padding ->
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    when (tab) {
                        RootTab.HOLDINGS -> HoldingsScreen(
                            positions = PortfolioFilters.apply(positions, filter),
                            summary = summary,
                            filter = filter,
                            refreshing = refreshing,
                            marketOpen = marketOpen,
                            onFilterChange = { vm.filter.value = it },
                            onOpenStock = { vm.openChart(it) },
                            onRefresh = { vm.refreshQuotes(force = true) },
                            onAddHolding = { showAdd = true },
                        )
                        RootTab.DASHBOARD -> DashboardScreen(positions = positions, summary = summary)
                        RootTab.LISTS -> WatchlistScreen(
                            lists = lists,
                            positions = positions,
                            onCreate = { vm.createList(it) },
                            onRename = { id, name -> vm.renameList(id, name) },
                            onDelete = { vm.deleteList(it) },
                        )
                    }
                }
            }
        }
        SnackMessages(
            message = message,
            onConsumed = { vm.consumeMessage() },
            modifier = Modifier
                .align(androidx.compose.ui.Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
        )
    }

    if (showAdd) {
        AddHoldingDialog(
            lists = lists,
            onDismiss = { showAdd = false },
            onConfirm = { listId, symbol, qty, price ->
                vm.addLot(listId, symbol, qty, price, System.currentTimeMillis())
                showAdd = false
            },
        )
    }
}
