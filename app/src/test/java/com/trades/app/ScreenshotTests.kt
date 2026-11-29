package com.trades.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.trades.app.data.NewsEntity
import com.trades.app.data.WatchlistEntity
import com.trades.app.domain.ChartRange
import com.trades.app.domain.OhlcPoint
import com.trades.app.domain.PortfolioPosition
import com.trades.app.sync.SampleData
import com.trades.app.sync.IndexQuote
import com.trades.app.ui.Mover
import com.trades.app.ui.screens.InsightsScreen
import com.trades.app.ui.screens.MarketsScreen
import com.trades.app.ui.screens.PortfolioScreen
import com.trades.app.ui.screens.StockDetailScreen
import com.trades.app.ui.theme.TradesTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the real screens on the JVM (Robolectric native graphics) and writes
 * PNGs to build/test-screenshots — visual verification without a device or
 * emulator. The same composables the app ships are what get captured.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "w411dp-h892dp")
class ScreenshotTests {

    companion object {
        init {
            // The roborazzi Gradle plugin sets this for its record tasks; we run
            // plain `testDebugUnitTest`, so enable recording ourselves.
            System.setProperty("roborazzi.test.record", "true")
        }
    }

    @get:Rule
    val composeRule = createComposeRule()

    private fun capture(name: String) {
        composeRule.waitForIdle()
        val dir = File("build/test-screenshots").apply { mkdirs() }
        composeRule.onRoot().captureRoboImage(File(dir, "$name.png").absolutePath)
    }

    private val day = 24L * 60 * 60 * 1000
    private val now = System.currentTimeMillis()

    private fun position(
        symbol: String,
        qty: Double,
        avg: Double,
        live: Double?,
        ageDays: Long = 100,
        lots: List<com.trades.app.domain.LotView> = emptyList(),
    ) = PortfolioPosition(
        symbol = symbol,
        listId = 1,
        listName = "Demo Portfolio",
        quantity = qty,
        avgCostPerShare = avg,
        livePrice = live,
        prevClose = live?.times(0.99),
        ageDays = ageDays,
        lots = lots,
    )

    private fun samplePositions() = listOf(
        position("RELIANCE", 10.0, 1240.0, 1425.0, 420),
        position("TCS", 5.0, 2980.0, 3140.0, 400),
        position("HDFCBANK", 12.0, 1510.0, 1745.0, 380),
        position("INFY", 8.0, 1420.0, 1615.0, 200),
        position("ITC", 25.0, 385.0, 412.0, 120),
        position("SBIN", 10.0, 690.0, 828.0, 60),
        position("TATAMOTORS", 15.0, 620.0, 605.0, 20),
    )

    private fun sampleIndices() = listOf(
        IndexQuote("^NSEI", "NIFTY 50", 24210.55, 23920.10),
        IndexQuote("^BSESN", "SENSEX", 79512.40, 78660.30),
        IndexQuote("^NSEBANK", "BANK NIFTY", 52140.25, 52495.80),
    )

