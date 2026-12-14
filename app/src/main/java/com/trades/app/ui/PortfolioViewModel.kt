package com.trades.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trades.app.data.AppDatabase
import com.trades.app.data.LotEntity
import com.trades.app.data.NewsEntity
import com.trades.app.data.WatchlistEntity
import com.trades.app.domain.ChartRange
import com.trades.app.domain.OhlcPoint
import com.trades.app.domain.PortfolioFilter
import com.trades.app.domain.PortfolioPosition
import com.trades.app.domain.PortfolioRepository
import com.trades.app.sync.HistoryFetcher
import com.trades.app.sync.MarketHours
import com.trades.app.sync.NewsFetcher
import com.trades.app.sync.PriceFetcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** UI state of the per-stock chart. */
data class ChartUiState(
    val symbol: String = "",
    val range: ChartRange = ChartRange.R1M,
    val series: List<OhlcPoint> = emptyList(),
    val loading: Boolean = true,
    val error: String? = null,
)

class PortfolioViewModel(private val db: AppDatabase) : ViewModel() {
    private val repo = PortfolioRepository(db)
    private val priceFetcher = PriceFetcher(db)
    private val historyFetcher = HistoryFetcher(db)
    private val newsFetcher = NewsFetcher(db)

    val filter = MutableStateFlow(PortfolioFilter())

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _lastRefresh = MutableStateFlow<Long?>(null)
    val lastRefresh: StateFlow<Long?> = _lastRefresh.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Whether the NSE session is currently open; drives the live loop and the UI badge. */
    private val _marketOpen = MutableStateFlow(MarketHours.isOpenNow())
    val marketOpen: StateFlow<Boolean> = _marketOpen.asStateFlow()

    val watchlists: StateFlow<List<WatchlistEntity>> =
        db.watchlistDao().observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val positions: StateFlow<List<PortfolioPosition>> =
        repo.observePositions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ── Live quotes ────────────────────────────────────────────────────────

    private var refreshJob: Job? = null

    /**
     * One quote refresh for every tracked symbol, at most once per
     * [minGapMillis]. Runs even outside NSE hours (Yahoo serves last close),
     * so the book is never empty on a weekend.
     */
    fun refreshQuotes(force: Boolean = false, minGapMillis: Long = 15_000) {
        if (_refreshing.value) return
        val last = _lastRefresh.value
        if (!force && last != null && System.currentTimeMillis() - last < minGapMillis) return
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _refreshing.value = true
            try {
                val symbols = db.lotDao().symbols()
                if (symbols.isNotEmpty()) {
                    val updated = priceFetcher.refresh(symbols)
                    if (updated > 0) _lastRefresh.value = System.currentTimeMillis()
                    else _message.value = "Couldn't reach the market feed. Showing last known prices."
                }
            } finally {
                _refreshing.value = false
            }
        }
    }

    /**
     * Keeps quotes fresh while the app is visible. One refresh on open (so the
     * book shows the last close even on a weekend), then polls only while the
     * NSE session is open. When the market is closed nothing moves: no HTTP
     * calls and no database writes until it reopens.
     */
    fun startLiveQuotes(intervalMillis: Long = 60_000) {
        viewModelScope.launch {
            refreshQuotes(force = true)
            while (true) {
                _marketOpen.value = MarketHours.isOpenNow()
                delay(intervalMillis)
                _marketOpen.value = MarketHours.isOpenNow()
                if (_marketOpen.value) refreshQuotes()
            }
        }
    }

    fun marketStatus(): String = MarketHours.statusLabel()

    fun consumeMessage() {
        _message.value = null
    }

    fun showMessage(text: String) {
        _message.value = text
    }

    // ── Lists & lots ──────────────────────────────────────────────────────

    /** A list is created on demand for imported lots that have no home. */
    private suspend fun ensureList(): Long {
        db.watchlistDao().observeAll().first().firstOrNull()?.let { return it.id }
        return db.watchlistDao().insert(WatchlistEntity(name = "My Holdings"))
    }

    fun createList(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { db.watchlistDao().insert(WatchlistEntity(name = name.trim())) }
    }

    fun renameList(id: Long, name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { db.watchlistDao().rename(id, name.trim()) }
    }

    fun deleteList(id: Long) {
        viewModelScope.launch {
            db.lotDao().deleteForList(id)
            db.watchlistDao().deleteById(id)
        }
    }

    fun addLot(listId: Long?, symbol: String, quantity: Double, price: Double, buyDate: Long) {
        if (symbol.isBlank() || quantity <= 0 || price <= 0) return
        viewModelScope.launch {
            val targetList = listId ?: ensureList()
            db.lotDao().insert(
                LotEntity(
                    watchlistId = targetList,
                    symbol = symbol.trim().uppercase(),
                    quantity = quantity,
                    price = price,
                    buyDate = buyDate,
                )
            )
            _message.value = "Added ${symbol.trim().uppercase()} to your holdings"
            refreshQuotes(force = true)
        }
    }

    fun deleteLot(lotId: Long) {
        viewModelScope.launch { db.lotDao().deleteById(lotId) }
    }

    /** Imports parsed CSV lots into [listId] (or a new list). */
    fun importLots(lots: List<LotEntity>, listId: Long?) {
        if (lots.isEmpty()) return
        viewModelScope.launch {
            val target = listId ?: ensureList()
            db.lotDao().insertAll(lots.map { it.copy(watchlistId = target) })
            _message.value = "Imported ${lots.size} lots"
            refreshQuotes(force = true)
        }
    }

    // ── Per-stock chart ──────────────────────────────────────────────────

    val selectedSymbol = MutableStateFlow<String?>(null)

    private val _chart = MutableStateFlow(ChartUiState())
    val chart: StateFlow<ChartUiState> = _chart.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val newsFlow: StateFlow<List<NewsEntity>> = selectedSymbol
        .flatMapLatest { sym -> db.newsDao().observeForSymbol(sym ?: "") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The live position for the selected symbol (price, P&L), if held. */
    val selectedPosition: StateFlow<PortfolioPosition?> =
        combine(selectedSymbol, positions) { sym, list -> list.firstOrNull { it.symbol == sym } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun openChart(symbol: String, range: ChartRange = ChartRange.R1M) {
        selectedSymbol.value = symbol
        loadChart(symbol, range)
        viewModelScope.launch { newsFetcher.refresh(symbol) }
    }

    fun loadChart(symbol: String, range: ChartRange) {
        _chart.update { it.copy(symbol = symbol, range = range, loading = true, error = null) }
        viewModelScope.launch {
            val series = historyFetcher.fetch(symbol, range)
            _chart.update {
                if (it.symbol != symbol || it.range != range) it
                else it.copy(
                    series = series,
                    loading = false,
                    error = if (series.isEmpty()) "No price history available for $symbol" else null,
                )
            }
        }
    }

    fun clearChartSelection() {
        selectedSymbol.value = null
        _chart.value = ChartUiState()
    }
}
