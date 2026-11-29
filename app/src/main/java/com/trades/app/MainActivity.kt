package com.trades.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.trades.app.data.AppDatabase
import com.trades.app.data.SettingsRepository
import com.trades.app.data.ThemeMode
import com.trades.app.ui.PortfolioViewModel
import com.trades.app.ui.screens.InsightsScreen
import com.trades.app.ui.screens.MarketsScreen
import com.trades.app.ui.screens.PortfolioScreen
import com.trades.app.ui.screens.StockDetailScreen
import com.trades.app.ui.theme.TradesTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val db = AppDatabase.get(this)
        val settings = SettingsRepository(this)
        val vm = PortfolioViewModel(db, settings)
        vm.seedDemoIfEmpty()
        setContent {
            val themeMode by settings.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val dark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Keep system-bar icon contrast in sync with the chosen theme,
            // not just the OS dark mode.
            LaunchedEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { dark },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { dark },
                )
            }
            TradesTheme(dark = dark) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppRoot(vm, settings)
                }
            }
        }
    }
}

/** Drawer destinations, in order (indices match `tab`). */
private val DRAWER_ITEMS = listOf(
    Triple("Markets", Icons.Filled.CandlestickChart, 0),
    Triple("Portfolio", Icons.Filled.AccountBalanceWallet, 1),
    Triple("Insights", Icons.Filled.PieChart, 2),
    Triple("Daily summary", Icons.Filled.Summarize, 3),
    Triple("Settings", Icons.Filled.Settings, 4),
)

