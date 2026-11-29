package com.trades.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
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
}
