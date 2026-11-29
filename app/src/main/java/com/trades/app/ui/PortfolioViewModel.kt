package com.trades.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trades.app.data.AppDatabase
import com.trades.app.data.LotEntity
import com.trades.app.data.WatchlistEntity
import com.trades.app.domain.PortfolioFilter
import com.trades.app.domain.PortfolioFilters
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.PortfolioRepository
import com.trades.app.sync.IndexFetcher
import com.trades.app.sync.IndexQuote
import com.trades.app.sync.MarketHours
import com.trades.app.sync.NewsFetcher
import com.trades.app.sync.PaytmCsv
import com.trades.app.sync.PriceFetcher
import com.trades.app.sync.SampleData
import com.trades.app.sync.YahooMeta
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One row of the Markets "Top movers" strip: symbol + today's quote. */
data class Mover(
    val symbol: String,
    val price: Double?,
    val dayChangePct: Double?,
)

class PortfolioViewModel(
    private val db: AppDatabase,
    private val settings: com.trades.app.data.SettingsRepository,
) : ViewModel() {
    private val repo = PortfolioRepository(db)

    val filter = MutableStateFlow(PortfolioFilter())

    val watchlists: StateFlow<List<WatchlistEntity>> =
        db.watchlistDao().observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val positions: StateFlow<List<PortfolioPosition>> =
        repo.observePositions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---- Market data -------------------------------------------------------

    private val refresher = PriceFetcher(db)
    private val newsFetcher = NewsFetcher(db)

    /** Headline indices for the Markets screen (NIFTY 50, SENSEX, BANK NIFTY). */
    val indices = MutableStateFlow<List<IndexQuote>>(emptyList())

    /** Real 1-day close series per index code, for the sparkline on index cards. */
    val indexSeries = MutableStateFlow<Map<String, List<Double>>>(emptyMap())

    /** A fixed basket of NSE heavyweights quoted for the Top movers strip. */
    val movers = MutableStateFlow<List<Mover>>(emptyList())
    private val moverBasket = listOf(
        "RELIANCE", "TCS", "HDFCBANK", "INFY", "ICICIBANK", "SBIN",
        "ITC", "LT", "BHARTIARTL", "TATAMOTORS", "WIPRO", "AXISBANK",
    )
    private var tickCount = 0L
    private var marketJob: Job? = null

    /** When quotes were last refreshed successfully (drives the LIVE badge). */
    val lastQuoteAt = MutableStateFlow(0L)

    /**
     * One tick of the live loop: quotes for held symbols every tick, indices
     * and movers on every third tick. Outside NSE market hours a tick is a
     * no-op so a Sunday poll doesn't burn data (MarketHours gate).
     */
    suspend fun refreshTick() {
        if (!MarketHours.isOpenNow()) return
        tickCount++
        val symbols = db.lotDao().observeAll().first().map { it.symbol }
        if (symbols.isEmpty()) return
        refresher.refresh(symbols)
        lastQuoteAt.value = System.currentTimeMillis()
        if (tickCount % 3 == 1L && marketJob?.isActive != true) {
            marketJob = viewModelScope.launch {
                // During a Yahoo cooldown a failed refresh must never wipe the
                // good data already on screen — accept non-empty results only.
                IndexFetcher.fetch().takeIf { it.isNotEmpty() }?.let { indices.value = it }
                fetchMovers().takeIf { it.isNotEmpty() }?.let { movers.value = it }
            }
        }
    }

    private suspend fun fetchMovers(): List<Mover> = kotlinx.coroutines.coroutineScope {
        moverBasket.map { sym -> async { sym to YahooMeta.get("${sym}.NS") } }
            .mapNotNull { deferred -> runCatching { deferred.await() }.getOrNull() }
            .map { (sym, q) -> Mover(sym, q?.price, q?.dayChangePct) }
            .sortedByDescending { it.dayChangePct ?: 0.0 }
    }

    /** One-off refresh the UI can trigger on first entry to a screen. */
    fun refreshMarketsOnce() {
        viewModelScope.launch {
            IndexFetcher.fetch().takeIf { it.isNotEmpty() }?.let { indices.value = it }
            fetchMovers().takeIf { it.isNotEmpty() }?.let { movers.value = it }
            if (indices.value.isNotEmpty()) {
                val series = indices.value.associate { idx ->
                    idx.code to com.trades.app.sync.HistoryFetcher(db)
                        .fetch(idx.code, com.trades.app.domain.ChartRange.R1D)
                        .map { it.close }
                }
                indexSeries.value = series
            }
        }
    }

    // ---- Daily summary (Kite-style recap of the user's favourite stocks) --

    val favourites = MutableStateFlow<Set<String>>(emptySet())
    val dayStats = MutableStateFlow<Map<String, com.trades.app.sync.DayStat>>(emptyMap())
    val daySparklines = MutableStateFlow<Map<String, List<Double>>>(emptyMap())

    /** Loads favourites + their session stats; safe to call on every page open. */
    fun loadDaySummary() {
        viewModelScope.launch {
            favourites.value = settings.favouritesOnce()
            if (favourites.value.isEmpty()) return@launch
            val stats = com.trades.app.sync.DayStatsFetcher.fetch(favourites.value.toList())
            dayStats.value = (dayStats.value + stats).filter { it.key in favourites.value }
            if (stats.isNotEmpty()) {
                val history = com.trades.app.sync.HistoryFetcher(db)
                val series = stats.keys.associate { sym ->
                    sym to history.fetch(sym, com.trades.app.domain.ChartRange.R1D).map { it.close }
                }
                daySparklines.value = daySparklines.value + series
            }
        }
    }

    fun toggleFavourite(symbol: String) {
        viewModelScope.launch {
            val updated = favourites.value.let { if (symbol in it) it - symbol else it + symbol }
            settings.setFavourites(updated)
            favourites.value = updated
            if (symbol !in updated) {
                dayStats.value = dayStats.value - symbol
                daySparklines.value = daySparklines.value - symbol
            }
        }
    }

    // ---- Portfolio editing -------------------------------------------------

    /** Adds a lot, creating the default "My Portfolio" list if none exists. */
    fun addLot(symbol: String, quantity: Double, price: Double, buyDate: Long) {
        viewModelScope.launch {
            val listId = ensureDefaultList()
            db.lotDao().insert(
                LotEntity(watchlistId = listId, symbol = symbol.trim().uppercase(), quantity = quantity, price = price, buyDate = buyDate)
            )
            refresher.refresh(listOf(symbol.trim().uppercase()))
        }
    }

    /** Deletes every lot of one symbol (removing the position row entirely). */
    fun deletePosition(symbol: String) {
        viewModelScope.launch {
            db.lotDao().observeAll().first()
                .filter { it.symbol == symbol }
                .forEach { db.lotDao().delete(it) }
        }
    }

    /** Deletes one buy lot; the position aggregates from what remains. */
    fun deleteLot(lotId: Long) {
        viewModelScope.launch {
            db.lotDao().observeAll().first()
                .filter { it.id == lotId }
                .forEach { db.lotDao().delete(it) }
        }
    }

    /** Latest cached price for a symbol, for prefilling the add-stock sheet. */
    suspend fun livePriceFor(symbol: String): Double? =
        db.priceDao().observeAll().first().firstOrNull { it.symbol == symbol }?.price

    /** Imports a Paytm Money holdings CSV into the default list, then quotes the new symbols. */
    fun importCsv(csv: String, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val listId = ensureDefaultList()
            val lots = PaytmCsv.parse(csv, listId)
            lots.forEach { db.lotDao().insert(it) }
            refresher.refresh(lots.map { it.symbol })
            onDone(lots.size)
        }
    }

    private suspend fun ensureDefaultList(): Long {
        val existing = db.watchlistDao().observeAll().first()
        return existing.firstOrNull()?.id ?: db.watchlistDao().insert(WatchlistEntity(name = "My Portfolio"))
    }

    /**
     * First-run experience: an empty database gets a clearly-labelled demo
     * portfolio so the app shows a populated, styled UI instead of an empty
     * shell. Prices are seeded from plausible reference values and refresh
     * from live quotes during market hours.
     */
    fun seedDemoIfEmpty() {
        viewModelScope.launch {
            if (db.watchlistDao().observeAll().first().isNotEmpty()) return@launch
            val listId = db.watchlistDao().insert(WatchlistEntity(name = "Demo Portfolio"))
            val day = 24L * 60 * 60 * 1000
            val now = System.currentTimeMillis()
            val demo = listOf(
                Triple("RELIANCE", 10.0 to 1240.0, 420L),
                Triple("TCS", 5.0 to 2980.0, 400L),
                Triple("HDFCBANK", 12.0 to 1510.0, 380L),
                Triple("INFY", 8.0 to 1420.0, 200L),
                Triple("ITC", 25.0 to 385.0, 120L),
                Triple("SBIN", 10.0 to 690.0, 60L),
                Triple("TATAMOTORS", 15.0 to 620.0, 20L),
            )
            demo.forEach { (sym, qtyPrice, age) ->
                db.lotDao().insert(
                    LotEntity(watchlistId = listId, symbol = sym, quantity = qtyPrice.first, price = qtyPrice.second, buyDate = now - age * day)
                )
                db.priceDao().upsert(
                    com.trades.app.data.PriceEntity(sym, SampleData.basePrice(sym), 0, SampleData.basePrice(sym) * 0.995)
                )
            }
            // Starter favourites for the daily-summary page.
            settings.seedFavouritesIfEmpty(setOf("RELIANCE", "TCS", "HDFCBANK", "INFY"))
        }
    }

    // ---- Per-stock chart state --------------------------------------------

    val selectedSymbol = MutableStateFlow<String?>(null)
    val chartSeries = MutableStateFlow<List<com.trades.app.domain.OhlcPoint>>(emptyList())
    val chartIsSample = MutableStateFlow(false)

    /** True when the chart shows the last real fetch from cache (offline/throttled). */
    val chartIsCached = MutableStateFlow(false)
    val newsFlow = selectedSymbol.flatMapLatest { sym ->
        db.newsDao().observeForSymbol(sym ?: "")
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    private val history = com.trades.app.sync.HistoryFetcher(db)

    fun openChart(symbol: String) {
        selectedSymbol.value = symbol
        viewModelScope.launch {
            val series = history.fetch(symbol, com.trades.app.domain.ChartRange.ALL)
            chartIsSample.value = history.lastWasSample
            chartIsCached.value = history.lastFromCache
            chartSeries.value = series
        }
        viewModelScope.launch { newsFetcher.refresh(symbol) }
        // Identity + session info for the stock-info card (52w range, exchange…).
        viewModelScope.launch {
            selectedInfo.value = com.trades.app.sync.DayStatsFetcher.fetch(listOf(symbol))[symbol]
        }
    }

    /** Identity + session info for the currently open stock (info card). */
    val selectedInfo = MutableStateFlow<com.trades.app.sync.DayStat?>(null)

    /** Re-pull history for a different time range when the range chip changes. */
    fun loadHistory(symbol: String, range: com.trades.app.domain.ChartRange) {
        viewModelScope.launch {
            val series = history.fetch(symbol, range)
            chartIsSample.value = history.lastWasSample
            chartIsCached.value = history.lastFromCache
            chartSeries.value = series
        }
    }

    fun renameList(id: Long, name: String) {
        viewModelScope.launch { db.watchlistDao().rename(id, name) }
    }

    fun createList(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { db.watchlistDao().insert(WatchlistEntity(name = trimmed)) }
    }

    /** Deletes a list; its lots go with it (FK CASCADE) — the UI warns first. */
    fun deleteList(id: Long) {
        viewModelScope.launch {
            db.watchlistDao().observeAll().first()
                .firstOrNull { it.id == id }
                ?.let { db.watchlistDao().delete(it) }
        }
    }
}