private val SCREEN_TITLES = listOf("Markets", "Portfolio", "Insights", "Daily summary", "Settings")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot(vm: PortfolioViewModel, settings: SettingsRepository) {
    var tab by remember { mutableIntStateOf(0) }
    var addSheetOpen by remember { mutableStateOf(false) }
    var chartRange by remember { mutableStateOf(com.trades.app.domain.ChartRange.ALL) }

    val context = androidx.compose.ui.platform.LocalContext.current
    // Re-arm the background alert worker on cold start if the user left it on.
    LaunchedEffect(Unit) {
        if (settings.alertsEnabled.first() == true) {
            com.trades.app.sync.PriceSyncWorker.schedule(androidx.work.WorkManager.getInstance(context))
        }
    }

    val lifecycler = LocalLifecycleOwner.current

    // Live loop: quotes every 10s while the app is in the foreground. 10s (not
    // 2s) keeps the app well inside Yahoo's per-IP rate limits on mobile
    // carriers — polling faster than that gets the whole app HTTP-429'd and
    // charts fall back to cached data. The VM also gates on NSE market hours
    // so off-hours ticks are no-ops.
    LaunchedEffect(lifecycler) {
        while (isActive) {
            if (lifecycler.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                vm.refreshTick()
                delay(10_000)
            } else {
                delay(2_000)
            }
        }
    }

    val positions by vm.positions.collectAsState()
    val indices by vm.indices.collectAsState()
    val indexSeries by vm.indexSeries.collectAsState()
    val movers by vm.movers.collectAsState()
    val filter by vm.filter.collectAsState()
    val watchlists by vm.watchlists.collectAsState()
    val selectedSymbol by vm.selectedSymbol.collectAsState()
    val chartSeries by vm.chartSeries.collectAsState()
    val chartIsSample by vm.chartIsSample.collectAsState()
    val chartIsCached by vm.chartIsCached.collectAsState()
    val news by vm.newsFlow.collectAsState()
    val selectedInfo by vm.selectedInfo.collectAsState()

    // Stock detail overlays any tab, like a pushed Paytm Money stock page.
    val openStock: (String) -> Unit = { sym ->
        vm.openChart(sym)
    }
    BackHandler(enabled = selectedSymbol != null) { vm.selectedSymbol.value = null }
    if (selectedSymbol != null) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            StockDetailScreen(
                symbol = selectedSymbol!!,
                series = chartSeries,
                selectedRange = chartRange,
                isSampleData = chartIsSample,
                isCachedData = chartIsCached,
                info = selectedInfo,
                position = positions.find { it.symbol == selectedSymbol },
                news = news,
                onRangeSelected = { range ->
                    chartRange = range
                    vm.loadHistory(selectedSymbol!!, range)
                },
                onBack = { vm.selectedSymbol.value = null },
                onDeleteLot = { vm.deleteLot(it) },
            )
        }
        return
    }

    // One persistent drawer replaces the bottom tabs — lighter layout, works
    // on every screen, and keeps the whole app reachable in one gesture.
    val drawerState = androidx.compose.material3.rememberDrawerState(
        androidx.compose.material3.DrawerValue.Closed
    )
    val scope = rememberCoroutineScope()
    val themeMode by settings.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
    val alertsEnabled by settings.alertsEnabled.collectAsState(initial = false)
    val threshold by settings.alertThreshold.collectAsState(initial = 2.0)
    val lastQuoteAt by vm.lastQuoteAt.collectAsState()
    val dayStats by vm.dayStats.collectAsState()
    val daySparklines by vm.daySparklines.collectAsState()
    val favourites by vm.favourites.collectAsState()

    androidx.compose.material3.ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawerContent(
                selected = tab,
                version = BuildConfig.VERSION_NAME,
                onSelect = { index ->
                    tab = index
                    if (index == 3) vm.loadDaySummary()
                    scope.launch { drawerState.close() }
                },
            )
        },
    ) {
        androidx.compose.material3.Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                androidx.compose.material3.TopAppBar(
                    title = {
                        Text(
                            SCREEN_TITLES.getOrElse(tab) { "Trades" },
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Open menu")
                        }
                    },
                    actions = {
                        if (tab == 0 || tab == 3) {
                            IconButton(onClick = {
                                if (tab == 0) vm.refreshMarketsOnce() else vm.loadDaySummary()
                            }) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                            }
                        }
                    },
                    colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
        ) { innerPadding ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (tab) {
                    0 -> Column(Modifier.fillMaxSize()) {
                        LaunchedEffect(Unit) { vm.refreshMarketsOnce() }
                        MarketsScreen(
                            indices = indices,
                            indexSeries = indexSeries,
                            movers = movers,
                            marketOpen = com.trades.app.sync.MarketHours.isOpenNow(),
                            lastQuoteAt = lastQuoteAt,
                            onOpenStock = openStock,
                            onOpenIndex = openStock,
                            onRefresh = { vm.refreshMarketsOnce() },
                            onOpenSummary = { tab = 3; vm.loadDaySummary() },
                        )
                    }
                    1 -> PortfolioScreen(
                        positions = com.trades.app.domain.PortfolioFilters.apply(positions, filter),
                        filter = filter,
                        watchlists = watchlists,
                        onFilterChange = { vm.filter.value = it },
                        onOpenStock = openStock,
                        onAddStock = { addSheetOpen = true },
                        onImportCsv = { addSheetOpen = true },
                        onDeletePosition = { vm.deletePosition(it) },
                        onCreateList = { vm.createList(it) },
                        onRenameList = { id, name -> vm.renameList(id, name) },
                        onDeleteList = { vm.deleteList(it) },
                    )
                    2 -> InsightsScreen(positions, openStock)
                    3 -> com.trades.app.ui.screens.DaySummaryScreen(
                        stats = favourites.sorted().mapNotNull { dayStats[it] },
                        indices = indices,
                        sparklines = daySparklines,
                        favourites = favourites,
                        marketOpen = com.trades.app.sync.MarketHours.isOpenNow(),
                        showBack = false,
                        onToggleFavourite = { vm.toggleFavourite(it) },
                        onOpenStock = openStock,
                        onRefresh = { vm.loadDaySummary() },
                        onBack = {},
                    )
                    4 -> com.trades.app.ui.screens.SettingsScreen(
                        themeMode = themeMode,
                        alertsEnabled = alertsEnabled,
                        alertThreshold = threshold,
                        onThemeMode = { mode -> scope.launch { settings.setThemeMode(mode) } },
                        onAlertsEnabled = { enable ->
                            scope.launch {
                                settings.setAlertsEnabled(enable)
                                val workManager = androidx.work.WorkManager.getInstance(context)
                                if (enable) {
                                    com.trades.app.sync.PriceSyncWorker.schedule(workManager)
                                } else {
                                    com.trades.app.sync.PriceSyncWorker.cancel(workManager)
                                }
                            }
                        },
                        onAlertThreshold = { value -> scope.launch { settings.setAlertThreshold(value) } },
                    )
                }
            }
        }
    }

    if (addSheetOpen) {
        AddStockSheet(
            onDismiss = { addSheetOpen = false },
            onAdd = { sym, qty, price, date ->
                vm.addLot(sym, qty, price, date)
                addSheetOpen = false
            },
            onImportCsv = { csv, done ->
                vm.importCsv(csv) { count -> done(count) }
            },
            livePrices = positions.associate { it.symbol to it.livePrice },
        )
    }
}