    private fun sampleSeries(symbol: String, range: ChartRange = ChartRange.ALL): List<OhlcPoint> =
        SampleData.ohlc(symbol, range)

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun marketsScreen() {
        composeRule.setContent {
            TradesTheme {
                MarketsScreen(
                    indices = sampleIndices(),
                    indexSeries = sampleIndices().associate { it.code to sampleSeries("IDX", ChartRange.R1D).map { p -> p.close } },
                    movers = listOf(
                        Mover("RELIANCE", 1425.0, 1.86),
                        Mover("TATAMOTORS", 705.0, 2.41),
                        Mover("SBIN", 828.0, 1.12),
                        Mover("ITC", 412.0, 0.65),
                        Mover("HDFCBANK", 1745.0, -0.34),
                        Mover("WIPRO", 465.0, -1.08),
                    ),
                    marketOpen = false,
                    onOpenStock = {},
                    onOpenIndex = {},
                    onRefresh = {},
                    onOpenSummary = {},
                )
            }
        }
        capture("markets")
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun portfolioScreen() {
        composeRule.setContent {
            TradesTheme {
                PortfolioScreen(
                    positions = samplePositions(),
                    filter = com.trades.app.domain.PortfolioFilter(),
                    watchlists = listOf(WatchlistEntity(1, "Demo Portfolio")),
                    onFilterChange = {},
                    onOpenStock = {},
                    onAddStock = {},
                    onImportCsv = {},
                    onDeletePosition = {},
                    onCreateList = {},
                    onRenameList = { _, _ -> },
                    onDeleteList = {},
                )
            }
        }
        capture("portfolio")
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun insightsScreen() {
        composeRule.setContent {
            TradesTheme { InsightsScreen(samplePositions()) }
        }
        capture("insights")
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun stockDetailScreen() {
        val day = 24L * 60 * 60 * 1000
        val withLots = position(
            "RELIANCE", 10.0, 1240.0, 1425.0, 420,
            lots = listOf(
                com.trades.app.domain.LotView(1, "RELIANCE", 6.0, 1180.0, now - 420 * day),
                com.trades.app.domain.LotView(2, "RELIANCE", 4.0, 1330.0, now - 95 * day),
            ),
        )
        composeRule.setContent {
            TradesTheme {
                StockDetailScreen(
                    symbol = "RELIANCE",
                    series = sampleSeries("RELIANCE"),
                    selectedRange = ChartRange.ALL,
                    isSampleData = true,
                    position = withLots,
                    news = listOf(
                        NewsEntity(1, "RELIANCE", "Reliance Industries beats Q3 estimates on retail growth", publishedAt = now - 3 * 60 * 60 * 1000),
                        NewsEntity(2, "RELIANCE", "Jio adds 12 million subscribers; ARPU rises to ₹181", publishedAt = now - 9 * 60 * 60 * 1000),
                    ),
                    onRangeSelected = {},
                    onBack = {},
                    onDeleteLot = {},
                )
            }
        }
        capture("stock_detail")
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun stockDetailNoPosition() {
        composeRule.setContent {
            TradesTheme {
                StockDetailScreen(
                    symbol = "TCS",
                    series = sampleSeries("TCS", ChartRange.R1M),
                    selectedRange = ChartRange.R1M,
                    isSampleData = false,
                    position = null,
                    news = emptyList(),
                    onRangeSelected = {},
                    onBack = {},
                )
            }
        }
        capture("stock_detail_candles")
    }

    // ---- Visual tour: app chrome, menus and dialogs -------------------------

    /** The real app shell: screen + bottom NavigationBar, exactly like AppRoot. */
    @Composable
    private fun AppShell(tab: Int, content: @Composable () -> Unit) {
        val tabs = listOf(
            Triple("Markets", Icons.Filled.CandlestickChart, 0),
            Triple("Portfolio", Icons.Filled.AccountBalanceWallet, 1),
            Triple("Insights", Icons.Filled.PieChart, 2),
            Triple("Settings", androidx.compose.material.icons.Icons.Filled.Settings, 3),
        )
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) { content() }
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEach { (label, icon, index) ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = {},
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun appShellMarkets() {
        composeRule.setContent {
            TradesTheme {
                AppShell(0) {
                    MarketsScreen(
                        indices = sampleIndices(),
                        indexSeries = sampleIndices().associate { it.code to sampleSeries("IDX", ChartRange.R1D).map { p -> p.close } },
                        movers = listOf(
                            Mover("RELIANCE", 1425.0, 1.86),
                            Mover("TATAMOTORS", 705.0, 2.41),
                            Mover("SBIN", 828.0, 1.12),
                            Mover("ITC", 412.0, 0.65),
                            Mover("HDFCBANK", 1745.0, -0.34),
                            Mover("WIPRO", 465.0, -1.08),
                        ),
                        marketOpen = false,
                        onOpenStock = {}, onOpenIndex = {}, onRefresh = {}, onOpenSummary = {},
                    )
                }
            }
        }
        capture("app_markets")
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun appShellPortfolio() {
        composeRule.setContent {
            TradesTheme {
                AppShell(1) {
                    PortfolioScreen(
                        positions = samplePositions(),
                        filter = com.trades.app.domain.PortfolioFilter(),
                        watchlists = listOf(WatchlistEntity(1, "Demo Portfolio")),
                        onFilterChange = {}, onOpenStock = {}, onAddStock = {}, onImportCsv = {},
                        onDeletePosition = {}, onCreateList = {}, onRenameList = { _, _ -> }, onDeleteList = {},
                    )
                }
            }
        }
        capture("app_portfolio")
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun appShellInsights() {
        composeRule.setContent {
            TradesTheme {
                AppShell(2) { InsightsScreen(samplePositions()) }
            }
        }
        capture("app_insights")
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun portfolioFilters() {
        composeRule.setContent {
            TradesTheme {
                PortfolioScreen(
                    positions = samplePositions(),
                    filter = com.trades.app.domain.PortfolioFilter(
                        gain = com.trades.app.domain.GainFilter.GAINERS,
                        sortBy = com.trades.app.domain.SortBy.PNL,
                    ),
                    watchlists = listOf(WatchlistEntity(1, "Demo Portfolio")),
                    onFilterChange = {}, onOpenStock = {}, onAddStock = {}, onImportCsv = {},
                    onDeletePosition = {}, onCreateList = {}, onRenameList = { _, _ -> }, onDeleteList = {},
                )
            }
        }
        capture("portfolio_filters")
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun addStockSheetMenu() {
        composeRule.setContent {
            TradesTheme {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    androidx.compose.material3.Surface(
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        com.trades.app.AddStockSheetContent(
                            onAdd = { _, _, _, _ -> }, onImportCsv = { _, _ -> },
                            livePrices = mapOf("RELIANCE" to 1425.0, "TCS" to 3140.0),
                        )
                    }
                }
            }
        }
        capture("menu_add_stock_sheet")
    }

    /**
     * Mirrors com.trades.app.ui.components.TextEntryDialog's exact layout
     * (title, field, actions) hosted in an M3-AlertDialog-shaped Card. A live
     * TextField inside a real AlertDialog window hangs Robolectric's idling
     * loop, so the app's own dialog can't be captured directly on the JVM.
     */
    @Composable
    private fun ListDialogPreview(
        title: String,
        placeholder: String,
        confirmLabel: String,
        initialText: String = "",
        note: String = "",
        extraActionLabel: String? = null,
    ) {
        var text by remember { mutableStateOf(initialText) }
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f)),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            androidx.compose.material3.Card(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier.fillMaxWidth().padding(24.dp),
            ) {
                androidx.compose.foundation.layout.Column(
                    Modifier.padding(24.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text(placeholder) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (note.isNotEmpty()) {
                        androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
                        Text(
                            note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp))
                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        androidx.compose.material3.TextButton(onClick = {}, enabled = text.isNotBlank()) {
                            Text(confirmLabel)
                        }
                        if (extraActionLabel != null) {
                            androidx.compose.material3.TextButton(onClick = {}) {
                                Text(extraActionLabel, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        androidx.compose.material3.TextButton(onClick = {}) { Text("Cancel") }
                    }
                }
            }
        }
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun newListDialog() {
        composeRule.setContent {
            TradesTheme {
                ListDialogPreview(
                    title = "New list",
                    placeholder = "e.g. Long term",
                    confirmLabel = "Create",
                )
            }
        }
        composeRule.onRoot().captureRoboImage(
            File("build/test-screenshots/menu_new_list_dialog.png").absolutePath
        )
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun manageListDialog() {
        composeRule.setContent {
            TradesTheme {
                ListDialogPreview(
                    title = "Manage \u201cDemo Portfolio\u201d",
                    placeholder = "New name",
                    confirmLabel = "Rename",
                    initialText = "Demo Portfolio",
                    note = "Deleting the list also removes all its buy lots.",
                    extraActionLabel = "Delete list",
                )
            }
        }
        composeRule.onRoot().captureRoboImage(
            File("build/test-screenshots/menu_manage_list_dialog.png").absolutePath
        )
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun deleteLotDialog() {
        val day = 24L * 60 * 60 * 1000
        val withLots = position(
            "RELIANCE", 10.0, 1240.0, 1425.0, 420,
            lots = listOf(
                com.trades.app.domain.LotView(1, "RELIANCE", 6.0, 1180.0, now - 420 * day),
                com.trades.app.domain.LotView(2, "RELIANCE", 4.0, 1330.0, now - 95 * day),
            ),
        )
        composeRule.setContent {
            TradesTheme {
                StockDetailScreen(
                    symbol = "RELIANCE",
                    series = sampleSeries("RELIANCE"),
                    selectedRange = ChartRange.ALL,
                    isSampleData = true,
                    position = withLots,
                    news = emptyList(),
                    onRangeSelected = {}, onBack = {}, onDeleteLot = {},
                )
            }
        }
        composeRule.waitForIdle()
        // Two lots → two delete buttons; open the confirm dialog for the first.
        composeRule.onAllNodesWithContentDescription("Delete this lot")[0].performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Delete this lot?").captureRoboImage(
            File("build/test-screenshots/menu_delete_lot_dialog.png").absolutePath
        )
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun datePickerMenu() {
        composeRule.setContent {
            TradesTheme {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    com.trades.app.AddStockSheetContent(
                        onAdd = { _, _, _, _ -> }, onImportCsv = { _, _ -> },
                        livePrices = emptyMap(),
                    )
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Pick a date").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Set date").captureRoboImage(
            File("build/test-screenshots/menu_date_picker.png").absolutePath
        )
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun settingsScreen() {
        composeRule.setContent {
            TradesTheme {
                com.trades.app.ui.screens.SettingsScreen(
                    themeMode = com.trades.app.data.ThemeMode.SYSTEM,
                    alertsEnabled = true,
                    alertThreshold = 2.0,
                    onThemeMode = {},
                    onAlertsEnabled = {},
                    onAlertThreshold = {},
                )
            }
        }
        capture("menu_settings")
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun daySummaryScreen() {
        composeRule.setContent {
            TradesTheme {
                com.trades.app.ui.screens.DaySummaryScreen(
                    stats = listOf(
                        com.trades.app.sync.DayStat("RELIANCE", 1418.0, 1432.5, 1410.2, 1425.0, 1399.0),
                        com.trades.app.sync.DayStat("TCS", 3128.0, 3151.9, 3115.4, 3140.0, 3109.0),
                        com.trades.app.sync.DayStat("HDFCBANK", 1751.0, 1758.3, 1731.6, 1745.0, 1749.0),
                        com.trades.app.sync.DayStat("INFY", 1622.0, 1628.0, 1599.8, 1615.0, 1619.0),
                    ),
                    indices = sampleIndices(),
                    sparklines = sampleIndices().associate { it.code to sampleSeries("IDX", ChartRange.R1D).map { p -> p.close } } +
                        mapOf(
                            "RELIANCE" to sampleSeries("RELIANCE", ChartRange.R1D).map { it.close },
                            "TCS" to sampleSeries("TCS", ChartRange.R1D).map { it.close },
                            "HDFCBANK" to sampleSeries("HDFCBANK", ChartRange.R1D).map { it.close },
                            "INFY" to sampleSeries("INFY", ChartRange.R1D).map { it.close },
                        ),
                    favourites = setOf("RELIANCE", "TCS", "HDFCBANK", "INFY"),
                    marketOpen = false,
                    onToggleFavourite = {},
                    onOpenStock = {},
                    onRefresh = {},
                    onBack = {},
                )
            }
        }
        capture("day_summary")
    }
}