/**
 * The persistent hamburger menu: brand header + one row per screen. Present
 * on every tab via the Scaffold top bar, so navigation never depends on the
 * current scroll position.
 */
@Composable
fun AppDrawerContent(selected: Int, version: String, onSelect: (Int) -> Unit) {
    androidx.compose.material3.ModalDrawerSheet {
        Column(
            Modifier
                .fillMaxWidth()
                .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(com.trades.app.ui.theme.Navy, com.trades.app.ui.theme.NavyDeep)))
                .padding(20.dp)
        ) {
            Text(
                "Trades",
                style = MaterialTheme.typography.displaySmall,
                color = androidx.compose.ui.graphics.Color.White,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Stocks · simplified",
                style = MaterialTheme.typography.bodySmall,
                color = com.trades.app.ui.theme.Cyan,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "v" + version,
                style = MaterialTheme.typography.labelSmall,
                color = androidx.compose.ui.graphics.Color(0xFF9FC3F5),
            )
        }
        Spacer(Modifier.height(8.dp))
        DRAWER_ITEMS.forEach { (label, icon, index) ->
            androidx.compose.material3.NavigationDrawerItem(
                label = { Text(label) },
                icon = { Icon(icon, contentDescription = null) },
                selected = selected == index,
                onClick = { onSelect(index) },
                modifier = Modifier.padding(horizontal = 12.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            "Market data via Yahoo Finance (delayed).\nFactual info only — not investment advice.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddStockSheet(
    onDismiss: () -> Unit,
    onAdd: (String, Double, Double, Long) -> Unit,
    onImportCsv: (String, (Int) -> Unit) -> Unit,
    livePrices: Map<String, Double?> = emptyMap(),
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        AddStockSheetContent(onAdd = onAdd, onImportCsv = onImportCsv, livePrices = livePrices)
    }
}

/**
 * The add-stock form. Split from the sheet wrapper so screenshots (and future
 * full-screen variants) render the exact same UI outside a ModalBottomSheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStockSheetContent(
    onAdd: (String, Double, Double, Long) -> Unit,
    onImportCsv: (String, (Int) -> Unit) -> Unit,
    livePrices: Map<String, Double?> = emptyMap(),
) {
    var symbol by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("") }
    var importMsg by remember { mutableStateOf<String?>(null) }
    var datePickerOpen by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val livePrice = livePrices[symbol.trim().uppercase()]

    if (datePickerOpen) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { datePickerOpen = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        date = java.time.Instant.ofEpochMilli(millis)
                            .atZone(java.time.ZoneId.of("UTC")).toLocalDate().toString()
                    }
                    datePickerOpen = false
                }) { Text("Set date") }
            },
            dismissButton = {
                TextButton(onClick = { datePickerOpen = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    val csvPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { csv ->
                onImportCsv(csv) { count -> importMsg = "Imported $count lots from CSV" }
            } ?: run { importMsg = "Couldn't read the selected file" }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp)
    ) {
            Text("Add a stock", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "Log a buy lot into your portfolio, or import a Paytm Money holdings CSV.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val valid = symbol.isNotBlank() && (qty.toDoubleOrNull() ?: 0.0) > 0 &&
                (price.toDoubleOrNull() ?: 0.0) > 0
            OutlinedTextField(
                value = symbol,
                onValueChange = { symbol = it.uppercase() },
                label = { Text("Symbol (NSE)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = qty,
                onValueChange = { qty = it },
                label = { Text("Quantity") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = price,
                onValueChange = { price = it },
                label = { Text("Average buy price (₹)") },
                trailingIcon = {
                    if (livePrice != null) {
                        TextButton(onClick = { price = "%.2f".format(livePrice) }) {
                            Text("Use live ₹%.2f".format(livePrice))
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("Buy date (YYYY-MM-DD, blank = today)") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { datePickerOpen = true }) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Pick a date")
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val millis = runCatching {
                        java.time.LocalDate.parse(date).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }.getOrElse { System.currentTimeMillis() }
                    onAdd(symbol.trim(), qty.toDoubleOrNull() ?: 0.0, price.toDoubleOrNull() ?: 0.0, millis)
                },
                enabled = valid,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) { Text("Save to portfolio") }
            OutlinedButton(
                onClick = { csvPicker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain")) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text("Import Paytm Money CSV") }
            importMsg?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }

